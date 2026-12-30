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
    public final boolean hubMist;
    /** Campana y chispas en la salida durante la huida (1.11). */
    public final boolean escapeHint;
    /** Segundos sin páginas hasta que la más cercana empieza a susurrar (1.12); 0 = quitada. */
    public final int pageHintSeconds;
    /** Reglas de quien juega solo (1.13). */
    public final SoloRules solo;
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

    public SlenderConfig(FileConfiguration var1) {
        this.world = var1.getString("world", "slender");
        this.buildMaxBlocksPerTick = var1.getInt("build.max-blocks-per-tick", 2000);
        this.buildMaxMsPerTick = var1.getInt("build.max-ms-per-tick", 15);
        this.pages = var1.getInt("game.pages", 8);
        this.countdownSeconds = var1.getInt("game.countdown-seconds", 20);
        this.fullCountdownSeconds = var1.getInt("game.full-countdown-seconds", 5);
        this.escapeSeconds = var1.getInt("game.escape-seconds", 90);
        this.permanentDarkness = var1.getBoolean("game.oscuridad-permanente", false);
        this.ambientLight = Math.max(0, Math.min(15, var1.getInt("build.luz-ambiental", 8)));
        this.timeByPlayers = timeByPlayers(var1.getConfigurationSection("game.tiempo-por-jugadores"));
        this.endSeconds = var1.getInt("game.end-seconds", 10);
        this.batteriesPerGame = var1.getInt("game.batteries-per-game", 6);
        this.coopMin = var1.getInt("game.coop.min-players", 1);
        this.coopMax = var1.getInt("game.coop.max-players", 8);
        this.coopTime = var1.getInt("game.coop.time-limit-seconds", 1200);
        this.asimMin = var1.getInt("game.asim.min-players", 3);
        this.asimMax = var1.getInt("game.asim.max-players", 9);
        this.asimTime = var1.getInt("game.asim.time-limit-seconds", 840);
        this.flashlightRange = var1.getDouble("flashlight.range", 14.0);
        this.batteryDrainPerSecond = var1.getDouble("flashlight.battery-drain-per-second", 0.15);
        this.batteryCharge = var1.getDouble("flashlight.battery-charge", 40.0);
        this.staticLookRate = var1.getDouble("static.look-rate", 18.0);
        this.staticLookHalfAngle = var1.getDouble("static.look-half-angle", 30.0);
        this.staticLookMaxDistance = var1.getDouble("static.look-max-distance", 48.0);
        this.staticProximityRate = var1.getDouble("static.proximity-rate", 25.0);
        this.staticProximityRadius = var1.getDouble("static.proximity-radius", 6.0);
        this.staticDecayRate = var1.getDouble("static.decay-rate", 10.0);
        this.staticSnow = var1.getBoolean("static.nieve", true);
        this.staminaDrain = var1.getDouble("stamina.drain-per-second", 12.5);
        this.staminaRegen = var1.getDouble("stamina.regen-per-second", 8.0);
        this.staminaRecoverAt = var1.getDouble("stamina.recover-at", 30.0);
        this.slenderBody = var1.getString("slender.body", "mannequin");
        this.slenderScale = var1.getDouble("slender.scale", 1.45);
        this.slenderFigure = var1.getBoolean("slender.figura", true);
        this.skinPlayer = var1.getString("slender.skin.player", "");
        this.skinValue = var1.getString("slender.skin.value", "");
        this.skinSignature = var1.getString("slender.skin.signature", "");
        this.observeHalfAngle = var1.getDouble("slender.observe-half-angle", 55.0);
        this.observeMaxDistance = var1.getDouble("slender.observe-max-distance", 64.0);
        this.catchDistance = var1.getDouble("slender.catch-distance", 1.5);
        this.isolationMinPlayersExclusive = var1.getInt("isolation.min-players-exclusive", 4);
        this.isolationRadius = var1.getDouble("isolation.radius", 25.0);
        this.isolationSeconds = var1.getDouble("isolation.seconds", 40.0);
        this.asimTeleportRange = var1.getDouble("asim.teleport-range", 40.0);
        this.asimTeleportCooldown = var1.getDouble("asim.teleport-cooldown", 10.0);
        this.asimWhisperRange = var1.getDouble("asim.whisper-range", 30.0);
        this.asimWhisperCooldown = var1.getDouble("asim.whisper-cooldown", 15.0);
        this.asimApparitionCooldown = var1.getDouble("asim.apparition-cooldown", 25.0);
        this.asimBlackoutCooldown = var1.getDouble("asim.blackout-cooldown", 40.0);
        this.asimBlackoutRadius = var1.getDouble("asim.blackout-radius", 20.0);
        this.asimBlackoutTicks = var1.getInt("asim.blackout-ticks", 80);
        this.asimGrabDistance = var1.getDouble("asim.grab-distance", 2.5);
        this.asimGrabCooldown = var1.getDouble("asim.grab-cooldown", 3.0);
        this.asimCooldownReductionPerPage = var1.getDouble("asim.cooldown-reduction-per-page", 0.05);
        this.hubFog = var1.getInt("vestibulo.niebla", 2);
        this.night = dev.two.slender.night.NightSettings.from(var1.getConfigurationSection("noche"));
        this.hubMist = var1.getBoolean("vestibulo.bruma", true);
        this.escapeHint = var1.getBoolean("game.escape-hint", true);
        this.pageHintSeconds = var1.getInt("game.page-hint-seconds", 120);
        this.solo = new SoloRules(var1.getDouble("game.solo.page-weight", 0.5),
                var1.getBoolean("game.solo.front-appear", false), var1.getInt("game.solo.escape-grace-seconds", 8),
                var1.getDouble("game.solo.escape-aggression", 6.0), Math.max(0, var1.getDouble("game.solo.max-anger", 3.0)));
        this.angerSeconds = Math.max(10, var1.getDouble("game.anger-seconds", 90.0));
        this.scares = Math.max(0, Math.min(4, var1.getDouble("game.scares", 1.0)));
        this.dusk = var1.getBoolean("ambiente.hora", true);
        this.mist = Mist.of(var1.getString("ambiente.niebla", "normal"));
        this.lampsGoOut = var1.getBoolean("ambiente.luces", true);
        this.doorsMove = var1.getBoolean("ambiente.puertas", true);
        this.soundBed = var1.getBoolean("ambiente.fondo", true);
        this.ownScares = var1.getBoolean("ambiente.susto-propio", true);
        this.packSend = var1.getBoolean("paquete.enviar", true);
        this.packUrl = var1.getString("paquete.url"); // si aún no está en el archivo (recién actualizado), la que trae el jar
        this.packVoices = var1.getBoolean("paquete.voces", true);
        this.packPhone = var1.getBoolean("paquete.figura-movil", true);
        double rescue = var1.getDouble("ambiente.rescate-segundos", 5.0);
        this.rescueSeconds = rescue <= 0 ? 0 : Math.max(3, rescue);
        List var2 = var1.getStringList("page-phrases");
        this.pagePhrases = var2.isEmpty() ? List.of("SIEMPRE MIRA") : List.copyOf(var2);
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

    public int minPlayers(String var1) {
        return "asim".equals(var1) ? this.asimMin : this.coopMin;
    }

    public int maxPlayers(String var1) {
        return "asim".equals(var1) ? this.asimMax : this.coopMax;
    }

    public int timeLimit(String var1) {
        return "asim".equals(var1) ? this.asimTime : this.coopTime;
    }
}
