package dev.two.slender.command;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.config.Msg;
import dev.two.slender.game.Game;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.EditOps;
import dev.two.slender.map.Hub;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapIds;
import dev.two.slender.map.MapValidator;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;

public final class EditorCommand {
    static final List<String> ACTIONS = List.of("spawn", "page", "battery", "gate", "exit", "bounds", "door", "name", "check", "show", "delete");
    private final SlenderPlugin plugin;
    private final Map<String, BlockPos> pos1 = new HashMap<>();

    public EditorCommand(SlenderPlugin plugin) {
        this.plugin = plugin;
    }

    private Msg msg() {
        return this.plugin.msg();
    }

    private Player editor(CommandSender to) {
        if (to instanceof Player p) {
            if (!p.getWorld().getName().equals(this.plugin.cfg().world)) {
                this.msg().send(p, "editor-wrong-world", "world", this.plugin.cfg().world);
                return null;
            } else {
                return p;
            }
        } else {
            this.msg().send(to, "players-only");
            return null;
        }
    }

    private static BlockPos feet(Location at) {
        return new BlockPos(at.getBlockX(), at.getBlockY(), at.getBlockZ());
    }

    private static String join(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length)).trim();
    }

    private ArenaMap save(ArenaMap out) {
        this.plugin.maps().put(out.id(), out);
        this.plugin.mapStore().save(out);
        this.plugin.games().drop(out.id());
        return out;
    }

    public void map(CommandSender sender, String[] args) {
        Player to = this.editor(sender);
        if (to != null) {
            if (args.length < 2) {
                this.msg().send(to, "editor-usage");
            } else {
                String lowerCase = args[1].toLowerCase(Locale.ROOT);
                if (lowerCase.equals("list")) {
                    this.msg().send(to, "list-header");
                    for (String id : this.plugin.catalog()) {
                        to.sendMessage(this.plugin.menu().statusLine(id));
                    }

                } else if (lowerCase.equals("create")) {
                    this.create(to, args);
                } else {
                    ArenaMap maps = this.plugin.maps().get(lowerCase);
                    if (maps == null) {
                        this.msg().send(to, "unknown-map", "map", lowerCase, "maps", String.join(", ", this.plugin.catalog()));
                    } else if (args.length < 3) {
                        this.msg().send(to, "editor-usage");
                    } else {
                        Optional<Game> game = this.plugin.games().game(lowerCase);
                        if (game.isPresent() && game.get().size() > 0) {
                            this.msg().send(to, "map-busy", "map", maps.displayName());
                        } else {
                            String which = args[2].toLowerCase(Locale.ROOT);
                            String text = args.length >= 4 ? args[3].toLowerCase(Locale.ROOT) : "";
                            Location at = to.getLocation();
                            ArenaMap save;
                            int i;
                            ArenaMap map;
                            switch (which) {
                                case "spawn":
                                    if (text.equals("add")) {
                                        save = this.save(maps.withSpawns(EditOps.plus(maps.spawns(), new Loc(at.getX(), at.getY(), at.getZ(), at.getYaw()))));
                                        this.msg().send(to, "editor-spawn-added", "count", String.valueOf(save.spawns().size()));
                                    } else if (text.equals("clear")) {
                                        this.save(maps.withSpawns(List.of()));
                                        this.msg().send(to, "editor-spawns-cleared");
                                    } else {
                                        this.msg().send(to, "editor-usage");
                                    }
                                    break;
                                case "page":
                                    if (text.equals("add")) {
                                        this.pageAdd(to, maps, args.length >= 5 ? join(args, 4) : "");
                                    } else if (text.equals("remove")) {
                                        i = EditOps.nearest(maps.pageSpots().stream().map(PageSpot::pos).toList(), at.getX(), at.getY(), at.getZ(), 4.0);
                                        if (i < 0) {
                                            this.msg().send(to, "editor-none-near");
                                            return;
                                        }

                                        map = this.save(maps.withPages(EditOps.minus(maps.pageSpots(), i)));
                                        this.msg().send(to, "editor-page-removed", "count", String.valueOf(map.pageSpots().size()));
                                    } else {
                                        this.msg().send(to, "editor-usage");
                                    }
                                    break;
                                case "battery":
                                    if (text.equals("add")) {
                                        save = this.save(maps.withBatteries(EditOps.plus(maps.batterySpots(), feet(at))));
                                        this.msg().send(to, "editor-battery-added", "count", String.valueOf(save.batterySpots().size()));
                                    } else if (text.equals("remove")) {
                                        i = EditOps.nearest(maps.batterySpots(), at.getX(), at.getY(), at.getZ(), 3.0);
                                        if (i < 0) {
                                            this.msg().send(to, "editor-none-near");
                                            return;
                                        }

                                        map = this.save(maps.withBatteries(EditOps.minus(maps.batterySpots(), i)));
                                        this.msg().send(to, "editor-battery-removed", "count", String.valueOf(map.batterySpots().size()));
                                    } else {
                                        this.msg().send(to, "editor-usage");
                                    }
                                    break;
                                case "gate":
                                    if (text.equals("add")) {
                                        Block targetBlockExact = to.getTargetBlockExact(6);
                                        if (targetBlockExact == null || targetBlockExact.getType().isAir()) {
                                            this.msg().send(to, "editor-no-target");
                                            return;
                                        }

                                        BlockPos one = new BlockPos(targetBlockExact.getX(), targetBlockExact.getY(), targetBlockExact.getZ());
                                        String block = maps.gate().isEmpty() ? targetBlockExact.getBlockData().getAsString() : maps.gateBlock();
                                        List gate = maps.gate().contains(one) ? maps.gate() : EditOps.plus(maps.gate(), one);
                                        ArenaMap save2 = this.save(maps.withGate(gate, block));
                                        this.msg().send(to, "editor-gate-added", "count", String.valueOf(save2.gate().size()), "block", block);
                                    } else if (text.equals("clear")) {
                                        this.save(maps.withGate(List.of(), "minecraft:air"));
                                        this.msg().send(to, "editor-gate-cleared");
                                    } else {
                                        this.msg().send(to, "editor-usage");
                                    }
                                    break;
                                case "exit":
                                case "bounds":
                                case "door":
                                    this.corner(to, maps, which, text, feet(at));
                                    break;
                                case "name":
                                    String name = args.length >= 4 ? join(args, 3) : "";
                                    if (name.isEmpty()) {
                                        this.msg().send(to, "editor-usage");
                                        return;
                                    }

                                    this.save(maps.withDisplayName(name));
                                    this.msg().send(to, "editor-name-set", "name", name);
                                    break;
                                case "check":
                                    this.check(to, maps);
                                    break;
                                case "show":
                                    this.show(to, maps);
                                    break;
                                case "delete":
                                    if (!text.equals("confirm")) {
                                        this.msg().send(to, "editor-delete-confirm", "map", maps.id());
                                        return;
                                    }

                                    this.plugin.games().drop(maps.id());
                                    this.plugin.maps().remove(maps.id());
                                    this.plugin.mapStore().delete(maps.id());
                                    this.plugin.hub().hub().filter((hub) -> {
                                        return hub.doors().containsKey(maps.id());
                                    }).ifPresent((hub) -> {
                                        this.plugin.hub().setHub(hub.withoutDoor(maps.id()));
                                    });
                                    this.msg().send(to, "editor-deleted", "map", maps.id());
                                    break;
                                default:
                                    this.msg().send(to, "editor-usage");
                            }

                        }
                    }
                }
            }
        }
    }

    private void create(Player to, String[] args) {
        if (args.length < 4) {
            this.msg().send(to, "editor-usage");
        } else {
            String id = args[2].toLowerCase(Locale.ROOT);
            if (!MapIds.valid(id)) {
                this.msg().send(to, "editor-bad-id");
            } else if (!this.plugin.maps().containsKey(id) && !this.plugin.builds().builder(id).isPresent()) {
                this.save(ArenaMap.draft(id, join(args, 3), to.getWorld().getName(), feet(to.getLocation())));
                this.msg().send(to, "editor-created", "map", id);
            } else {
                this.msg().send(to, "editor-exists", "map", id);
            }
        }
    }

    private void pageAdd(Player p, ArenaMap map, String hint) {
        RayTraceResult rayTraceBlocks = p.rayTraceBlocks(6.0);
        Block hitBlock = rayTraceBlocks == null ? null : rayTraceBlocks.getHitBlock();
        if (hitBlock != null && rayTraceBlocks.getHitBlockFace() != null && EditOps.wallFace(rayTraceBlocks.getHitBlockFace().name())) {
            String name = rayTraceBlocks.getHitBlockFace().name();
            if (!hitBlock.getRelative(rayTraceBlocks.getHitBlockFace()).getType().isAir()) {
                this.msg().send(p, "editor-page-blocked");
            } else {
                BlockPos pos = EditOps.front(new BlockPos(hitBlock.getX(), hitBlock.getY(), hitBlock.getZ()), name);
                String label = hint.isEmpty() ? "página " + (map.pageSpots().size() + 1) : hint;
                ArenaMap save = this.save(map.withPages(EditOps.plus(map.pageSpots(), new PageSpot(pos, name, label))));
                this.msg().send(p, "editor-page-added", "label", label, "count", String.valueOf(save.pageSpots().size()));
            }
        } else {
            this.msg().send(p, "editor-page-face");
        }
    }

    private void corner(Player p, ArenaMap args, String which, String text, BlockPos pos) {
        String id = String.valueOf(p.getUniqueId());
        String text2 = id + ":" + args.id() + ":" + which;
        if (text.equals("pos1")) {
            this.pos1.put(text2, pos);
            this.msg().send(p, "editor-pos1");
        } else if (!text.equals("pos2")) {
            this.msg().send(p, "editor-usage");
        } else {
            BlockPos pos2 = this.pos1.get(text2);
            if (pos2 == null) {
                this.msg().send(p, "editor-need-pos1");
            } else {
                Zone bounds = Zone.of(pos2, pos);
                switch (which) {
                    case "exit":
                        this.save(args.withExit(bounds.tall(3)));
                        this.msg().send(p, "editor-exit-set");
                        break;
                    case "bounds":
                        this.save(args.withBounds(bounds));
                        this.msg().send(p, "editor-bounds-set");
                        break;
                    default:
                        Optional<Hub> hub = this.plugin.hub().hub();
                        if (hub.isEmpty()) {
                            this.msg().send(p, "hub-missing");
                            return;
                        }

                        this.plugin.hub().setHub(hub.get().withDoor(args.id(), bounds.tall(3)));
                        this.msg().send(p, "editor-door-set", "map", args.displayName());
                }

                this.pos1.remove(text2);
            }
        }
    }

    private void check(Player to, ArenaMap players) {
        List<MapValidator.Problem> problems = MapValidator.problems(players, this.plugin.cfg().pages);
        if (problems.isEmpty()) {
            this.msg().send(to, "editor-check-ok", "map", players.displayName());
        } else {
            this.msg().send(to, "editor-check-header", "map", players.displayName());
            for (MapValidator.Problem problem : problems) {
                to.sendMessage(this.msg().get(problem.key(), "count", problem.count(), "need", problem.need()));
            }

        }
    }

    private void show(Player p, ArenaMap map) {
        this.msg().send(p, "editor-show");
        Zone zone = this.plugin.hub().hub().map((hub) -> {
            return hub.doors().get(map.id());
        }).orElse(null);
        int[] a = new int[]{0};
        BukkitTask[] tasks = new BukkitTask[1];
        tasks[0] = Bukkit.getScheduler().runTaskTimer(this.plugin, (Runnable)(() -> {
            if (p.isOnline() && ++a[0] <= 20) {
                for (Loc loc : map.spawns()) {
                    dot(p, Particle.HAPPY_VILLAGER, loc.x(), loc.y() + 0.3, loc.z(), 6);
                }

                for (PageSpot pageSpot : map.pageSpots()) {
                    dot(p, Particle.END_ROD, pageSpot.pos().x() + 0.5, pageSpot.pos().y() + 0.5, pageSpot.pos().z() + 0.5, 2);
                }

                for (BlockPos pos : map.batterySpots()) {
                    dot(p, Particle.WAX_ON, pos.x() + 0.5, pos.y() + 0.3, pos.z() + 0.5, 4);
                }

                for (BlockPos pos : map.gate()) {
                    dot(p, Particle.FLAME, pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5, 3);
                }

                if (map.hasExit()) {
                    outline(p, new Zone(map.exitMin(), map.exitMax()));
                }

                if (zone != null) {
                    outline(p, zone);
                }

                border(p, map.bounds());
            } else {
                tasks[0].cancel();
            }
        }), 0L, 10L);
    }

    private static void dot(Player p, Particle kind, double x, double y, double z, int count) {
        Location at = p.getLocation();
        if (Math.abs(x - at.getX()) <= 48 && Math.abs(z - at.getZ()) <= 48) {
            p.spawnParticle(kind, x, y, z, count, 0.15, 0.15, 0.15, 0.0);
        }
    }

    private static void outline(Player p, Zone zone) {
        int x1 = zone.min().x();
        int x2 = zone.max().x() + 1;
        int z1 = zone.min().z();
        int z2 = zone.max().z() + 1;
        if ((long) (x2 - x1) * (z2 - z1) > 4000) {
            return;
        }
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (x == x1 || x == x2 || z == z1 || z == z2) {
                    dot(p, Particle.SOUL_FIRE_FLAME, x, zone.min().y() + 0.1, z, 1);
                    dot(p, Particle.SOUL_FIRE_FLAME, x, zone.max().y() + 0.9, z, 1);
                }
            }
        }
    }

    private static void border(Player p, Zone zone) {
        double y = p.getLocation().getY() + 1.2;
        for (int x = zone.min().x(); x <= zone.max().x() + 1; x += 2) {
            dot(p, Particle.CRIT, x, y, zone.min().z(), 1);
            dot(p, Particle.CRIT, x, y, zone.max().z() + 1, 1);
        }
        for (int z = zone.min().z(); z <= zone.max().z() + 1; z += 2) {
            dot(p, Particle.CRIT, zone.min().x(), y, z, 1);
            dot(p, Particle.CRIT, zone.max().x() + 1, y, z, 1);
        }
    }

    public void hub(CommandSender sender, String[] texts) {
        Player to = this.editor(sender);
        if (to != null) {
            String lowerCase = texts.length >= 2 ? texts[1].toLowerCase(Locale.ROOT) : "";
            Location at = to.getLocation();
            switch (lowerCase) {
                case "set":
                    Loc spawn = new Loc(at.getX(), at.getY(), at.getZ(), at.getYaw());
                    Hub hub = this.plugin.hub().hub().map((hub2) -> {
                        return hub2.withSpawn(spawn);
                    }).orElse(new Hub(to.getWorld().getName(), spawn, (Zone)null, Map.of()));
                    this.plugin.hub().setHub(hub);
                    this.msg().send(to, "hub-set");
                    break;
                case "exit":
                    Optional<Hub> found = this.plugin.hub().hub();
                    if (found.isEmpty()) {
                        this.msg().send(to, "hub-missing");
                        return;
                    }

                    String text = texts.length >= 3 ? texts[2].toLowerCase(Locale.ROOT) : "";
                    String id = String.valueOf(to.getUniqueId()) + ":hub:exit";
                    if (text.equals("pos1")) {
                        this.pos1.put(id, feet(at));
                        this.msg().send(to, "editor-pos1");
                    } else if (text.equals("pos2")) {
                        BlockPos pos = this.pos1.remove(id);
                        if (pos == null) {
                            this.msg().send(to, "editor-need-pos1");
                            return;
                        }

                        this.plugin.hub().setHub(found.get().withExit(Zone.of(pos, feet(at)).tall(3)));
                        this.msg().send(to, "hub-exit-set");
                    } else {
                        this.msg().send(to, "editor-usage");
                    }
                    break;
                default:
                    this.msg().send(to, "editor-usage");
            }

        }
    }

    public List<String> complete(String[] texts) {
        ArrayList<String> out = new ArrayList<>();
        if (texts[0].equalsIgnoreCase("hub")) {
            if (texts.length == 2) {
                out.addAll(List.of("set", "exit"));
            } else if (texts.length == 3 && texts[1].equalsIgnoreCase("exit")) {
                out.addAll(List.of("pos1", "pos2"));
            }

            return out;
        } else {
            if (texts.length == 2) {
                out.add("list");
                out.add("create");
                out.addAll(this.plugin.maps().keySet());
            } else if (texts.length == 3 && this.plugin.maps().containsKey(texts[1].toLowerCase(Locale.ROOT))) {
                out.addAll(ACTIONS);
            } else if (texts.length == 4) {
                List list;
                switch (texts[2].toLowerCase(Locale.ROOT)) {
                    case "spawn":
                    case "gate":
                        list = List.of("add", "clear");
                        break;
                    case "page":
                    case "battery":
                        list = List.of("add", "remove");
                        break;
                    case "exit":
                    case "bounds":
                    case "door":
                        list = List.of("pos1", "pos2");
                        break;
                    case "delete":
                        list = List.of("confirm");
                        break;
                    default:
                        list = List.of();
                }

                out.addAll(list);
            }

            return out;
        }
    }
}
