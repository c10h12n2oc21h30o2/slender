package dev.two.slender.night.items;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Números de las casas y los objetos (config.yml → noche.objetos y noche.poder; spec B §11.4). Los valores por nivel
 * van en listas; un nivel fuera de rango se acota y una lista corta toma la de por defecto.
 */
public record ItemSettings(List<Double> lumosRangeL, List<Double> lumosAbsenceL, double lumosStatic, double lumosWard,
                           List<Double> mapSecondsL, double mapStatic, List<Double> chocolateReliefL,
                           List<Double> chocolateRadiusL, List<Double> dustRadiusL, List<Double> dustSecondsL,
                           double dustSeparation, double dustMemory, double dustTooClose, double capeSeconds,
                           double capeBreak, double potionSeconds, double potionEnd, int chests, double chestRare,
                           List<Double> courageL, List<Double> witL, List<Double> loyaltyRitualL,
                           List<Double> loyaltyBatteryL, List<Double> cunningL, int levelsPerStep,
                           double powerAggression, double powerStatic) {

    public static ItemSettings defaults() {
        return from(null);
    }

    public static ItemSettings from(ConfigurationSection noche) {
        R r = new R(noche);
        return new ItemSettings(
                r.l("objetos.lumos.alcance", 12, 16, 20), r.l("objetos.lumos.ausencia", 5, 5, 15),
                r.d("objetos.lumos.estatica", 0.30), r.d("objetos.lumos.resistencia", 30),
                r.l("objetos.mapa.segundos", 20, 30, 40), r.d("objetos.mapa.estatica", 1.25),
                r.l("objetos.chocolate.baja", 0.40, 0.60, 1.00), r.l("objetos.chocolate.radio", 5, 7, 9),
                r.l("objetos.polvo.radio", 4, 5, 6), r.l("objetos.polvo.segundos", 8, 10, 12),
                r.d("objetos.polvo.separacion", 10), r.d("objetos.polvo.recuerdo", 30), r.d("objetos.polvo.encima", 4),
                r.d("objetos.capa.segundos", 20), r.d("objetos.capa.rompe", 8),
                r.d("objetos.pocion.segundos", 15), r.d("objetos.pocion.acaba", 10),
                Math.max(0, r.i("objetos.baules", 3)), r.d("objetos.baul-raro", 0.10),
                r.l("objetos.pasivas.valor", 0.15, 0.25), r.l("objetos.pasivas.ingenio", 12, 20),
                r.l("objetos.pasivas.lealtad-ritual", 6, 4), r.l("objetos.pasivas.lealtad-pila", 65, 80),
                r.l("objetos.pasivas.astucia", 2, 4),
                Math.max(1, r.i("poder.niveles-por-escalon", 4)), r.d("poder.agresividad", 0.25), r.d("poder.estatica", 0.02));
    }

    private static double at(List<Double> l, int level) {
        return l.get(Math.max(1, Math.min(l.size(), level)) - 1);
    }

    public double lumosRange(int level) {
        return at(this.lumosRangeL, level);
    }

    public double lumosAbsence(int level) {
        return at(this.lumosAbsenceL, level);
    }

    public double mapSeconds(int level) {
        return at(this.mapSecondsL, level);
    }

    public double chocolateRelief(int level) {
        return at(this.chocolateReliefL, level);
    }

    public double chocolateRadius(int level) {
        return at(this.chocolateRadiusL, level);
    }

    public double dustRadius(int level) {
        return at(this.dustRadiusL, level);
    }

    public double dustSeconds(int level) {
        return at(this.dustSecondsL, level);
    }

    public double courage(int level) {
        return at(this.courageL, level);
    }

    public double wit(int level) {
        return at(this.witL, level);
    }

    public double loyaltyRitual(int level) {
        return at(this.loyaltyRitualL, level);
    }

    public double loyaltyBattery(int level) {
        return at(this.loyaltyBatteryL, level);
    }

    public double cunning(int level) {
        return at(this.cunningL, level);
    }

    private record R(ConfigurationSection c) {
        int i(String k, int def) {
            return this.c == null ? def : this.c.getInt(k, def);
        }

        double d(String k, double def) {
            return this.c == null ? def : this.c.getDouble(k, def);
        }

        List<Double> l(String k, double... def) {
            List<Double> got = this.c == null ? List.of() : this.c.getDoubleList(k);
            if (got.size() == def.length) {
                return List.copyOf(got);
            }
            return java.util.Arrays.stream(def).boxed().toList();
        }
    }
}
