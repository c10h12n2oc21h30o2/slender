package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.night.BellRule.Cue;
import dev.two.slender.night.BellRule.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** El timbre: cuándo suena, a quién oye, qué da y cuándo se calla. */
class BellRuleTest {
    private static final BellRule.Settings SET = BellRule.Settings.from(null);
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID LEO = UUID.randomUUID();
    private final BellRule bell = new BellRule(SET, 0, new Random(7));
    private final Map<UUID, Spot> at = new HashMap<>(Map.of(ANA, new Spot(0, 1, 0, false), LEO, new Spot(9, 1, 9, false)));
    private double now;
    private boolean wait;

    /** Lo que pasa de dos en dos ticks hasta ese segundo: «segundo: qué». */
    private List<String> until(double end) {
        List<String> out = new ArrayList<>();
        while (this.now < end) {
            this.now += 0.1;
            BellRule.Step s = this.bell.step(this.now, () -> this.wait, this.at);
            if (s.cue() != Cue.NONE) {
                out.add(s.cue() + "");
            }
            s.heard().forEach(h -> out.add(h.equals(ANA) ? "oye a Ana" : "oye a Leo"));
        }
        return out;
    }

    /** Hasta que empieza a sonar. */
    private void ring() {
        while (this.bell.step(this.now += 0.1, () -> this.wait, this.at).cue() != Cue.RING) {
            assertTrue(this.now < 1000, "no suena nunca");
        }
    }

    private void move(UUID who, double x, boolean sneaking) {
        this.at.put(who, new Spot(x, 1, 0, sneaking));
    }

    @Test
    void theNumbersOfTheDesign() {
        assertEquals(new BellRule.Settings(150, 240, 4, 8, 1.5, 20), SET);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(getClass().getResourceAsStream("/config.yml"), java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(SET, BellRule.Settings.from(y.getConfigurationSection("noche-instituto.timbre")), "los del config.yml son los mismos");
        assertTrue(SET.on());
        y.set("noche-instituto.timbre.cada-min", 0);
        assertFalse(BellRule.Settings.from(y.getConfigurationSection("noche-instituto.timbre")).on(), "con 0 se quita");
    }

    @Test
    void itRingsEveryTwoAndAHalfToFourMinutes() {
        for (int seed = 0; seed < 60; seed++) {
            BellRule b = new BellRule(SET, 100, new Random(seed));
            double t = 100;
            double last = 100;
            for (int i = 0; i < 4; i++) {
                while (b.step(t += 0.1, () -> false, this.at).cue() != Cue.RING) {
                    assertTrue(t - last < 300, "no suena");
                }
                double from = i == 0 ? last : last + 12;
                assertTrue(t - from >= 149.9 && t - from <= 240.2, "suena a los " + (t - from));
                last = t;
            }
        }
    }

    /** Cuatro segundos sonando y ocho de escucha. Si nadie se mueve, pasa de largo. */
    @Test
    void nobodyMoves() {
        ring();
        double start = this.now;
        assertEquals(List.of(), until(start + 3.8));
        move(ANA, 3, false); // mientras suena aún se puede
        assertEquals(List.of("LISTEN"), until(start + 4.2));
        assertEquals(List.of(), until(start + 11.8));
        assertEquals(List.of("CALM"), until(start + 12.2));
    }

    /** Más de bloque y medio, y una sola vez cada uno. Lo de los demás no cambia. */
    @Test
    void whoMovesIsHeard() {
        ring();
        until(this.now + 4.5);
        move(ANA, 1.4, false);
        assertEquals(List.of(), until(this.now + 1), "bloque y medio de margen, por el retraso");
        move(ANA, 1.6, false);
        assertEquals(List.of("oye a Ana"), until(this.now + 1));
        move(ANA, 9, false);
        assertEquals(List.of("END"), until(this.now + 8), "ni otra vez a ella, ni premio");
    }

    /** Agachado se puede andar lo que se quiera, y al ponerse de pie se cuenta desde ahí. */
    @Test
    void crouchingIsSilent() {
        ring();
        until(this.now + 4.5);
        for (double x = 0; x <= 4; x += 0.2) {
            move(ANA, x, true);
            assertEquals(List.of(), until(this.now + 0.1));
        }
        move(ANA, 5, false);
        assertEquals(List.of(), until(this.now + 0.5));
        move(ANA, 6, false);
        assertEquals(List.of("oye a Ana"), until(this.now + 0.5));
    }

    /** Quien vuelve del caldero a media escucha: se cuenta desde donde aparece. */
    @Test
    void whoComesBackIsMeasuredFromThere() {
        this.at.remove(LEO);
        ring();
        until(this.now + 5);
        this.at.put(LEO, new Spot(50, 1, 50, false));
        assertEquals(List.of(), until(this.now + 1));
        this.at.remove(LEO);
        until(this.now + 0.5);
        this.at.put(LEO, new Spot(80, 1, 50, false));
        assertEquals(List.of(), until(this.now + 1), "murió y volvió en otro sitio");
    }

    /** Con él delante, persiguiendo, o con un ritual: no suena hasta diez segundos después de que acabe. */
    @Test
    void itWaitsForItsMoment() {
        this.wait = true;
        assertEquals(List.of(), until(400));
        this.wait = false;
        assertEquals(List.of(), until(409));
        assertEquals(List.of("RING"), until(411));
    }

    /** Si algo de eso empieza a media escucha, se deja: ni oye ni premia. */
    @Test
    void itIsDroppedWithoutPunishment() {
        ring();
        until(this.now + 5);
        this.wait = true;
        move(ANA, 30, false);
        assertEquals(List.of("DROPPED"), until(this.now + 1));
        this.wait = false;
        assertEquals(List.of(), until(this.now + 140));
        assertEquals(List.of("RING"), until(this.now + 102).subList(0, 1), "y vuelve a sonar cuando le toca");
    }

    /** Del instituto, de la segunda a la última; en Hogwarts, nunca. */
    @Test
    void whereItRings() {
        assertEquals(2, NightStory.INSTITUTO.bell());
        assertEquals(0, NightStory.HOGWARTS.bell());
        for (int t = 1; t <= 7; t++) {
            assertEquals(t >= 2 && t <= 5, t <= 5 && NightStory.INSTITUTO.rings(t));
            assertFalse(NightStory.HOGWARTS.rings(t));
        }
    }
}
