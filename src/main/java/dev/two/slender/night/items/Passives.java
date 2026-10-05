package dev.two.slender.night.items;

/** Las pasivas de las casas (spec B §4.2). Puro. */
public final class Passives {
    private Passives() {
    }

    /** Gryffindor (Valor): la estática sube más despacio. */
    public static double staticRate(Loadout l, ItemSettings s) {
        return l != null && l.house() == House.GRYFFINDOR ? 1.0 - s.courage(l.passiveLevel()) : 1.0;
    }

    /** Slytherin (Astucia): segundos de más corriendo antes de que Slender lo oiga. */
    public static double sprintBonus(Loadout l, ItemSettings s) {
        return l != null && l.house() == House.SLYTHERIN ? s.cunning(l.passiveLevel()) : 0.0;
    }

    /** Hufflepuff (Lealtad): duración del ritual si lleva la cabeza él. */
    public static double ritualSeconds(Loadout carrier, double base, ItemSettings s) {
        return carrier != null && carrier.house() == House.HUFFLEPUFF ? s.loyaltyRitual(carrier.passiveLevel()) : base;
    }

    /** Hufflepuff (Lealtad): pila con la que vuelve el revivido. */
    public static double reviveBattery(Loadout carrier, double base, ItemSettings s) {
        return carrier != null && carrier.house() == House.HUFFLEPUFF ? s.loyaltyBattery(carrier.passiveLevel()) : base;
    }

    /** Ravenclaw (Ingenio): a cuántos bloques ve chispas en las páginas; con el voto de grupo, todos al menos el nivel 1. */
    public static double sparkles(Loadout l, ItemSettings s, boolean groupSparkles) {
        double own = l != null && l.house() == House.RAVENCLAW ? s.wit(l.passiveLevel()) : 0.0;
        return groupSparkles ? Math.max(own, s.wit(1)) : own;
    }
}
