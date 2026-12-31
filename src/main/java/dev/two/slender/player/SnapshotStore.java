package dev.two.slender.player;

import dev.two.slender.io.AtomicFiles;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Cómo venía cada uno (inventario, sitio, vida…): se guarda al entrar en Slender y se le devuelve al salir. */
public final class SnapshotStore {
    private static final double JUMP = 0.42;

    private final File dir;
    private final Logger log;

    public SnapshotStore(File dir, Logger log) {
        this.dir = dir;
        this.log = log;
        if (!dir.exists() && !dir.mkdirs()) {
            log.warning("No se pudo crear " + dir);
        }
    }

    public PlayerSnapshot capture(Player p) {
        ItemStack[] items = Arrays.stream(p.getInventory().getContents()).map(i -> i == null ? ItemStack.empty() : i).toArray(ItemStack[]::new);
        List<String> effects = new ArrayList<>();
        for (PotionEffect e : p.getActivePotionEffects()) {
            effects.add(e.getType().getKey() + ";" + e.getDuration() + ";" + e.getAmplifier() + ";" + e.isAmbient() + ";" + e.hasParticles()
                    + ";" + e.hasIcon());
        }
        Location at = p.getLocation();
        String place = at.getWorld().getName() + "," + at.getX() + "," + at.getY() + "," + at.getZ() + "," + at.getYaw() + "," + at.getPitch();
        return new PlayerSnapshot(Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items)), p.getLevel(), p.getExp(),
                p.getHealth(), p.getFoodLevel(), p.getSaturation(), p.getGameMode().name(), p.getWalkSpeed(), p.getFlySpeed(),
                p.getAllowFlight(), effects, place, p.getViewDistance(), p.getSendViewDistance());
    }

    public Location location(PlayerSnapshot s) {
        String[] f = s.location().split(",");
        World world = f.length == 6 ? Bukkit.getWorld(f[0]) : null;
        return world == null ? null : new Location(world, Double.parseDouble(f[1]), Double.parseDouble(f[2]), Double.parseDouble(f[3]),
                Float.parseFloat(f[4]), Float.parseFloat(f[5]));
    }

    /** Su inventario; vacío (y dicho en la consola) si lo guardado no se puede leer. */
    Optional<ItemStack[]> items(PlayerSnapshot s, String owner) {
        try {
            return Optional.of(ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(s.itemsBase64())));
        } catch (RuntimeException | LinkageError e) {
            this.log.severe("No se pudo leer el inventario guardado de " + owner + ": " + e);
            return Optional.empty();
        }
    }

    private static void apply(Player p, PlayerSnapshot s, ItemStack[] items) {
        resetForGame(p);
        p.getInventory().setContents(Arrays.copyOf(items, p.getInventory().getSize()));
        for (String line : s.effects()) {
            String[] f = line.split(";");
            NamespacedKey key = f.length == 6 ? NamespacedKey.fromString(f[0]) : null;
            PotionEffectType type = key == null ? null : Registry.EFFECT.get(key);
            if (type != null) {
                p.addPotionEffect(new PotionEffect(type, Integer.parseInt(f[1]), Integer.parseInt(f[2]), Boolean.parseBoolean(f[3]),
                        Boolean.parseBoolean(f[4]), Boolean.parseBoolean(f[5])));
            }
        }
        p.setLevel(s.level());
        p.setExp(Math.max(0F, Math.min(0.9999F, s.exp())));
        p.setHealth(Math.max(1, Math.min(maxHealth(p), s.health())));
        p.setFoodLevel(s.food());
        p.setSaturation(s.saturation());
        applyState(p, s);
    }

    private static double maxHealth(Player p) {
        AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
        return max == null ? 20 : max.getValue();
    }

    private static void applyState(Player p, PlayerSnapshot s) {
        try {
            p.setGameMode(GameMode.valueOf(s.gameMode()));
        } catch (IllegalArgumentException e) {
            p.setGameMode(GameMode.SURVIVAL);
        }
        p.setWalkSpeed(s.walkSpeed());
        p.setFlySpeed(s.flySpeed());
        p.setAllowFlight(s.allowFlight());
        applyView(p, s);
    }

    public static void applyView(Player p, PlayerSnapshot s) {
        if (s.viewDistance() > 1) {
            p.setViewDistance(s.viewDistance());
        }
        if (s.sendViewDistance() > 1) {
            p.setSendViewDistance(s.sendViewDistance());
        }
    }

    /** Todo menos el inventario, que ya se lo ha devuelto otro plugin (Multiverse-Inventories). */
    public boolean restoreState(Player p) {
        Optional<PlayerSnapshot> saved = this.load(p.getUniqueId());
        saved.ifPresent(s -> {
            applyState(p, s);
            this.delete(p.getUniqueId());
        });
        return saved.isPresent();
    }

    /** Como venía. Si su inventario no se puede leer, el fichero no se borra: se aparta para que un admin lo recupere (1.22). */
    public boolean restore(Player p, boolean bringBack) {
        Optional<PlayerSnapshot> saved = this.load(p.getUniqueId());
        if (saved.isEmpty()) {
            return false;
        }
        PlayerSnapshot s = saved.get();
        if (bringBack) {
            Location home = this.location(s);
            p.teleport(home != null ? home : Bukkit.getWorlds().getFirst().getSpawnLocation());
        }
        Optional<ItemStack[]> items = this.items(s, p.getName());
        apply(p, s, items.orElseGet(() -> new ItemStack[0]));
        if (items.isPresent()) {
            this.delete(p.getUniqueId());
        } else {
            this.putAside(p.getUniqueId());
            p.sendMessage(Component.text("Slender no ha podido leer tu inventario guardado. No se ha borrado: avisa a un admin.", NamedTextColor.RED));
        }
        return true;
    }

    public static void resetForGame(Player p) {
        p.getInventory().clear();
        for (PotionEffect e : List.copyOf(p.getActivePotionEffects())) {
            p.removePotionEffect(e.getType());
        }
        p.setHealth(maxHealth(p));
        p.setFoodLevel(20);
        p.setSaturation(20F);
        p.setFireTicks(0);
        p.setLevel(0);
        p.setExp(0F);
        p.setGameMode(GameMode.ADVENTURE);
        p.setWalkSpeed(0.2F);
        p.setFlySpeed(0.1F);
        p.setFlying(false);
        p.setAllowFlight(false);
        AttributeInstance jump = p.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) {
            jump.setBaseValue(JUMP);
        }
    }

    public void save(UUID id, PlayerSnapshot s) {
        YamlConfiguration yml = new YamlConfiguration();
        SnapshotCodec.toMap(s).forEach(yml::set);
        try {
            AtomicFiles.write(this.file(id), yml.saveToString()); // a prueba de apagones
        } catch (IOException e) {
            this.log.severe("No se pudo guardar la instantánea de " + id + ": " + e.getMessage());
        }
    }

    public Optional<PlayerSnapshot> load(UUID id) {
        File file = this.file(id);
        if (!file.exists()) {
            return Optional.empty();
        }
        try {
            return Optional.of(SnapshotCodec.fromMap(YamlConfiguration.loadConfiguration(file).getValues(false)));
        } catch (RuntimeException e) {
            this.log.severe("Instantánea corrupta " + file.getName() + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    public boolean has(UUID id) {
        return this.file(id).exists();
    }

    public void delete(UUID id) {
        File file = this.file(id);
        if (file.exists() && !file.delete()) {
            this.log.warning("No se pudo borrar " + file);
        }
    }

    /** Lo guarda con otro nombre, sin tocar lo que lleva dentro; vacío si no hay nada o no se pudo. */
    Optional<File> putAside(UUID id) {
        File file = this.file(id);
        for (int i = 1; file.exists() && i < 1000; i++) {
            File kept = new File(this.dir, id + ".ilegible-" + i);
            if (!kept.exists() && file.renameTo(kept)) {
                this.log.severe("Guardado aparte, sin borrar: " + kept);
                return Optional.of(kept);
            }
        }
        return Optional.empty();
    }

    private File file(UUID id) {
        return new File(this.dir, id + ".yml");
    }
}
