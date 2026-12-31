package dev.two.slender.night;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.bukkit.configuration.ConfigurationSection;

/** Números de LA NOCHE ENTERA (config.yml → noche:). Lo que falte toma el valor por defecto de la spec. */
public record NightSettings(List<Integer> pagesBase, NavigableMap<Integer, Double> playerFactor, int pagesMin, int pagesMax,
                            int timeBase, int timePerPage, double aggressionPerPhase, double escapePerPhase,
                            double staticPerPhase, int candlesStart, int candlesMax, int maxMembers, double frequencyPerPhase, Lights lights,
                            Sprint sprint, Heads heads, Flash flash, Mimic mimic, Chase chase, Altar altar, Snitch snitch,
                            dev.two.slender.night.items.ItemSettings items, java.util.Map<String, Double> timeScale,
                            double angerSeconds, Headless headless, Lookalike lookalike) {

    public record Lights(double radius, double minSec, double maxSec, double lookDrain) {
    }

    public record Sprint(double threshold, double dropPerPhase, double distance) {
    }

    public record Heads(double radius, double seconds, double grabSeconds) {
    }

    public record Flash(double cooldown, double chance, double seconds, double staticBump) {
    }

    public record Mimic(double cooldown, double chance, double minDist, double maxDist, double reveal, double duration,
                        double staticBump) {
    }

    public record Chase(double radius, double chance, double speed, double duration, double cooldown) {
    }

    /** Le quita la cabeza a quien juega solo (1.21): lo que tiene para volver a por ella, y a cuánto despierta, andando. */
    public record Headless(double seconds, double near, double far) {
        public Headless {
            double least = Math.min(near, far);
            far = Math.max(near, far);
            near = least;
        }

        public boolean on() {
            return this.seconds > 0;
        }
    }

    /** El doble de quien juega solo (1.21): a cuánto sale por detrás, lo que anda, y los segundos de luz que lo deshacen. */
    public record Lookalike(double cooldown, double chance, double behind, double speed, double light, double duration, double staticBump) {
        public boolean on() {
            return this.chance > 0;
        }
    }

    public record Altar(double seconds, double radius, double cooldown, double battery) {
    }

    public record Snitch(double everyMin, double everyMax, double duration, double speed, double flee, double catchDist) {
    }

    /**
     * Escala del tiempo por página de las secciones grandes (1.11): lo que se anda de media del spawn a una página.
     * Terrenos, limitado en 1.12 (≈73 pasos de media), ya no la necesita.
     */
    static final java.util.Map<String, Double> TIME_SCALE = java.util.Map.of("hw_torres", 1.1);

    public static NightSettings defaults() {
        return from(null);
    }

    public static NightSettings from(ConfigurationSection c) {
        Reader r = new Reader(c);
        TreeMap<Integer, Double> factor = new TreeMap<>();
        ConfigurationSection f = c == null ? null : c.getConfigurationSection("factor-jugadores");
        if (f != null) {
            for (String k : f.getKeys(false)) {
                try {
                    factor.put(Integer.parseInt(k.trim()), f.getDouble(k));
                } catch (NumberFormatException e) {
                    // clave que no es un número de jugadores: se ignora
                }
            }
        }
        if (factor.isEmpty()) {
            factor.put(1, 0.75);
            factor.put(2, 1.0);
            factor.put(4, 1.25);
            factor.put(6, 1.5);
        } else if (factor.floorKey(1) == null) {
            factor.put(1, factor.firstEntry().getValue());
        }
        List<Integer> base = c == null ? List.of() : c.getIntegerList("paginas-base");
        if (base.size() != 7) {
            base = List.of(3, 4, 5, 5, 6, 7, 8);
        }
        return new NightSettings(List.copyOf(new ArrayList<>(base)), java.util.Collections.unmodifiableNavigableMap(factor),
                r.i("paginas-min", 2), r.i("paginas-max", 12), r.i("tiempo-base", 240), r.i("tiempo-por-pagina", 90),
                r.d("agresividad-por-fase", 0.5), r.d("huida-por-fase", 0.3), r.d("estatica-por-fase", 0.08),
                r.i("velas-inicio", 2), r.i("velas-max", 4), Math.max(1, r.i("max-miembros", 8)), r.d("frecuencia-por-fase", 0.25),
                new Lights(r.d("luces.radio", 12), r.d("luces.min", 30), r.d("luces.max", 60), r.d("luces.pila-mirando", 6.0)),
                new Sprint(r.d("correr.umbral", 6.0), r.d("correr.baja-por-fase", 0.5), r.d("correr.distancia", 0.6)),
                new Heads(r.d("cabezas.radio", 8), r.d("cabezas.segundos", 20), r.d("cabezas.coger", 2)),
                new Flash(r.d("fogonazo.enfriamiento", 90), r.d("fogonazo.prob", 0.02), r.d("fogonazo.segundos", 3),
                        r.d("fogonazo.estatica", 15)),
                new Mimic(r.d("suplantar.enfriamiento", 120), r.d("suplantar.prob", 0.03), r.d("suplantar.min", 15),
                        r.d("suplantar.max", 30), r.d("suplantar.revela", 4), r.d("suplantar.dura", 30),
                        r.d("suplantar.estatica", 30)),
                new Chase(r.d("perseguir.radio", 20), r.d("perseguir.prob", 0.35), r.d("perseguir.velocidad", 3.5),
                        r.d("perseguir.dura", 8), r.d("perseguir.enfriamiento", 30)),
                new Altar(r.d("caldero.segundos", 8), r.d("caldero.radio", 3), r.d("caldero.enfriamiento", 60),
                        r.d("caldero.pila", 50)),
                new Snitch(r.d("snitch.cada-min", 120), r.d("snitch.cada-max", 240), r.d("snitch.dura", 45),
                        r.d("snitch.velocidad", 5.0), r.d("snitch.huye", 6), r.d("snitch.atrapa", 1.2)),
                dev.two.slender.night.items.ItemSettings.from(c), timeScale(c),
                Math.max(10, r.d("enfado-cada", 125)), new Headless(r.d("sin-cabeza.segundos", 30),
                        r.d("sin-cabeza.cerca", 18), r.d("sin-cabeza.lejos", 32)),
                new Lookalike(r.d("doble.enfriamiento", 120), r.d("doble.prob", 0.03), r.d("doble.detras", 22), r.d("doble.velocidad", 4.0),
                        r.d("doble.alumbrar", 2), r.d("doble.dura", 30), r.d("doble.estatica", 30)));
    }

    /** La lista de escala-tiempo entera si está en el config (solo números positivos); si no, la de serie. */
    private static java.util.Map<String, Double> timeScale(ConfigurationSection c) {
        ConfigurationSection t = c == null ? null : c.getConfigurationSection("escala-tiempo");
        if (t == null) {
            return TIME_SCALE;
        }
        java.util.Map<String, Double> out = new java.util.HashMap<>();
        for (String k : t.getKeys(false)) {
            if (t.isDouble(k) || t.isInt(k)) {
                double v = t.getDouble(k);
                if (v > 0) {
                    out.put(k, v);
                }
            }
        }
        return java.util.Map.copyOf(out);
    }

    private record Reader(ConfigurationSection c) {
        int i(String k, int def) {
            return this.c == null ? def : this.c.getInt(k, def);
        }

        double d(String k, double def) {
            return this.c == null ? def : this.c.getDouble(k, def);
        }
    }
}
