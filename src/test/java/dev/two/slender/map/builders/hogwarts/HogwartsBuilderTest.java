package dev.two.slender.map.builders.hogwarts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapValidator;
import dev.two.slender.map.PageSpot;
import java.util.List;
import org.junit.jupiter.api.Test;

class HogwartsBuilderTest {
    private static ArenaMap arena(HogwartsSections.Section s) {
        HogwartsBuilder b = new HogwartsBuilder(s);
        BlockPos o = b.origin(0);
        return b.arena("slender", 1L, o, o.x() + HogwartsBuilder.DX, o.y() + HogwartsBuilder.DY, o.z() + HogwartsBuilder.DZ);
    }

    /** Game solo pone la verja al acabar una partida: si no se pone al construir, la primera partida sale abierta. */
    @Test
    void gateClosedAtBuild() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            List<HogwartsBuilder.Placement> ps = new HogwartsBuilder(s).placements();
            for (BlockPos g : s.gate()) {
                boolean closed = ps.contains(new HogwartsBuilder.Placement(g, s.gateBlock()))
                        || ps.contains(new HogwartsBuilder.Placement(g, HogwartsBuilder.waterlogged(s.gateBlock())));
                assertTrue(closed, s.id() + " verja abierta en " + g);
            }
            // la verja va después de los derrumbes y las velas: nada la pisa
            int lastGate = -1;
            for (int i = 0; i < ps.size(); i++) {
                if (s.gate().contains(ps.get(i).pos())) {
                    lastGate = i;
                }
            }
            assertEquals(ps.size() - 1, lastGate, s.id());
        }
    }

    /** 1.15: luz ambiental tenue (bloques de luz, invisibles) en las salas; con 0 no se pone. */
    @Test
    void ambientGlow() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            List<HogwartsBuilder.Placement> on = new HogwartsBuilder(s).placements();
            assertTrue(s.glow().size() > 10, s.id() + " " + s.glow().size());
            assertEquals(s.glow().size(), on.size() - new HogwartsBuilder(s, 0).placements().size(), s.id());
            for (BlockPos p : s.glow()) {
                assertTrue(on.contains(new HogwartsBuilder.Placement(p, "minecraft:light[level=8]")), s.id() + " " + p);
                assertTrue(!s.gate().contains(p) && !s.batteries().contains(p), s.id() + " pisa " + p);
            }
        }
    }

    /** fallY de la sección, no el 52 de siempre: quien cae desde un piso alto vuelve a un spawn. */
    @Test
    void fallYIsTheSectionFloor() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            ArenaMap m = arena(s);
            int oy = new HogwartsBuilder(s).origin(0).y() + HogwartsBuilder.DY;
            assertEquals(oy + s.fallY(), m.fallY(), s.id());
            assertTrue(MapValidator.playable(m, 8), s.id() + " " + MapValidator.problems(m, 8));
        }
    }

    /** Lo que devuelve arena() coincide con lo que pone build(): páginas en la celda de delante de la pared. */
    @Test
    void pagesInFrontOfTheirWall() {
        HogwartsSections.Section s = HogwartsSections.resource().get(0);
        ArenaMap m = arena(s);
        BlockPos o = new HogwartsBuilder(s).origin(0);
        int ox = o.x() + HogwartsBuilder.DX;
        int oy = o.y() + HogwartsBuilder.DY;
        int oz = o.z() + HogwartsBuilder.DZ;
        for (int i = 0; i < s.pages().size(); i++) {
            PageSpot wall = s.pages().get(i);
            PageSpot p = m.pageSpots().get(i);
            int dx = p.pos().x() - (ox + wall.pos().x());
            int dz = p.pos().z() - (oz + wall.pos().z());
            assertEquals(1, Math.abs(dx) + Math.abs(dz), wall.toString());
            assertEquals(oy + wall.pos().y(), p.pos().y());
            assertEquals(wall.facing(), p.facing());
        }
        Loc sp = m.spawns().get(0);
        assertEquals(ox + s.spawns().get(0).x(), sp.x(), 1e-9);
    }

    /** Las rejas en agua (Mazmorras, Terrenos) van anegadas: si no, secan el túnel y al abrir queda una bolsa de aire. */
    @Test
    void wetGateCellsAreWaterlogged() {
        int wet = 0;
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            List<HogwartsBuilder.Placement> ps = new HogwartsBuilder(s).placements();
            for (int i = 0; i < s.gate().size(); i++) {
                String want = s.gateWet().contains(i) ? HogwartsBuilder.waterlogged(s.gateBlock()) : s.gateBlock();
                assertTrue(ps.contains(new HogwartsBuilder.Placement(s.gate().get(i), want)), s.id() + " " + i);
            }
            wet += s.gateWet().size();
        }
        assertEquals(6, wet);   // todas en el canal de las mazmorras; la reja de Terrenos está en seco desde 1.14
    }

    /** Barrotes unidos y bajo el agua: las dos cosas en el mismo bloque. */
    @Test
    void wetBarsKeepTheirJoins() {
        assertEquals("minecraft:iron_bars[waterlogged=true]", HogwartsBuilder.waterlogged("minecraft:iron_bars"));
        assertEquals("minecraft:iron_bars[north=true,south=true,waterlogged=true]",
                HogwartsBuilder.waterlogged("minecraft:iron_bars[north=true,south=true]"));
    }

    /** La arcada del reloj son barrotes unidos: sueltos serían postes a un bloque y se pasaría entre ellos. */
    @Test
    void terrenosGateBarsAreJoined() {
        HogwartsSections.Section s = HogwartsSections.resource().stream()
                .filter(x -> x.id().equals("hw_terrenos")).findFirst().orElseThrow();
        for (String face : new String[]{"east", "north", "south", "west"}) {
            assertTrue(s.gateBlock().contains(face + "=true"), s.gateBlock());
        }
    }

    /** Un secciones.json roto no tumba el plugin entero: se avisa y se sigue sin Hogwarts. */
    @Test
    void brokenResourceOnlyDropsHogwarts() {
        java.util.List<String> logged = new java.util.ArrayList<>();
        java.util.logging.Logger log = java.util.logging.Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { logged.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        List<dev.two.slender.map.MapBuilder> out = HogwartsMaps.safely(() -> {
            throw new IllegalStateException("json roto");
        }, log);
        assertTrue(out.isEmpty());
        assertTrue(logged.stream().anyMatch(m -> m.contains("json roto")), logged.toString());
        assertEquals(7, HogwartsMaps.safely(HogwartsMaps::all, log).size());
    }

    /** LA NOCHE ENTERA: caldero de cada sección y celdas de suelo alcanzable en coordenadas del mundo. */
    @Test
    void altarAndFloorCells() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            HogwartsBuilder b = new HogwartsBuilder(s);
            assertTrue(b.altarWorld() != null, s.id());
            BlockPos a = b.altarWorld();
            assertTrue(b.floorCount() > 1000, s.id());
            BlockPos f = b.floorWorld(0);
            HogwartsMaps.all();
            assertTrue(dev.two.slender.map.SpotRules.allows(s.id(), f.x(), f.y(), f.z()), s.id() + " " + f);
            assertTrue(dev.two.slender.map.SpotRules.allows(s.id(), a.x(), a.y(), a.z()), s.id() + " caldero " + a);
            assertEquals(s.spawns().size(), b.spawnCellsWorld().size());
        }
    }

    /** 1.10.1: solo Terrenos tiene zona del lago; spawns y páginas dentro, los bordes del lago fuera. */
    @Test
    void lakeZoneOnlyInTerrenos() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            HogwartsBuilder b = new HogwartsBuilder(s);
            if (!s.id().equals("hw_terrenos")) {
                assertTrue(b.lake().isEmpty(), s.id());
                continue;
            }
            dev.two.slender.map.LakeBounds lake = b.lake().orElseThrow();
            for (BlockPos sp : b.spawnCellsWorld()) {
                assertTrue(lake.zone().contains(sp.x() + 0.5, sp.z() + 0.5), "spawn " + sp);
            }
            BlockPos o = b.toWorldPublic(0, 0, 0);
            assertTrue(!lake.zone().contains(o.x() + 0.5, o.z() + 0.5), "esquina del schem");
            BlockPos shore = lake.shore(o.x() + 0.5, o.z() + 0.5).orElseThrow();
            assertTrue(lake.zone().contains(shore.x() + 0.5, shore.z() + 0.5), "orilla dentro: " + shore);
        }
    }

    /** Los farolillos de alma de los caminos de Terrenos (1.11) se ponen al construir; en las demás secciones no hay. */
    @Test
    void lanternsOnlyInTerrenos() {
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            List<HogwartsBuilder.Placement> ps = new HogwartsBuilder(s).placements();
            long n = ps.stream().filter(p -> p.state().startsWith("minecraft:soul_lantern[hanging=false")).count();
            if (!s.id().equals("hw_terrenos")) {
                assertTrue(s.lanterns().isEmpty(), s.id());
                assertEquals(0, n, s.id());
                continue;
            }
            assertTrue(s.lanterns().size() >= 6, "farolillos: " + s.lanterns().size());   // un camino: el de la salida
            assertEquals(s.lanterns().size(), n);
            for (HogwartsSections.LightBlock l : s.lanterns()) {
                assertTrue(ps.contains(new HogwartsBuilder.Placement(l.pos(), l.state())), "falta " + l);
                assertTrue(!s.gate().contains(l.pos()) && s.lightBlocks().stream().noneMatch(b -> b.pos().equals(l.pos())),
                        "pisa " + l);
            }
        }
    }
}
