package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** El pueblo hundido de la última fase, mirado sobre la obra de verdad. */
class SunkenVillageTest {
    private static final Works.Work LAST = Works.of(InstitutoSections.DATA.get(4));
    /** Lo más alto que moja el agua: cuatro bloques sobre el suelo de la calle. */
    private static final int SURFACE = InstitutoLayout.GROUND + 4;

    /** Una casa por página en la partida más larga (doce), sin pisarse y dentro de la pista. */
    @Test
    void thereIsAHouseForEveryPage() {
        assertEquals(12, SunkenVillage.HOUSES.size());
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int[] a = SunkenVillage.HOUSES.get(i);
            if (a[0] < 130 || a[0] > 153 || a[1] < 202 || a[1] > 254) {
                bad.add("fuera de la pista: " + i);
            }
            for (int j = 0; j < i; j++) {
                int[] b = SunkenVillage.HOUSES.get(j);
                if (Math.abs(a[0] - b[0]) < 6 && Math.abs(a[1] - b[1]) < 6) {
                    bad.add("pegadas: " + j + " y " + i);
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Las ventanas esperan apagadas, con el agua por delante: las enciende cada página. */
    @Test
    void everyWindowIsDarkAndUnderWater() {
        List<String> bad = new ArrayList<>();
        Set<BlockPos> all = new HashSet<>();
        for (int i = 0; i < SunkenVillage.HOUSES.size(); i++) {
            List<BlockPos> lamps = SunkenVillage.lamps(i);
            assertTrue(lamps.size() >= 4, "ventanas de la casa " + i);
            for (BlockPos p : lamps) {
                all.add(p);
                if (!LAST.world.state(p.x(), p.y(), p.z()).equals("minecraft:redstone_lamp[lit=false]")) {
                    bad.add(i + ": " + p + " es " + LAST.world.state(p.x(), p.y(), p.z()));
                }
                boolean wet = false;
                for (Interior.Side s : Interior.Side.values()) {
                    wet |= LAST.wet(p.x() + s.dx, p.y(), p.z() + s.dz);
                }
                if (!wet || p.y() > SURFACE) {
                    bad.add(i + ": ventana en seco " + p);
                }
            }
        }
        assertEquals(List.of(), bad);
        assertEquals(all.size(), SunkenVillage.HOUSES.size() * SunkenVillage.lamps(0).size(), "ninguna lámpara es de dos casas");
    }

    /** Bajo el agua no queda ni un hueco de aire por el que se vea que está seco. */
    @Test
    void nothingIsDryUnderTheSurface() {
        List<String> bad = new ArrayList<>();
        for (int x = 127; x <= 156; x++) {
            for (int z = 199; z <= 257; z++) {
                for (int y = 2; y <= SURFACE; y++) {
                    int s = LAST.shape(x, y, z);
                    boolean full = BlockShape.blocks(s) && BlockShape.lo(s) == 0 && BlockShape.hi(s) == 16;
                    if (!full && !LAST.wet(x, y, z)) {
                        bad.add(x + "," + y + "," + z + " " + LAST.world.state(x, y, z));
                    }
                }
            }
        }
        assertEquals(List.of(), bad.stream().limit(10).toList());
    }

    /** La campana de la iglesia queda fuera del agua, a la altura de las ventanas del A. */
    @Test
    void theBellIsAboveTheWater() {
        BlockPos p = SunkenVillage.BELL;
        assertTrue(LAST.world.state(p.x(), p.y(), p.z()).startsWith("minecraft:bell"));
        assertTrue(p.y() > SURFACE + 3 && p.y() < 20, "altura " + p.y());
        assertTrue(seen(new BlockPos(p.x() - 1, p.y(), p.z())), "se ve la campana");
    }

    /** Que esté hecho no basta: desde alguna ventana de arriba se ve cada casa. */
    @Test
    void everyHouseIsSeenFromTheWindows() {
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < SunkenVillage.HOUSES.size(); i++) {
            int[] h = SunkenVillage.HOUSES.get(i);
            long seen = SunkenVillage.lamps(i).stream().filter(p -> p.x() < h[0]).filter(p -> seen(p.offset(-1, 0, 0))).count();
            if (seen == 0) {
                bad.add("la casa " + i + " en " + h[0] + "," + h[1]);
            }
        }
        assertEquals(List.of(), bad);
    }

    /**
     * Encendida, se ha de notar desde arriba sin buscarlo: las ventanas miran a los lados, bajo el agua, y en el ensayo no se distinguía ninguna.
     * Las claraboyas dan al cielo, a ras del agua, y la lumbre de la chimenea asoma de ella.
     */
    @Test
    void aLitHouseIsNoticedFromUpstairs() {
        List<double[]> by = LAST.floor().stream().filter(c -> c[0] > 109.5 && c[0] < 112 && c[1] >= 12 && c[1] < 21).toList();
        List<String> bad = new ArrayList<>();
        int some = 0;
        for (double[] c : by) {
            some += SunkenVillage.HOUSES.stream().anyMatch(h -> this.shines(SunkenVillage.HOUSES.indexOf(h), c)) ? 1 : 0;
        }
        for (int i = 0; i < SunkenVillage.HOUSES.size(); i++) {
            int house = i;
            long from = by.stream().filter(c -> this.shines(house, c)).count();
            if (from < by.size() / 10) {
                bad.add("la casa " + i + " solo desde " + from + " de " + by.size());
            }
            for (BlockPos p : SunkenVillage.skylights(i)) {
                assertEquals("minecraft:redstone_lamp[lit=false]", LAST.world.state(p.x(), p.y(), p.z()));
                assertEquals(SURFACE, p.y(), "a ras del agua");
                assertEquals("minecraft:air", LAST.world.state(p.x(), p.y() + 1, p.z()), "con el cielo encima");
            }
            BlockPos fire = SunkenVillage.chimney(i);
            assertTrue(fire.y() > SURFACE && LAST.world.state(fire.x(), fire.y(), fire.z()).contains("campfire") && LAST.world.state(fire.x(), fire.y(), fire.z()).contains("lit=false"),
                    LAST.world.state(fire.x(), fire.y(), fire.z()));
        }
        assertEquals(List.of(), bad);
        assertTrue(some > by.size() * 0.5, "se ve alguna desde " + some + " de " + by.size());
    }

    /** ¿Se ve desde ahí la cara de arriba de una claraboya o la lumbre? */
    private boolean shines(int house, double[] c) {
        return clear(c[0], c[1] + 1.62, c[2], SunkenVillage.chimney(house).offset(0, 1, 0))
                || SunkenVillage.skylights(house).stream().anyMatch(p -> clear(c[0], c[1] + 1.62, c[2], p.offset(0, 1, 0)));
    }

    /** ¿Se ve esa casilla desde algún sitio de las plantas altas al que se llega andando, junto a las ventanas del este? */
    private static boolean seen(BlockPos to) {
        for (double[] c : LAST.floor()) {
            if (c[0] > 109.5 && c[0] < 112 && c[1] >= 12 && c[1] < 21 && clear(c[0], c[1] + 1.62, c[2], to)) {
                return true;
            }
        }
        return false;
    }

    private static boolean clear(double x, double y, double z, BlockPos to) {
        double dx = to.x() + 0.5 - x;
        double dy = to.y() + 0.5 - y;
        double dz = to.z() + 0.5 - z;
        int steps = (int) (4 * Math.sqrt(dx * dx + dy * dy + dz * dz));
        for (int i = 1; i < steps; i++) {
            double k = (double) i / steps;
            int bx = (int) Math.floor(x + dx * k);
            int by = (int) Math.floor(y + dy * k);
            int bz = (int) Math.floor(z + dz * k);
            String s = LAST.world.state(bx, by, bz);
            if (s.contains("glass") || s.contains("barrier") || s.contains("_leaves")) {
                continue;
            }
            int shape = BlockShape.of(s);
            if (BlockShape.blocks(shape) && BlockShape.hi(shape) - BlockShape.lo(shape) > 8) {
                return false;
            }
        }
        return true;
    }
}
