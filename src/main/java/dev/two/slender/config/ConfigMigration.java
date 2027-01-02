package dev.two.slender.config;

import org.bukkit.configuration.ConfigurationSection;

public final class ConfigMigration {
    public static final int VERSION = 6;

    private ConfigMigration() {
    }

    public static boolean migrate(ConfigurationSection c) {
        int configVersion = c.getInt("config-version", 1);
        if (configVersion >= VERSION) {
            return false;
        } else {
            if (configVersion < 2) {
                if (was(c, "flashlight.battery-drain-per-second", 0.6667)) {
                    c.set("flashlight.battery-drain-per-second", 0.2);
                }

                if (was(c, "flashlight.battery-charge", 35.0)) {
                    c.set("flashlight.battery-charge", 40);
                }
            }

            if (configVersion < 3) {
                if (!c.contains("vestibulo.niebla", true)) {
                    c.set("vestibulo.niebla", 2);
                }

                if (!c.contains("vestibulo.bruma", true)) {
                    c.set("vestibulo.bruma", true);
                }
            }

            if (configVersion < 4) {
                // 1.12: Terrenos limitado; la escala ×1,8 de la 1.11 sobra (si la cambió el admin, se queda)
                if (was(c, "noche.escala-tiempo.hw_terrenos", 1.8)) {
                    c.set("noche.escala-tiempo.hw_terrenos", null);
                }
            }

            if (configVersion < 5) {
                // 1.15: más tiempo (salas y pasillos) y la pila dura más; lo que se cambió a mano se queda
                raise(c, "game.coop.time-limit-seconds", 900, 1200);
                raise(c, "game.asim.time-limit-seconds", 600, 840);
                raise(c, "game.escape-seconds", 60, 90);
                raise(c, "noche.tiempo-base", 180, 240);
                raise(c, "noche.tiempo-por-pagina", 60, 90);
                raise(c, "flashlight.battery-drain-per-second", 0.2, 0.15);
            }

            if (configVersion < 6) {
                // 1.23: las ayudas de las órdenes, al día; la que se cambió a mano se queda
                forget(c, "messages.libro-uso", "<gray>Uso: <white>/slender libro guia|noche [jugador]</white></gray>");
                forget(c, "messages.noche-uso", "<gray>Uso: <white>/slender noche estado | terminar | fase N</white> (N de 1 a 7; solo con la noche esperando en la sala)</gray>");
                forget(c, "messages.usage", "<gray>Uso: <white>/slender [join <mapa> [coop|asim] | leave | list]</white></gray>");
            }

            c.set("config-version", VERSION);
            return true;
        }
    }

    /** Quita un texto que sigue como venía: al completarse el config entra el de ahora. */
    private static void forget(ConfigurationSection c, String path, String before) {
        if (before.equals(c.get(path, null))) {
            c.set(path, null);
        }
    }

    private static void raise(ConfigurationSection c, String path, Number before, Number now) {
        if (was(c, path, before.doubleValue())) {
            c.set(path, now);
        }
    }

    private static boolean was(ConfigurationSection config, String key, double value) {
        Object o = config.get(key, (Object)null);
        boolean ok;
        if (o instanceof Number number) {
            if (Math.abs(number.doubleValue() - value) < 0.001) {
                ok = true;
                return ok;
            }
        }

        ok = false;
        return ok;
    }
}
