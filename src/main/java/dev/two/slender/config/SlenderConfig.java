package dev.two.slender.config;

import dev.two.slender.logic.Mist;
import dev.two.slender.logic.SoloRules;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public final class SlenderConfig {
    public final String world;
    public final int buildMaxBlocksPerTick;
    public final int buildMaxMsPerTick;
    public final int pages;
    public final int countdownSeconds;
    public final int fullCountdownSeconds;
    public final int escapeSeconds;
    /** El efecto Oscuridad puesto toda la partida (así era hasta 1.14). */
    public final boolean permanentDarkness;
    /** Nivel de la luz ambiental invisible de Hogwarts (0 = ninguna). Se pone al construir. */
    public final int ambientLight;
    /** Factor de tiempo según los supervivientes (partida suelta, huida y fases de La Noche Entera). */
    public final java.util.NavigableMap<Integer, Double> timeByPlayers;
    public final int endSeconds;
    public final int batteriesPerGame;
    private final int coopMin;
    private final int coopMax;
    private final int coopTime;
    private final int asimMin;
    private final int asimMax;
    private final int asimTime;
    public final double flashlightRange;
    public final double batteryDrainPerSecond;
    public final double batteryCharge;
    public final double staticLookRate;
    public final double staticLookHalfAngle;
    public final double staticLookMaxDistance;
    public final double staticProximityRate;
    public final double staticProximityRadius;
    public final double staticDecayRate;
    /** La nieve de tele a pantalla completa. */
    public final boolean staticSnow;
    public final double staminaDrain;
    public final double staminaRegen;
    public final double staminaRecoverAt;
    public final String slenderBody;
    public final String skinPlayer;
    public final String skinValue;
    public final String skinSignature;
    public final double slenderScale;
    /** La figura por piezas que ven los de Java. */
    public final boolean slenderFigure;
    public final double observeHalfAngle;
    public final double observeMaxDistance;
    public final double catchDistance;
    public final int isolationMinPlayersExclusive;
    public final double isolationRadius;
    public final double isolationSeconds;
    public final double asimTeleportRange;
    public final double asimTeleportCooldown;
    public final double asimWhisperRange;
    public final double asimWhisperCooldown;
    public final double asimApparitionCooldown;
    public final double asimBlackoutCooldown;
    public final double asimBlackoutRadius;
    public final double asimGrabDistance;
    public final double asimGrabCooldown;
    public final double asimCooldownReductionPerPage;
    public final int asimBlackoutTicks;
    public final List<String> pagePhrases;
    public final int hubFog;
    public final dev.two.slender.night.NightSettings night;
    /** El timbre de la noche del instituto. */
    public final dev.two.slender.night.BellRule.Settings bell;
    public final boolean hubMist;
    /** Campana y chispas en la salida durante la huida (1.11). */
    public final boolean escapeHint;
    /** Segundos sin páginas hasta que la más cercana empieza a susurrar (1.12); 0 = quitada. */
    public final int pageHintSeconds;
    /** Reglas de quien juega solo (1.13). */
    public final SoloRules solo;
    /** Y con dos (1.22). */
    public final SoloRules duo;
    /** Slender va por el camino andando y no solo en línea recta (1.22). */
    public final boolean roundCorners;
    /** Segundos sin páginas por cada punto de enfado en una partida suelta (1.17); se alarga como el reloj. */
    public final double angerSeconds;
    /** Cuántos sustos: 1 = lo normal, 2 = el doble, 0 = ninguno (1.17). */
    public final double scares;
    /** El ambiente de cada mapa (1.19): la hora, la niebla, las lámparas, las puertas, el fondo sonoro y su propio susto. */
    public final boolean dusk;
    public final Mist mist;
    public final boolean lampsGoOut;
    public final boolean doorsMove;
    public final boolean soundBed;
    public final boolean ownScares;
    /** El paquete propio (1.20): si se manda, de dónde se baja ({sha1} = el de esta versión), si hablan las voces y si los móviles ven la figura. */
    public final boolean packSend;
    public final String packUrl;
    public final boolean packVoices;
    public final boolean packPhone;
    /** Segundos donde no hay salida hasta que algo te saca de ahí; 0 = nunca (1.19). */
    public final double rescueSeconds;

    public SlenderConfig(FileConfiguration c) {
        this.world = c.getString("world", "slender");
        this.buildMaxBlocksPerTick = c.getInt("build.max-blocks-per-tick", 2000);
        this.buildMaxMsPerTick = c.getInt("build.max-ms-per-tick", 15);
        this.pages = c.getInt("game.pages", 8);
        this.countdownSeconds = c.getInt("game.countdown-seconds", 20);
        this.fullCountdownSeconds = c.getInt("game.full-countdown-seconds", 5);
        this.escapeSeconds = c.getInt("game.escape-seconds", 90);
        this.permanentDarkness = c.getBoolean("game.oscuridad-permanente", false);
        this.ambientLight = Math.max(0, Math.min(15, c.getInt("build.luz-ambiental", 8)));
        this.timeByPlayers = timeByPlayers(c.getConfigurationSection("game.tiempo-por-jugadores"));
        this.endSeconds = c.getInt("game.end-seconds", 10);
        this.batteriesPerGame = c.getInt("game.batteries-per-game", 6);
        this.coopMin = c.getInt("game.coop.min-players", 1);
        this.coopMax = c.getInt("game.coop.max-players", 8);
        this.coopTime = c.getInt("game.coop.time-limit-seconds", 1200);
        this.asimMin = c.getInt("game.asim.min-players", 3);
        this.asimMax = c.getInt("game.asim.max-players", 9);
        this.asimTime = c.getInt("game.asim.time-limit-seconds", 840);
        this.flashlightRange = c.getDouble("flashlight.range", 14.0);
        this.batteryDrainPerSecond = c.getDouble("flashlight.battery-drain-per-second", 0.15);
        this.batteryCharge = c.getDouble("flashlight.battery-charge", 40.0);
        this.staticLookRate = c.getDouble("static.look-rate", 18.0);
        this.staticLookHalfAngle = c.getDouble("static.look-half-angle", 30.0);
        this.staticLookMaxDistance = c.getDouble("static.look-max-distance", 48.0);
        this.staticProximityRate = c.getDouble("static.proximity-rate", 25.0);
        this.staticProximityRadius = c.getDouble("static.proximity-radius", 6.0);
        this.staticDecayRate = c.getDouble("static.decay-rate", 10.0);
        this.staticSnow = c.getBoolean("static.nieve", true);
        this.staminaDrain = c.getDouble("stamina.drain-per-second", 12.5);
        this.staminaRegen = c.getDouble("stamina.regen-per-second", 8.0);
        this.staminaRecoverAt = c.getDouble("stamina.recover-at", 30.0);
        this.slenderBody = c.getString("slender.body", "mannequin");
        this.slenderScale = c.getDouble("slender.scale", 1.45);
        this.slenderFigure = c.getBoolean("slender.figura", true);
        this.skinPlayer = c.getString("slender.skin.player", "");
        this.skinValue = c.getString("slender.skin.value", "");
        this.skinSignature = c.getString("slender.skin.signature", "");
        this.observeHalfAngle = c.getDouble("slender.observe-half-angle", 55.0);
        this.observeMaxDistance = c.getDouble("slender.observe-max-distance", 64.0);
        this.catchDistance = c.getDouble("slender.catch-distance", 1.5);
        this.isolationMinPlayersExclusive = c.getInt("isolation.min-players-exclusive", 4);
        this.isolationRadius = c.getDouble("isolation.radius", 25.0);
        this.isolationSeconds = c.getDouble("isolation.seconds", 40.0);
        this.asimTeleportRange = c.getDouble("asim.teleport-range", 40.0);
        this.asimTeleportCooldown = c.getDouble("asim.teleport-cooldown", 10.0);
        this.asimWhisperRange = c.getDouble("asim.whisper-range", 30.0);
        this.asimWhisperCooldown = c.getDouble("asim.whisper-cooldown", 15.0);
        this.asimApparitionCooldown = c.getDouble("asim.apparition-cooldown", 25.0);
        this.asimBlackoutCooldown = c.getDouble("asim.blackout-cooldown", 40.0);
        this.asimBlackoutRadius = c.getDouble("asim.blackout-radius", 20.0);
        this.asimBlackoutTicks = c.getInt("asim.blackout-ticks", 80);
        this.asimGrabDistance = c.getDouble("asim.grab-distance", 2.5);
        this.asimGrabCooldown = c.getDouble("asim.grab-cooldown", 3.0);
        this.asimCooldownReductionPerPage = c.getDouble("asim.cooldown-reduction-per-page", 0.05);
        this.hubFog = c.getInt("vestibulo.niebla", 2);
        this.night = dev.two.slender.night.NightSettings.from(c.getConfigurationSection("noche"));
        this.bell = dev.two.slender.night.BellRule.Settings.from(c.getConfigurationSection("noche-instituto.timbre"));
        this.hubMist = c.getBoolean("vestibulo.bruma", true);
        this.escapeHint = c.getBoolean("game.escape-hint", true);
        this.pageHintSeconds = c.getInt("game.page-hint-seconds", 120);
        this.solo = rules(c, "game.solo", new SoloRules(0.5, false, 8, 6.0, 3.0));
        this.duo = rules(c, "game.duo", new SoloRules(0.75, false, 4, 8.0, 5.0));
        this.roundCorners = c.getBoolean("slender.dobla-esquinas", true);
        this.angerSeconds = Math.max(10, c.getDouble("game.anger-seconds", 90.0));
        this.scares = Math.max(0, Math.min(4, c.getDouble("game.scares", 1.0)));
        this.dusk = c.getBoolean("ambiente.hora", true);
        this.mist = Mist.of(c.getString("ambiente.niebla", "normal"));
        this.lampsGoOut = c.getBoolean("ambiente.luces", true);
        this.doorsMove = c.getBoolean("ambiente.puertas", true);
        this.soundBed = c.getBoolean("ambiente.fondo", true);
        this.ownScares = c.getBoolean("ambiente.susto-propio", true);
        this.packSend = c.getBoolean("paquete.enviar", true);
        this.packUrl = c.getString("paquete.url"); // si aún no está en el archivo (recién actualizado), la que trae el jar
        this.packVoices = c.getBoolean("paquete.voces", true);
        this.packPhone = c.getBoolean("paquete.figura-movil", true);
        double rescue = c.getDouble("ambiente.rescate-segundos", 5.0);
        this.rescueSeconds = rescue <= 0 ? 0 : Math.max(3, rescue);
        List<String> pagePhrases = c.getStringList("page-phrases");
        this.pagePhrases = pagePhrases.isEmpty() ? List.of("SIEMPRE MIRA") : List.copyOf(pagePhrases);
    }

    private static SoloRules rules(FileConfiguration c, String at, SoloRules d) {
        return new SoloRules(c.getDouble(at + ".page-weight", d.pageWeight()), c.getBoolean(at + ".front-appear", d.frontAppear()),
                c.getInt(at + ".escape-grace-seconds", d.escapeGraceSeconds()), c.getDouble(at + ".escape-aggression", d.escapeAggression()),
                Math.max(0, c.getDouble(at + ".max-anger", d.maxAnger())));
    }

    private static java.util.NavigableMap<Integer, Double> timeByPlayers(ConfigurationSection section) {
        java.util.TreeMap<Integer, Double> map = new java.util.TreeMap<>();
        if (section != null) {
            for (String key : section.getKeys(false)) {
                try {
                    map.put(Integer.parseInt(key.trim()), section.getDouble(key));
                } catch (NumberFormatException e) {
                    // clave que no es un número de jugadores: se ignora
                }
            }
        }
        if (map.isEmpty()) {
            map.putAll(java.util.Map.of(1, 1.5, 2, 1.25, 3, 1.1, 4, 1.0));
        }
        return java.util.Collections.unmodifiableNavigableMap(map);
    }

    public int minPlayers(String mode) {
        return "asim".equals(mode) ? this.asimMin : this.coopMin;
    }

    public int maxPlayers(String mode) {
        return "asim".equals(mode) ? this.asimMax : this.coopMax;
    }

    public int timeLimit(String mode) {
        return "asim".equals(mode) ? this.asimTime : this.coopTime;
    }
}
