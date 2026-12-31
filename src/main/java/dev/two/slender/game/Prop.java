package dev.two.slender.game;

import dev.two.slender.logic.LightDiff;
import dev.two.slender.logic.Loudness;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;

/** Algo quieto que solo ve un jugador y que cambia de sitio cuando no lo mira (1.19). */
abstract class Prop {
    final ScareKit kit;
    final Player p;

    Prop(ScareKit kit, Player p) {
        this.kit = kit;
        this.p = p;
    }

    /** ¿Cabe con los pies en esa casilla? */
    abstract boolean fits(World w, double[] c);

    /** Ahí, mirando hacia donde mira ese sitio. */
    abstract void put(Location at);

    abstract void remove();

    /** Lo que se le oye al moverse. */
    abstract void rustle(Location at);

    /** Lo que dice cuando ya está cerca (1.20). */
    abstract String line();

    /** Una armadura vacía, negra: la de hierro no se distingue de la piedra. */
    static final class Armor extends Prop {
        private ArmorStand stand;

        Armor(ScareKit kit, Player p) {
            super(kit, p);
        }

        @Override
        boolean fits(World w, double[] c) {
            return ScareKit.fits(w, c);
        }

        @Override
        void put(Location at) {
            if (this.stand != null) {
                this.stand.teleport(at);
                return;
            }
            this.stand = at.getWorld().spawn(at, ArmorStand.class, a -> {
                a.setVisibleByDefault(false);
                a.setPersistent(false);
                a.setInvulnerable(true);
                a.setGravity(false);
                a.setInvisible(true);
                a.setBasePlate(false);
                a.setArms(true);
                a.setMarker(true);
                a.getScoreboardTags().add(SlenderBody.TAG);
                EntityEquipment worn = a.getEquipment();
                worn.setHelmet(ItemStack.of(Material.NETHERITE_HELMET));
                worn.setChestplate(ItemStack.of(Material.NETHERITE_CHESTPLATE));
                worn.setLeggings(ItemStack.of(Material.NETHERITE_LEGGINGS));
                worn.setBoots(ItemStack.of(Material.NETHERITE_BOOTS));
                worn.setItemInMainHand(ItemStack.of(Material.IRON_SWORD));
                a.setHeadPose(new EulerAngle(Math.toRadians(8), 0, Math.toRadians(6)));
                a.setRightArmPose(new EulerAngle(Math.toRadians(-18), 0, Math.toRadians(6)));
                a.setLeftArmPose(new EulerAngle(0, 0, Math.toRadians(-6)));
            });
            this.p.showEntity(this.kit.plugin, this.stand);
        }

        @Override
        void remove() {
            if (this.stand != null) {
                this.stand.remove();
            }
        }

        @Override
        String line() {
            return "voz.armor";
        }

        @Override
        void rustle(Location at) {
            this.kit.play(this.p, at, Sound.ENTITY_IRON_GOLEM_STEP, 1, 0.6);
            this.kit.play(this.p, at, Sound.ITEM_ARMOR_EQUIP_CHAIN, 1, 0.6);
        }
    }

    /** Uno de un grupo (1.22): espera bajo el suelo hasta que se le pone en su sitio. */
    static final class Person extends Prop {
        private static final double LEVEL = -27;

        private final ImpostorAct.Guise guise;
        private final Doll doll;

        /** @param i qué cara le toca; menos de 0, ninguno: solo para mirar si cabe */
        Person(ScareKit kit, Player p, ImpostorAct.Guise guise, int i) {
            super(kit, p);
            this.guise = guise;
            this.doll = i < 0 ? null : new Doll(kit.plugin, p, guise.profile(i), guise.scale, Pose.STANDING, guise::dress);
        }

        @Override
        boolean fits(World w, double[] c) {
            return ScareKit.fits(w, c);
        }

        @Override
        void put(Location at) {
            this.doll.put(at);
        }

        @Override
        void remove() {
            this.doll.remove();
        }

        @Override
        String line() {
            return this.guise.line;
        }

        @Override
        void rustle(Location at) {
            this.kit.play(this.p, at, this.guise.voice, Loudness.volume(this.guise.source, LEVEL, at.distance(this.p.getEyeLocation())), this.guise.pitch);
        }
    }

    /** Bloques que no están: el espantapájaros del maizal y un árbol seco con las ramas como brazos. */
    static final class Blocks extends Prop {
        enum Shape { SCARECROW, TREE }

        /** Los bloques ya leídos: se prueba en muchos sitios antes de elegir uno. */
        private static final Map<String, BlockData> MADE = new HashMap<>();

