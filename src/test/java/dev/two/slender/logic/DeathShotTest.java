package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** 1.17: la muerte te gira hacia su cara, se te echa encima y todo se va a negro. */
class DeathShotTest {
    @Test
    void yourHeadIsTurnedInAFifthOfASecond() {
        assertTrue(DeathShot.turn(0) > 0.2, "empieza ya");
        for (int t = 1; t < 10; t++) {
            assertTrue(DeathShot.turn(t) >= DeathShot.turn(t - 1), "no vuelve atrás");
        }
        assertTrue(DeathShot.turn(1) < 1, "de golpe no: es un tirón");
        assertEquals(1, DeathShot.turn(4));
    }

    /** Un maniquí recién creado sale con la piel de Alex hasta que el cliente carga la suya (visto en el ensayo). */
    @Test
    void heIsNotSeenUntilHisFaceIsLoaded() {
        assertTrue(DeathShot.SEEN >= 5, "un cuarto de segundo de margen");
        assertEquals(1, DeathShot.turn(DeathShot.SEEN), "ya se ha acabado el giro");
        assertTrue(DeathShot.LUNGE - DeathShot.SEEN >= 6, "se le ve plantado antes de que salte");
    }

    @Test
    void heStandsThereAndThenLunges() {
        assertEquals(2.3, DeathShot.distance(0, 2.3));
        assertEquals(2.3, DeathShot.distance(DeathShot.LUNGE, 2.3));
        assertEquals(DeathShot.NEAR, DeathShot.distance(DeathShot.HIT, 2.3), 1e-9);
        for (int t = 1; t < DeathShot.BLACK; t++) {
            assertTrue(DeathShot.distance(t, 2.3) <= DeathShot.distance(t - 1, 2.3), "solo se acerca");
        }
        assertEquals(DeathShot.CLOSEST, DeathShot.distance(DeathShot.BLACK, 2.3), 1e-9);
        assertTrue(DeathShot.HIT - DeathShot.LUNGE <= 5, "el salto dura un cuarto de segundo como mucho");
    }

    @Test
    void withNoRoomHeIsAlreadyClose() {
        for (int t = 0; t < DeathShot.END; t++) {
            assertTrue(DeathShot.distance(t, 1.0) <= 1.0);
            assertEquals(0.7, DeathShot.distance(t, 0.7), 1e-9, "más cerca no cabe: se queda");
        }
    }

    @Test
    void theLightIsOnHisFaceAndThenNothing() {
        assertTrue(DeathShot.light(0) >= 5 && DeathShot.light(0) <= 8, "se adivina");
        assertEquals(15, DeathShot.light(DeathShot.HIT));
        assertEquals(0, DeathShot.light(DeathShot.BLACK));
        long lit = java.util.stream.IntStream.range(DeathShot.HIT, DeathShot.BLACK).filter(t -> DeathShot.light(t) == 15).count();
        assertTrue(lit >= 24, "se le ve la cara más de un segundo: " + lit);
    }

    /** Epilepsia fotosensible: como mucho tres destellos en cualquier segundo (WCAG 2.3.1). */
    @Test
    void neverMoreThanThreeFlashesInASecond() {
        for (int from = 0; from < DeathShot.END; from++) {
            int ups = 0;
            for (int t = from + 1; t <= from + 20; t++) {
                ups += DeathShot.light(t) > DeathShot.light(t - 1) ? 1 : 0;
            }
            assertTrue(ups <= 3, "desde " + from + ": " + ups);
        }
    }

    /** 1.18: sale recogido, abre los tentáculos, se lanza con las manos por delante y no te suelta. */
    @Test
    void theFigureOpensAndGrabs() {
        for (int t = 0; t <= DeathShot.SEEN; t++) {
            assertTrue(DeathShot.pose(t).isEmpty(), "antes de verlo, quieto: " + t);
        }
        int busy = 0;
        double open = 0;
        double reach = 0;
        int spasms = 0;
        double tilt = 0;
        for (int t = 0; t < DeathShot.BLACK; t++) {
            java.util.Optional<FigureMotion.Step> s = DeathShot.pose(t);
            if (s.isPresent()) {
                assertTrue(t >= busy, "se pisan dos posturas en " + t);
                busy = t + s.get().ticks();
                open = s.get().pose().open();
                reach = s.get().pose().reach();
                spasms += t > DeathShot.HIT && Math.abs(s.get().pose().tilt() - tilt) > 20 ? 1 : 0;
                tilt = s.get().pose().tilt();
            }
            if (t == DeathShot.LUNGE - 1) {
                assertTrue(open > 0.8 && busy <= DeathShot.LUNGE, "abierto antes de lanzarse");
                assertEquals(0, reach, 1e-9);
            } else if (t >= DeathShot.LUNGE) {
                assertEquals(1, reach, 1e-9, "no te suelta: " + t);
            }
            if (t == DeathShot.LUNGE) {
                assertTrue(busy <= DeathShot.HIT, "te tiene cuando te alcanza");
            }
        }
        assertTrue(spasms >= 3, "la cabeza da espasmos: " + spasms);
        assertTrue(DeathShot.pose(DeathShot.BLACK).isEmpty(), "en negro ya no está");
    }

    @Test
    void hePrefersWhereYouAreLookingIfHeFits() {
        double[] room = new double[24];
        Arrays.fill(room, 5);
        assertEquals(new DeathShot.Side(90, DeathShot.FAR), DeathShot.side(room, 92));
        assertEquals(new DeathShot.Side(0, DeathShot.FAR), DeathShot.side(room, 358));
        assertEquals(new DeathShot.Side(270, DeathShot.FAR), DeathShot.side(room, -90));
    }

    @Test
    void againstAWallHeGoesToTheNearestGap() {
        double[] room = new double[24];
        Arrays.fill(room, 0.6);
        room[4] = 3;   // 60°
        room[12] = 9;  // 180°
        assertEquals(new DeathShot.Side(60, DeathShot.FAR), DeathShot.side(room, 0));
        assertEquals(new DeathShot.Side(180, DeathShot.FAR), DeathShot.side(room, 200));
    }

    @Test
    void inAHoleHeGoesWhereItIsWidest() {
        double[] room = new double[24];
        Arrays.fill(room, 1.1);
        room[7] = 1.9;
        DeathShot.Side s = DeathShot.side(room, 0);
        assertEquals(105, s.yaw());
        assertEquals(1.9 - DeathShot.HEAD, s.start(), 1e-9);
        Arrays.fill(room, 0.4);
        assertTrue(DeathShot.side(room, 0).start() >= DeathShot.CLOSEST, "ni en un armario se mete dentro del ojo");
    }
}
