package dev.two.slender.game;

import dev.two.slender.logic.Impostor;
import dev.two.slender.logic.Loudness;
import dev.two.slender.logic.Stage;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.profile.PlayerTextures;

/** Alguien de espaldas al fondo que no es quien parece (1.19): el alumno de las Aulas y Filch con su farol en los Terrenos. */
final class ImpostorAct implements OwnAct {
    /** Quién parece: la piel (de las que trae el juego), la talla, la ropa, lo que se le oye y la luz que lleva. */
    enum Guise {
        PUPIL("voz.pupil", "entity/player/slim/noor", PlayerTextures.SkinModel.SLIM, 0.88, 0x14121B, false, Sound.ENTITY_GHAST_AMBIENT, -19.7, 1.75, 9),
        FILCH("voz.filch", "entity/player/wide/zuri", PlayerTextures.SkinModel.CLASSIC, 1, 0x2B1D13, true, Sound.ENTITY_CAT_STRAY_AMBIENT, -28.3, 0.75, 11),
        PATIENT("susurro.4", "entity/player/wide/steve", PlayerTextures.SkinModel.CLASSIC, 1, 0xB9BDB4, false, Sound.ENTITY_GHAST_AMBIENT, -19.7, 0.6, 9),
        /** Xosé, el conserje del instituto, con su linterna y la bata gris: de azul marino no se le veía detrás del agua. */
        KEEPER("susurro.5", "entity/player/wide/sunny", PlayerTextures.SkinModel.CLASSIC, 1, 0xAEB6BA, true, Sound.ENTITY_CAT_STRAY_AMBIENT, -28.3, 0.6, 11);

        /** Las pieles que trae el juego: en un grupo, cada uno con la suya. */
        private static final String[] FACES = {"noor", "efe", "kai", "makena", "ari", "sunny", "zuri", "alex", "steve"};

        /** Lo que dice antes de volverse. */
        final String line;
        final String skin;
        final PlayerTextures.SkinModel model;
        final double scale;
        final int cloth;
        final boolean lantern;
        final Sound voice;
        final double source;
        final double pitch;
        final int glow;

        Guise(String line, String skin, PlayerTextures.SkinModel model, double scale, int cloth, boolean lantern, Sound voice, double source, double pitch,
                int glow) {
            this.line = line;
            this.skin = skin;
            this.model = model;
            this.scale = scale;
            this.cloth = cloth;
            this.lantern = lantern;
            this.voice = voice;
            this.source = source;
            this.pitch = pitch;
            this.glow = glow;
        }

        ResolvableProfile profile() {
            return this.wearing(this.skin);
        }

        /** El que hace ese número en un grupo. */
        ResolvableProfile profile(int i) {
            return this.wearing("entity/player/" + (this.model == PlayerTextures.SkinModel.SLIM ? "slim/" : "wide/") + FACES[i % FACES.length]);
        }

        private ResolvableProfile wearing(String skin) {
            return ResolvableProfile.resolvableProfile().skinPatch(b -> b.body(Key.key(skin)).model(this.model)).build();
        }

        void dress(Mannequin m) {
            m.getEquipment().setChestplate(this.dyed(Material.LEATHER_CHESTPLATE));
            m.getEquipment().setLeggings(this.dyed(Material.LEATHER_LEGGINGS));
            m.getEquipment().setBoots(this.dyed(Material.LEATHER_BOOTS));
            if (this.lantern) {
                m.getEquipment().setHelmet(this.dyed(Material.LEATHER_HELMET));
                m.getEquipment().setItemInMainHand(ItemStack.of(Material.LANTERN));
            }
        }

        private ItemStack dyed(Material piece) {
            ItemStack out = ItemStack.of(piece);
            out.editMeta(LeatherArmorMeta.class, m -> m.setColor(Color.fromRGB(this.cloth)));
            return out;
        }
    }

    /** Mejor a un lado, donde no está mirando; si no cabe o no se gira, delante, en lo que falla la linterna. */
    private static final Stage.Zone ASIDE = new Stage.Zone(10, 19, 34, 130);
    private static final Stage.Zone IN_VIEW = new Stage.Zone(11, 20, 0, 34);
    private static final double LEVEL = -27;
    private static final int LOAD = 10;
    private static final int DARK = 8;
    private static final double NEAR = 8;
    /** Lo que se queda callado antes de volverse (ticks). */
    private static final int PAUSE = 8;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final Guise guise;
    private final Random rnd;
    private Doll doll;
    private long start = -1;
    private Impostor mind;
    private Location at;
    private Location lamp;
    /** Dónde le va a salir delante, y cuándo. */
    private double[] inView;
    private long show;
    /** Cuándo se vuelve, si ya lo han descubierto. */
    private long turns = -1;
    private Reveal reveal;

