package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.SightMath;
import dev.two.slender.logic.Vec3;
import dev.two.slender.map.ArenaMap;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;

public final class SlenderPlayerController {
    private static final String GRAB = "grab";
    private static final String[][] LABELS = new String[][]{{"teleport", "TP"}, {"whisper", "SUS"}, {"apparition", "APA"}, {"blackout", "APG"}, {"grab", "AGR"}};
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Msg msg;
    private final Items items;
    private final SightService sight;
    private final SlenderBody body;
    private final Flashlights flashlights;
    private final ScareScheduler scares;
    private final ArenaMap map;
    private final BiConsumer<Player, String> killer;
    private final Map<String, Long> readyAt = new HashMap<>();
    private final Concealment concealment;
    private UUID slender;
    private boolean frozen;

    public SlenderPlayerController(Plugin plugin, SlenderConfig cfg, Msg msg, Items items, SightService sight, SlenderBody body, Flashlights flashlights, ScareScheduler scares, ArenaMap map, BiConsumer<Player, String> killer) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.items = items;
        this.sight = sight;
        this.body = body;
        this.flashlights = flashlights;
        this.scares = scares;
        this.map = map;
        this.killer = killer;
        this.concealment = new Concealment(plugin);
    }

    public void setup(Player p, Location at, Collection<Player> players) {
        this.slender = p.getUniqueId();
        p.teleport(at);
        this.concealment.hide(p, players);
        this.body.spawn(at, true);
        this.body.hideFrom(p);
        p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, -1, 0, false, false, false));
        p.getInventory().setItem(0, this.items.make("teleport"));
        p.getInventory().setItem(1, this.items.make("whisper"));
        p.getInventory().setItem(2, this.items.make("apparition"));
        p.getInventory().setItem(3, this.items.make("blackout"));
        p.setWalkSpeed(0.22F);
    }

    public boolean isSlender(UUID id) {
        return id.equals(this.slender);
    }

    public void revealTo(Player p) {
        Player p2 = this.slender == null ? null : Bukkit.getPlayer(this.slender);
        if (p2 != null) {
            this.concealment.revealTo(p, p2);
        }

    }

    public UUID slender() {
        return this.slender;
    }

    public void tick(Player p, List<Player> alive, int pages, long tick) {
        Location at = p.getLocation();
        at.setPitch(0.0F);
        this.body.moveTo(at, (Location)null);
        boolean frozen = this.sight.observedByAny(alive, this.body.center(), this.body.head());
        if (frozen != this.frozen) {
            this.frozen = frozen;
            p.setWalkSpeed(frozen ? 0.0F : 0.22F);
            AttributeInstance attribute = p.getAttribute(Attribute.JUMP_STRENGTH);
            if (attribute != null) {
                attribute.setBaseValue(frozen ? 0.0 : 0.42);
            }

            if (frozen) {
                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.4F, 1.6F);
            }
        }

        if (tick % 20L == 0L) {
            p.sendActionBar(this.actionBar(p, alive, tick));
        }

    }

    private Component actionBar(Player p, List<Player> players, long n) {
        Player nearest = this.nearest(p, players, Double.MAX_VALUE);
        String meters = nearest == null ? "-" : Math.round(nearest.getLocation().distance(p.getLocation())) + " m";
        StringBuilder out = new StringBuilder();
        for (String[] c : LABELS) {
            long left = this.readyAt.getOrDefault(c[0], 0L) - n;
            out.append(left > 0L ? "<red>" + c[1] + " " + (left + 19L) / 20L + "s</red> " : "<green>" + c[1] + "</green> ");
        }

        return this.msg.get("actionbar-slender", "state", this.frozen ? this.msg.raw("frozen") : "", "distance", meters, "cooldowns", out.toString().trim());
    }

    private double cooldownSeconds(String ability) {
        double asimTeleportCooldown;
        switch (ability) {
            case "teleport" -> asimTeleportCooldown = this.cfg.asimTeleportCooldown;
            case "whisper" -> asimTeleportCooldown = this.cfg.asimWhisperCooldown;
            case "apparition" -> asimTeleportCooldown = this.cfg.asimApparitionCooldown;
            case "blackout" -> asimTeleportCooldown = this.cfg.asimBlackoutCooldown;
            default -> asimTeleportCooldown = this.cfg.asimGrabCooldown;
        }

        return asimTeleportCooldown;
    }

    private void spend(String ability, int seconds, long tick) {
        double factor = Math.max(0.3, 1.0 - this.cfg.asimCooldownReductionPerPage * seconds);
        this.readyAt.put(ability, tick + Math.round(this.cooldownSeconds(ability) * factor * 20.0));
    }

    public void use(Player p, String ability, List<Player> alive, int pages, long tick, Random random) {
        if (this.frozen) {
            p.sendActionBar(this.msg.parse("<dark_red>" + this.msg.raw("frozen") + "</dark_red>"));
        } else {
            long left = this.readyAt.getOrDefault(ability, 0L) - tick;
            if (left > 0L) {
                p.sendActionBar(this.msg.get("cooldown", "seconds", String.valueOf((left + 19L) / 20L)));
            } else {
                boolean teleport;
                switch (ability) {
                    case "teleport" -> teleport = this.teleport(p, alive);
                    case "whisper" -> teleport = this.whisper(p, alive, random);
                    case "apparition" -> teleport = this.apparition(p, alive, tick, random);
                    case "blackout" -> teleport = this.blackout(p, alive, tick);
                    default -> teleport = false;
                }

                boolean ok = teleport;
                if (ok) {
                    this.spend(ability, pages, tick);
                }

            }
        }
    }

    private boolean teleport(Player to, List<Player> players) {
        RayTraceResult rayTraceBlocks = to.rayTraceBlocks(this.cfg.asimTeleportRange);
        if (rayTraceBlocks != null && rayTraceBlocks.getHitBlock() != null) {
            BlockFace hitBlockFace = rayTraceBlocks.getHitBlockFace();
            Block relative = rayTraceBlocks.getHitBlock().getRelative(hitBlockFace == null ? BlockFace.UP : hitBlockFace);
            Location at = SlenderBody.ground(relative.getLocation().add(0.5, 0.0, 0.5), 2, 4);
            if (at != null && this.map.inRoam(at.getX(), at.getZ())) {
                double height = this.body.height();
                if (this.sight.observedByAny(players, at.clone().add(0.0, height * 0.55, 0.0), at.clone().add(0.0, height * 0.9, 0.0))) {
                    this.msg.send(to, "teleport-fail");
                    return false;
                } else {
                    at.setYaw(to.getLocation().getYaw());
                    to.teleport(at);
                    this.body.moveTo(at, (Location)null);
                    return true;
                }
            } else {
                this.msg.send(to, "teleport-fail");
                return false;
            }
        } else {
            this.msg.send(to, "teleport-fail");
            return false;
        }
    }

    private Player nearest(Player p, List<Player> players, double reach) {
        Player p2 = null;
        double best = reach;
        for (Player p3 : players) {
            if (p3.getWorld() == p.getWorld()) {
                double distance = p3.getLocation().distance(p.getLocation());
                if (distance <= best) {
                    best = distance;
                    p2 = p3;
                }
            }
        }

        return p2;
    }

    private boolean whisper(Player p, List<Player> players, Random random) {
        Player nearest = this.nearest(p, players, this.cfg.asimWhisperRange);
        if (nearest == null) {
            this.msg.send(p, "no-target");
            return false;
        } else {
            this.scares.whisper(nearest, random);
            this.scares.footsteps(nearest, random);
            return true;
        }
    }

    private boolean apparition(Player p, List<Player> players, long tick, Random random) {
        Location eyeLocation = p.getEyeLocation();
        Vec3 vec = SightService.vec(eyeLocation);
        Vec3 dir = SightService.dir(eyeLocation);
        Player nearest = null;
        double d = 15.0;
        for (Player p2 : players) {
            if (p2.getWorld() == p.getWorld() && !(p2.getLocation().distance(p.getLocation()) > 40.0)) {
                double angleBetweenDeg = SightMath.angleBetweenDeg(dir, SightService.vec(p2.getEyeLocation()).sub(vec));
                if (angleBetweenDeg < d) {
                    d = angleBetweenDeg;
                    nearest = p2;
                }
            }
        }

        if (nearest == null) {
            nearest = this.nearest(p, players, 40.0);
        }

        if (nearest != null && this.scares.apparition(nearest, tick, random)) {
            return true;
        } else {
            this.msg.send(p, "no-target");
            return false;
        }
    }

    private boolean blackout(Player p, List<Player> alive, long tick) {
        boolean ok = false;
        for (Player p2 : alive) {
            if (p2.getWorld() == p.getWorld() && !(p2.getLocation().distance(p.getLocation()) > this.cfg.asimBlackoutRadius)) {
                this.flashlights.disable(p2.getUniqueId(), tick + (long)this.cfg.asimBlackoutTicks);
                p2.playSound(p2.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 0.8F, 0.6F);
                ok = true;
            }
        }

        if (!ok) {
            this.msg.send(p, "no-target");
        }

        return ok;
    }

    public boolean tryGrab(Player p, Player prey, int pages, long tick) {
        if (!this.frozen && this.readyAt.getOrDefault("grab", 0L) <= tick) {
            if (p.getWorld() == prey.getWorld() && !(p.getLocation().distance(prey.getLocation()) > this.cfg.asimGrabDistance)) {
                this.spend("grab", pages, tick);
                this.killer.accept(prey, "grabbed");
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public void cleanup(Player p, Collection<Player> players) {
        if (p != null) {
            this.concealment.reveal(p);
            p.setWalkSpeed(0.2F);
            AttributeInstance attribute = p.getAttribute(Attribute.JUMP_STRENGTH);
            if (attribute != null) {
                attribute.setBaseValue(0.42);
            }

            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }

        this.body.remove();
        this.slender = null;
        this.frozen = false;
        this.readyAt.clear();
    }
}
