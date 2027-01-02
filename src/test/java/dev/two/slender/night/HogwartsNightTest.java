package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.logic.Dusk;
import dev.two.slender.logic.SoloRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * La noche de Hogwarts, tal como era en la 1.22.0: lo esperado se sacó de aquel código antes de que el modo admitiera
 * otra historia. Si algo de aquí cambia, ha cambiado la noche de Hogwarts.
 */
class HogwartsNightTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID BEA = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final SoloRules SOLO = new SoloRules(0.5, false, 8, 6.0, 3.0);

    // ------------------------------------------------------------------ cómo se llama hoy a cada cosa

    private static NightPlan plan() {
        return new NightPlan(NightSettings.defaults(), NightStory.HOGWARTS);
    }

    private static String section(int phase) {
        return NightStory.HOGWARTS.sectionOf(phase);
    }

    private static NightState night(Random r) {
        return NightState.create(NightStory.HOGWARTS, ANA, "Ana", r);
    }

    private static MissionModel mission(MissionType t, Random r) {
        return MissionModel.create(NightStory.HOGWARTS, t, r);
    }

    private static MissionModel mission(MissionType t, List<Integer> phases, Set<Integer> found) {
        return MissionModel.restore(NightStory.HOGWARTS, t, phases, found, false);
    }

    private static double sky(int phase, double done) {
        return Dusk.night(phase, 7, done);
    }

    // ------------------------------------------------------------------

    private static String n(double d) {
        return String.format(Locale.ROOT, "%.3f", d).replaceAll("\\.?0+$", "");
    }

    @Test
    void phases() {
        List<String> out = new ArrayList<>();
        NightPlan plan = plan();
        for (int t = 1; t <= 7; t++) {
            StringBuilder b = new StringBuilder(t + " " + section(t) + ":");
            for (int players : new int[]{1, 2, 4, 6}) {
                int pages = plan.pages(t, players, 14);
                b.append(' ').append(pages).append("p/").append(plan.timeSeconds(t, pages)).append('s');
            }
            b.append(" | ").append(n(plan.aggression(t, 0, 4, 0, false))).append(' ').append(n(plan.aggression(t, 1, 4, 100, false)))
                    .append(' ').append(n(plan.aggression(t, 3, 4, 600, false))).append(' ').append(n(plan.aggression(t, 4, 4, 0, true)))
                    .append(" solo ").append(n(plan.aggression(t, 1, 4, 100, false, SOLO))).append(' ')
                    .append(n(plan.aggression(t, 4, 4, 0, true, SOLO)));
            b.append(" | x").append(n(plan.staticFactor(t))).append(plan.dormantAllowed(t) ? " dormido" : "");
            for (Ability a : Ability.values()) {
                if (plan.abilities(t).contains(a)) {
                    b.append(' ').append(a).append('=').append(n(plan.frequency(a, t)));
                }
            }
            b.append(" | oye ").append(n(plan.sprintThreshold(t))).append(" | cielo ").append(n(sky(t, 0))).append('-').append(n(sky(t, 1)));
            out.add(b.toString());
        }
        assertEquals(PHASES.strip(), String.join("\n", out));
    }

    /** Qué misión sale, en qué fases está lo que hay que buscar y cuándo vuela la Snitch. */
    @Test
    void draws() {
        List<String> out = new ArrayList<>();
        for (int seed = 0; seed < 40; seed++) {
            NightState s = night(new Random(seed));
            out.add(seed + " " + s.id + " " + s.mission.type() + " " + s.mission.phases() + " de " + s.mission.goal() + " snitch " + s.snitchPhase
                    + " f" + s.phase + " v" + s.candles);
        }
        assertEquals(DRAWS.strip(), String.join("\n", out));
    }

    /** Fase a fase sin encontrar nada, y encontrándolo todo: cuándo se pierde y cuándo se cumple cada misión. */
    @Test
    void missions() {
        List<String> out = new ArrayList<>();
        for (MissionType t : MissionType.values()) {
            for (boolean finds : new boolean[]{false, true}) {
                MissionModel m = mission(t, new Random(7));
                StringBuilder b = new StringBuilder(t + (finds ? " buscando:" : " sin buscar:"));
                for (int phase = 1; phase <= 7; phase++) {
                    b.append(m.appearsIn(phase) ? " hay" : " -");
                    if (finds) {
                        m.found(phase);
                    }
                    m.phaseEnded(phase);
                    b.append(m.done() ? "/hecha" : m.failed() ? "/perdida" : "");
                }
                out.add(b.toString());
            }
        }
        assertEquals(MISSIONS.strip(), String.join("\n", out));
    }

    @Test
    void sevenPhasesToWin() {
        NightState s = night(new Random(3));
        PhaseOutcome won = new PhaseOutcome(false, true, Set.of(), Set.of());
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            out.add(s.phase + " " + NightRules.afterPhase(s, won, 4));
        }
        assertEquals("1 NEXT_PHASE, 2 NEXT_PHASE, 3 NEXT_PHASE, 4 NEXT_PHASE, 5 NEXT_PHASE, 6 NEXT_PHASE, 7 NIGHT_WON", String.join(", ", out));
    }

    /** Lo que queda escrito en disco. */
    @Test
    void savedFile() {
        NightState s = night(new Random(5));
        s.members.put(BEA, "Bea");
        s.phase = 4;
        s.mission = mission(MissionType.CROMOS, List.of(1, 2, 3, 4, 5, 6, 7), Set.of(1, 3));
        s.lost.put(BEA, 3);
        s.created = 1;
        s.updated = 2;
        Map<String, Object> m = NightCodec.toMap(s);
        assertEquals("hogwarts", m.remove("historia"), "lo único nuevo desde la 1.22.0");
        List<String> out = new ArrayList<>();
        m.forEach((k, v) -> out.add((k + ": " + v).strip()));
        assertEquals(SAVED.strip(), String.join("\n", out));
    }

    private static final String PHASES = """
            1 hw_terrenos: 2p/420s 3p/510s 4p/600s 5p/690s | 0 2 8 10 solo 1 6 | x1 dormido | oye 7 | cielo 0-0.143
            2 hw_comedor: 3p/510s 4p/600s 5p/690s 6p/780s | 0.5 2.5 8.5 10.3 solo 1.5 6.3 | x1.08 LIGHTS=1 | oye 6.5 | cielo 0.143-0.286
            3 hw_mazmorras: 4p/600s 5p/690s 6p/780s 8p/960s | 1 3 9 10.6 solo 2 6.6 | x1.16 LIGHTS=1.25 SPRINT=1 | oye 6 | cielo 0.286-0.429
            4 hw_ala_este: 4p/600s 5p/690s 6p/780s 8p/960s | 1.5 3.5 9.5 10.9 solo 2.5 6.9 | x1.24 LIGHTS=1.5 SPRINT=1.25 HEADS=1 | oye 5.5 | cielo 0.429-0.571
            5 hw_patio: 5p/690s 6p/780s 8p/960s 9p/1050s | 2 4 10 11.2 solo 3 7.2 | x1.32 LIGHTS=1.75 SPRINT=1.5 HEADS=1.25 FLASH=1 | oye 5 | cielo 0.571-0.714
            6 hw_aulas: 5p/690s 7p/870s 9p/1050s 11p/1230s | 2.5 4.5 10.5 11.5 solo 3.5 7.5 | x1.4 LIGHTS=2 SPRINT=1.75 HEADS=1.5 FLASH=1.25 MIMIC=1 | oye 4.5 | cielo 0.714-0.857
            7 hw_torres: 6p/834s 8p/1032s 10p/1230s 12p/1428s | 3 5 11 11.8 solo 4 7.8 | x1.48 LIGHTS=2.25 SPRINT=2 HEADS=1.75 FLASH=1.5 MIMIC=1.25 CHASE=1 | oye 4 | cielo 0.857-1
            """;

    private static final String DRAWS = """
            0 bb20b45f BRASEROS [2, 4, 5, 6] de 4 snitch 5 f1 v2
            1 bb1ad573 BRASEROS [2, 3, 4, 5] de 4 snitch 7 f1 v2
            2 bb2c7239 NORRIS [2] de 1 snitch 4 f1 v2
            3 bb26934b NORRIS [4] de 1 snitch 7 f1 v2
            4 bb0938ab NORRIS [2] de 1 snitch 4 f1 v2
            5 bb0359bf NORRIS [2] de 1 snitch 7 f1 v2
            6 bb14f686 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 6 f1 v2
            7 bb0f1798 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 7 f1 v2
            8 baf1bcf7 NORRIS [5] de 1 snitch 4 f1 v2
            9 baebde0b BRASEROS [2, 3, 4, 6] de 4 snitch 4 f1 v2
            10 bafd7ad2 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 4 f1 v2
            11 baf79be4 NORRIS [4] de 1 snitch 3 f1 v2
            12 bada4145 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 4 f1 v2
            13 bad46258 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 3 f1 v2
            14 bae5ff1e BRASEROS [2, 5, 6, 7] de 4 snitch 5 f1 v2
            15 bae02031 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 3 f1 v2
            16 bb7ea32d CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 5 f1 v2
            17 bb78c440 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 6 f1 v2
            18 bb8a6107 BRASEROS [2, 3, 4, 7] de 4 snitch 3 f1 v2
            19 bb84821b CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 4 f1 v2
            20 bb672779 BRASEROS [2, 3, 4, 6] de 4 snitch 4 f1 v2
            21 bb61488c BRASEROS [2, 3, 5, 7] de 4 snitch 3 f1 v2
            22 bb72e554 NORRIS [6] de 1 snitch 5 f1 v2
            23 bb6d0667 NORRIS [5] de 1 snitch 3 f1 v2
            24 bb4fabc6 BRASEROS [2, 5, 6, 7] de 4 snitch 6 f1 v2
            25 bb49ccd9 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 6 f1 v2
            26 bb5b69a1 BRASEROS [2, 5, 6, 7] de 4 snitch 5 f1 v2
            27 bb558ab4 BRASEROS [3, 5, 6, 7] de 4 snitch 7 f1 v2
            28 bb383012 NORRIS [2] de 1 snitch 5 f1 v2
            29 bb325126 BRASEROS [3, 4, 5, 6] de 4 snitch 7 f1 v2
            30 bb43eded CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 6 f1 v2
            31 bb3e0f00 NORRIS [6] de 1 snitch 7 f1 v2
            32 ba64d6c3 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 5 f1 v2
            33 ba5ef7d5 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 6 f1 v2
            34 ba70949c BRASEROS [2, 5, 6, 7] de 4 snitch 3 f1 v2
            35 ba6ab5b0 BRASEROS [2, 3, 6, 7] de 4 snitch 5 f1 v2
            36 ba4d5b0e NORRIS [2] de 1 snitch 7 f1 v2
            37 ba477c21 BRASEROS [3, 5, 6, 7] de 4 snitch 6 f1 v2
            38 ba5918e8 CROMOS [1, 2, 3, 4, 5, 6, 7] de 5 snitch 3 f1 v2
            39 ba5339fc NORRIS [6] de 1 snitch 4 f1 v2
            """;

    private static final String MISSIONS = """
            NORRIS sin buscar: - - hay/perdida -/perdida -/perdida -/perdida -/perdida
            NORRIS buscando: - - hay/hecha -/hecha -/hecha -/hecha -/hecha
            CROMOS sin buscar: hay hay hay/perdida -/perdida -/perdida -/perdida -/perdida
            CROMOS buscando: hay hay hay hay hay/hecha -/hecha -/hecha
            BRASEROS sin buscar: - hay/perdida -/perdida -/perdida -/perdida -/perdida -/perdida
            BRASEROS buscando: - hay hay hay hay/hecha -/hecha -/hecha
            """;

    private static final String SAVED = """
            id: bb0359bf
            miembros: [00000000-0000-0000-0000-00000000000a;Ana, 00000000-0000-0000-0000-00000000000b;Bea]
            fase: 4
            velas: 2
            mision-tipo: CROMOS
            mision-fases: [1, 2, 3, 4, 5, 6, 7]
            mision-encontradas: [1, 3]
            mision-fallida: false
            mision-premiada: false
            snitch-fase: 7
            snitch-atrapada: false
            perdidos: [00000000-0000-0000-0000-00000000000b;3]
            creada: 1
            actualizada: 2
            casas: []
            niveles: []
            encontrados: []
            cartas: []
            voto-opciones: []
            voto-ganador: 
            """;
}
