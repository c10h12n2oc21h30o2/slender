package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pendiente 1: unirse a mitad de fase guarda al nuevo miembro, pero no lo que va pasando en la fase. */
class NightStoreTest {
    @Test
    void addMemberTouchesOnlyTheSavedMembers(@TempDir Path dir) {
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState s = NightState.create(NightStory.HOGWARTS, UUID.randomUUID(), "Ana", new Random(4));
        s.phase = 3;
        s.candles = 2;
        store.save(s);
        // durante la fase, en memoria: la Snitch da una vela y se cumple algo de la misión
        s.candles = 3;
        s.snitchCaught = true;
        UUID bea = UUID.randomUUID();
        assertTrue(store.addMember(s.id, bea, "Bea"));
        NightState saved = store.load(s.id).orElseThrow();
        assertEquals("Bea", saved.members.get(bea));
        assertEquals(2, saved.candles);
        assertFalse(saved.snitchCaught);
        assertEquals(3, saved.phase);
        assertFalse(store.addMember("no-existe", bea, "Bea"));
    }

    /** Pendiente 4: lo que ha puesto la fase en curso se apunta en disco hasta que se deshace. */
    @Test
    void worksJournalRoundTrip(@TempDir Path dir) {
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        assertTrue(store.loadWorks().isEmpty());
        store.saveWorks("slender", java.util.List.of("1 2 3|minecraft:air", "1 3 3|minecraft:ladder[facing=east]"));
        var w = store.loadWorks().orElseThrow();
        assertEquals("slender", w.getKey());
        assertEquals(java.util.List.of("1 2 3|minecraft:air", "1 3 3|minecraft:ladder[facing=east]"), w.getValue());
        assertTrue(store.latestFor(UUID.randomUUID(), NightStory.HOGWARTS).isEmpty(), "no es una noche");
        store.clearWorks();
        assertTrue(store.loadWorks().isEmpty());
    }

    /** Revisión final 5: dar un objeto a mitad de fase apunta solo ese objeto en disco. */
    @Test
    void addFoundTouchesOnlyThatMember(@TempDir Path dir) {
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        UUID ana = UUID.randomUUID();
        NightState s = NightState.create(NightStory.HOGWARTS, ana, "Ana", new Random(4));
        s.loadouts.put(ana, new dev.two.slender.night.items.Loadout(dev.two.slender.night.items.House.RAVENCLAW));
        s.candles = 2;
        store.save(s);
        s.candles = 4;
        var f = new dev.two.slender.night.items.FoundItem(dev.two.slender.night.items.ItemType.CAPA, 1);
        assertTrue(store.addFound(s.id, ana, f));
        NightState saved = store.load(s.id).orElseThrow();
        assertEquals(java.util.List.of(f), saved.loadouts.get(ana).found());
        assertEquals(2, saved.candles);
        assertFalse(store.addFound(s.id, UUID.randomUUID(), f));
    }
    private static NightState night(UUID owner, long updated) {
        NightState s = NightState.create(NightStory.HOGWARTS, owner, "Ana", new Random(updated));
        s.updated = updated;
        return s;
    }