    private ImpostorAct(ScareKit kit, Player p, SlenderBody body, Guise guise, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.guise = guise;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, Player p, SlenderBody body, List<double[]> cells, Guise guise, Random rnd) {
        return place(kit, p, cells, false, rnd) == null ? Optional.empty() : Optional.of(new ImpostorAct(kit, p, body, guise, rnd));
    }

    /** @param inView solo donde lo tenga delante, y entero */
    private static double[] place(ScareKit kit, Player p, List<double[]> cells, boolean inView, Random rnd) {
        Location eye = p.getEyeLocation();
        return (inView ? Stream.of(IN_VIEW) : Stream.of(ASIDE, IN_VIEW)).flatMap(z -> Stage.pick(cells, eye.getX(), p.getLocation().getY(), eye.getZ(), eye.getYaw(), z, rnd).stream())
                .filter(c -> ScareKit.fits(eye.getWorld(), c) && (inView ? kit.whole(eye, c) : kit.visible(eye, c)))
                // antes en el suelo por el que anda que encima de un banco
                .min(Comparator.comparing(c -> Math.abs(c[1] - p.getLocation().getY()) > 0.6)).orElse(null);
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.start < 0) {
            this.start = tick;
            this.doll = new Doll(this.kit.plugin, this.p, this.guise.profile(), this.guise.scale, Pose.STANDING, this.guise::dress);
            this.kit.flashlights.flicker(this.p.getUniqueId(), LOAD + 4);
        }
        if (tick - this.start < LOAD) {
            return true;
        }
        if (this.at == null) {
            double[] c = place(this.kit, this.p, this.kit.floor.apply(this.p.getLocation()), false, this.rnd);
            if (c == null) {
                return false;
            }
            this.stand(c);
            this.mind = new Impostor(tick, this.kit.voices.takes(this.p, this.guise.line));
        }
        if (this.inView != null && tick >= this.show) {
            this.kit.dark(this.p, this.lamp);
            this.stand(this.inView);
            this.inView = null;
        }
        Location head = this.at.clone().add(0, 1.6 * this.guise.scale, 0);
        double away = Math.hypot(this.at.getX() - this.p.getX(), this.at.getZ() - this.p.getZ());
        if (this.turns < 0 && !this.lure(tick, head, away)) {
            return false;
        }
        if (this.turns >= 0 && (tick >= this.turns || away < Impostor.TOUCH)) {
            this.leave();
            this.reveal = new Reveal(this.kit, this.p, this.body, away > NEAR ? this.ahead() : this.at, ScareKit.Sting.SHRIEK, tick);
        }
        return true;
    }

    /** De espaldas, esperando a que se acerque o lo mire de más; false si se cansa. */
    private boolean lure(long tick, Location head, double away) {
        switch (this.mind.step(tick, this.kit.sight.looksAt(this.p, 40, 40, head, this.at.clone().add(0, 0.9, 0)), away)) {
            case SOB -> {
                double near = Math.min(8, away);
                this.kit.play(this.p, Atmosphere.towards(this.p, head, near), this.guise.voice,
                        Loudness.volume(this.guise.source, LEVEL, near), this.guise.pitch);
            }
            case SHOW -> this.stepOut(tick);
            case REVEAL -> {
                long says = this.kit.voices.say(this.p, Atmosphere.towards(this.p, head, 3), this.guise.line, -17);
                this.turns = says > 0 ? tick + says + PAUSE : tick;
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
            }
        }
        return true;
    }

    /** No se ha girado: delante, si cabe, y que no lo vea aparecer. */
    private void stepOut(long tick) {
        this.inView = place(this.kit, this.p, this.kit.floor.apply(this.p.getLocation()), true, this.rnd);
        if (this.inView != null) {
            this.show = tick + DARK;
            this.mind.shown(this.show);
            this.kit.flashlights.flicker(this.p.getUniqueId(), DARK + 4);
        }
    }

    /** Si lo descubre de lejos, por mirarlo demasiado, no está allí: está delante de él. */
    private Location ahead() {
        return this.kit.ahead(this.p, this.rnd).orElse(this.at);
    }

    /** De espaldas a él. */
    private void stand(double[] c) {
        this.at = new Location(this.p.getWorld(), c[0], c[1], c[2]);
        this.at.setDirection(this.at.toVector().subtract(this.p.getLocation().toVector()).setY(0));
        this.doll.put(this.at);
        this.lamp = this.kit.light(this.p, this.at.clone().add(0, 1, 0), this.guise.glow);
    }

    private void leave() {
        this.doll.remove();
        this.kit.dark(this.p, this.lamp);
        this.lamp = null;
    }

    @Override
    public boolean noticed() {
        return this.reveal != null || this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        if (this.doll != null) {
            this.leave();
        }
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
