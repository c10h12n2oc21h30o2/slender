package dev.two.slender.config;

import org.bukkit.configuration.ConfigurationSection;

public final class ConfigMigration {
    public static final int VERSION = 5;

    private ConfigMigration() {
    }

    public static boolean migrate(ConfigurationSection var0) {
        int var1 = var0.getInt("config-version", 1);
        if (var1 >= VERSION) {
            return false;
        } else {
            if (var1 < 2) {
                if (was(var0, "flashlight.battery-drain-per-second", 0.6667)) {
                    var0.set("flashlight.battery-drain-per-second", 0.2);
                }

                if (was(var0, "flashlight.battery-charge", 35.0)) {
                    var0.set("flashlight.battery-charge", 40);
                }
            }

            if (var1 < 3) {
                if (!var0.contains("vestibulo.niebla", true)) {
                    var0.set("vestibulo.niebla", 2);
                }

                if (!var0.contains("vestibulo.bruma", true)) {
                    var0.set("vestibulo.bruma", true);
                }
            }

            if (var1 < 4) {
                // 1.12: Terrenos limitado; la escala ×1,8 de la 1.11 sobra (si la cambió el admin, se queda)
                if (was(var0, "noche.escala-tiempo.hw_terrenos", 1.8)) {
                    var0.set("noche.escala-tiempo.hw_terrenos", null);
                }
            }

            if (var1 < 5) {
                // 1.15: más tiempo (salas y pasillos) y la pila dura más; lo que se cambió a mano se queda
                raise(var0, "game.coop.time-limit-seconds", 900, 1200);
                raise(var0, "game.asim.time-limit-seconds", 600, 840);
                raise(var0, "game.escape-seconds", 60, 90);
                raise(var0, "noche.tiempo-base", 180, 240);
                raise(var0, "noche.tiempo-por-pagina", 60, 90);
                raise(var0, "flashlight.battery-drain-per-second", 0.2, 0.15);
            }

            var0.set("config-version", VERSION);
            return true;
        }
    }

    private static void raise(ConfigurationSection c, String path, Number before, Number now) {
        if (was(c, path, before.doubleValue())) {
            c.set(path, now);
        }
    }

    private static boolean was(ConfigurationSection var0, String var1, double var2) {
        Object var5 = var0.get(var1, (Object)null);
        boolean var10000;
        if (var5 instanceof Number var4) {
            if (Math.abs(var4.doubleValue() - var2) < 0.001) {
                var10000 = true;
                return var10000;
            }
        }

        var10000 = false;
        return var10000;
    }
}