    /** Abrir el menú no vuelve a leer todas las noches: solo carga la del jugador. */
    @Test
    void latestForReadsEachNightOnceAndThenOnlyTheChosenOne(@TempDir Path dir) {
        UUID ana = UUID.randomUUID();
        UUID bea = UUID.randomUUID();
        NightStore writer = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState old = night(ana, 1_000);
        NightState recent = night(ana, 5_000);
        NightState other = night(bea, 9_000);
        writer.save(old);
        writer.save(recent);
        writer.save(other);

        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger()); // como tras un reinicio
        assertEquals(recent.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        assertEquals(4, store.parsed(), "la primera vez: las tres, y la elegida");
        assertEquals(recent.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        assertEquals(other.id, store.latestFor(bea, NightStory.HOGWARTS).orElseThrow().id);
        assertEquals(6, store.parsed(), "después, solo la elegida cada vez");
        assertTrue(store.latestFor(UUID.randomUUID(), NightStory.HOGWARTS).isEmpty());
        assertEquals(6, store.parsed(), "quien no tiene noche no lee nada");
    }

    @Test
    void latestForFollowsSavesAndDeletes(@TempDir Path dir) {
        UUID ana = UUID.randomUUID();
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState first = night(ana, 1_000);
        NightState second = night(ana, 2_000);
        store.save(first);
        store.save(second);
        assertEquals(second.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        first.updated = 3_000;
        first.candles = 7;
        store.save(first);
        NightState got = store.latestFor(ana, NightStory.HOGWARTS).orElseThrow();
        assertEquals(first.id, got.id, "la que se acaba de guardar pasa a ser la más reciente");
        assertEquals(7, got.candles);
        store.delete(first.id);
        assertEquals(second.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        UUID bea = UUID.randomUUID();
        assertTrue(store.latestFor(bea, NightStory.HOGWARTS).isEmpty());
        assertTrue(store.addMember(second.id, bea, "Bea"));
        assertEquals(second.id, store.latestFor(bea, NightStory.HOGWARTS).orElseThrow().id, "unirse a mitad de fase también cuenta");
        store.delete(second.id);
        assertTrue(store.latestFor(ana, NightStory.HOGWARTS).isEmpty());
    }

    /** Cada puerta continúa la suya, aunque la otra sea más reciente. */
    @Test
    void eachStoryHasItsOwnNight(@TempDir Path dir) {
        UUID ana = UUID.randomUUID();
        NightStore writer = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState castle = night(ana, 1_000);
        NightState school = NightState.create(NightStory.INSTITUTO, ana, "Ana", new Random(2));
        school.updated = 5_000;
        writer.save(castle);
        writer.save(school);
        for (NightStore store : java.util.List.of(writer, new NightStore(dir.toFile(), Logger.getAnonymousLogger()))) {
            assertEquals(castle.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
            assertEquals(school.id, store.latestFor(ana, NightStory.INSTITUTO).orElseThrow().id);
        }
        writer.delete(school.id);
        assertTrue(writer.latestFor(ana, NightStory.INSTITUTO).isEmpty());
        assertEquals(castle.id, writer.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
    }

    /** Una noche de una historia que este jar no conoce no es de nadie, y no estorba a las demás. */
    @Test
    void unknownStoryIsIgnored(@TempDir Path dir) throws Exception {
        UUID ana = UUID.randomUUID();
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState good = night(ana, 1_000);
        NightState odd = night(ana, 2_000);
        store.save(good);
        store.save(odd);
        Path file = dir.resolve(odd.id + ".yml");
        java.nio.file.Files.writeString(file, java.nio.file.Files.readString(file).replace("historia: hogwarts", "historia: bosque-nuevo"));
        assertEquals(good.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        assertTrue(java.nio.file.Files.exists(file), "se ignora, no se borra");
    }

    /** Lo que se toca a mano en la carpeta (copiar, borrar o editar una noche) se ve sin reiniciar. */
    @Test
    void latestForNoticesFilesChangedByHand(@TempDir Path dir) throws Exception {
        UUID ana = UUID.randomUUID();
        NightStore store = new NightStore(dir.toFile(), Logger.getAnonymousLogger());
        NightState a = night(ana, 1_000);
        NightState b = night(ana, 2_000);
        store.save(a);
        store.save(b);
        assertEquals(b.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);

        java.nio.file.Files.delete(dir.resolve(b.id + ".yml")); // borrada por fuera
        assertEquals(a.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);

        NightStore elsewhere = new NightStore(dir.resolve("otra").toFile(), Logger.getAnonymousLogger());
        NightState c = night(ana, 9_000);
        elsewhere.save(c);
        java.nio.file.Files.copy(dir.resolve("otra").resolve(c.id + ".yml"), dir.resolve(c.id + ".yml")); // copiada por fuera
        assertEquals(c.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);

        java.nio.file.Path file = dir.resolve(c.id + ".yml"); // estropeada por fuera
        java.nio.file.Files.writeString(file, "esto: no es una noche\n");
        assertEquals(a.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        int before = store.parsed();
        assertEquals(a.id, store.latestFor(ana, NightStory.HOGWARTS).orElseThrow().id);
        assertEquals(before + 1, store.parsed(), "la rota no se reintenta mientras no cambie: solo se carga la elegida");
    }
}