        private final Shape shape;
        private final Map<Location, BlockData> now = new HashMap<>();
        private final Set<Long> cells = new HashSet<>();

        Blocks(ScareKit kit, Player p, Shape shape) {
            super(kit, p);
            this.shape = shape;
        }

        @Override
        boolean fits(World w, double[] c) {
            double over = c[1] - Math.floor(c[1]);
            if (over > 0.1 && over < 0.9) {
                return false;
            }
            Set<Long> taken = this.kit.reserved();
            return this.build(new Location(w, c[0], c[1], c[2]), this.p.getX() - c[0], this.p.getZ() - c[2]).keySet().stream().allMatch(at -> {
                Block b = at.getBlock();
                return b.isPassable() && !b.isLiquid() && !taken.contains(LightDiff.pack(b.getX(), b.getY(), b.getZ()));
            });
        }

        /** Los bloques con los pies ahí y de cara a ese lado: los brazos, de lado para quien esté enfrente. */
        private Map<Location, BlockData> build(Location feet, double dx, double dz) {
            Location base = new Location(feet.getWorld(), Math.floor(feet.getX()), Math.ceil(feet.getY() - 0.1), Math.floor(feet.getZ()));
            boolean alongX = Math.abs(dz) >= Math.abs(dx);
            int ax = alongX ? 1 : 0;
            int az = alongX ? 0 : 1;
            Map<Location, BlockData> out = new HashMap<>();
            if (this.shape == Shape.SCARECROW) {
                String arms = alongX ? "oak_fence[east=true,west=true]" : "oak_fence[north=true,south=true]";
                String face = alongX ? dz > 0 ? "south" : "north" : dx > 0 ? "east" : "west";
                put(out, base, 0, 0, 0, "oak_fence");
                put(out, base, 0, 1, 0, "hay_block[axis=y]");
                put(out, base, ax, 1, az, arms);
                put(out, base, -ax, 1, -az, arms);
                put(out, base, 0, 2, 0, "carved_pumpkin[facing=" + face + "]");
            } else {
                // blanco como un hueso; las ramas, finas y levantadas: de lejos, alguien con los brazos en alto
                for (int up = 0; up < 5; up++) {
                    put(out, base, 0, up, 0, "stripped_pale_oak_log[axis=y]");
                }
                String across = alongX ? "pale_oak_fence[east=true,west=true]" : "pale_oak_fence[north=true,south=true]";
                for (int side : new int[]{1, -1}) {
                    int at = side > 0 ? 3 : 2;
                    String back = alongX ? side > 0 ? "west" : "east" : side > 0 ? "north" : "south";
                    put(out, base, side * ax, at, side * az, across);
                    put(out, base, side * 2 * ax, at, side * 2 * az, "pale_oak_fence[" + back + "=true]");
                    put(out, base, side * 2 * ax, at + 1, side * 2 * az, "pale_oak_fence");
                    put(out, base, side * 2 * ax, at + 2, side * 2 * az, "pale_oak_fence");
                }
            }
            return out;
        }

        private static void put(Map<Location, BlockData> out, Location base, int x, int y, int z, String state) {
            out.put(base.clone().add(x, y, z), MADE.computeIfAbsent(state, s -> Bukkit.createBlockData("minecraft:" + s)));
        }

        @Override
        void put(Location at) {
            this.remove();
            this.now.putAll(this.build(at, at.getDirection().getX(), at.getDirection().getZ()));
            this.now.keySet().forEach(l -> this.cells.add(LightDiff.pack(l.getBlockX(), l.getBlockY(), l.getBlockZ())));
            this.kit.paint(this.cells);
            this.p.sendMultiBlockChange(this.now);
        }

        @Override
        void remove() {
            if (!this.now.isEmpty()) {
                this.now.replaceAll((l, painted) -> l.getBlock().getBlockData());
                this.p.sendMultiBlockChange(this.now);
                this.kit.unpaint(this.cells);
                this.now.clear();
                this.cells.clear();
            }
        }

        @Override
        String line() {
            return this.shape == Shape.TREE ? "voz.tree" : "voz.scarecrow";
        }

        @Override
        void rustle(Location at) {
            this.kit.play(this.p, at, Sound.ENTITY_CREAKING_SWAY, 1, 0.6);
            this.kit.play(this.p, at, this.shape == Shape.TREE ? Sound.BLOCK_WOOD_BREAK : Sound.ITEM_ARMOR_EQUIP_LEATHER, 1, 0.6);
        }
    }
}
