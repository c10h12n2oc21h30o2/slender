package dev.two.slender.player;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Lo que se guarda de quien entra no se borra hasta habérselo devuelto. */
class SnapshotStoreTest {
    private static final UUID ID = UUID.fromString("9f78e22a-aa0d-3d32-8186-251f5ab2148d");

    @TempDir
    File dir;

    private static PlayerSnapshot snapshot() {
        return new PlayerSnapshot("bm8gc29uIG9iamV0b3M=", 7, 0.5F, 20, 20, 5, "SURVIVAL", 0.2F, 0.1F, false, List.of(),
                "world,1.0,64.0,2.0,0.0,0.0", 10, 10);
    }

    /** 1.22: si el inventario no se puede leer, se aparta entero: antes se borraba y no había vuelta atrás. */
    @Test
    void anUnreadableInventoryIsPutAsideNotDeleted() throws Exception {
        SnapshotStore store = new SnapshotStore(this.dir, Logger.getLogger("prueba"));
        store.save(ID, snapshot());
        byte[] saved = Files.readAllBytes(new File(this.dir, ID + ".yml").toPath());
        File kept = store.putAside(ID).orElseThrow();
        assertFalse(store.has(ID), "no se le intenta devolver otra vez cada vez que entra");
        assertArrayEquals(saved, Files.readAllBytes(kept.toPath()));
        assertTrue(kept.getName().startsWith(ID.toString()) && kept.getName().contains("ilegible"), kept.getName());
    }

    @Test
    void puttingAsideTwiceKeepsBoth() {
        SnapshotStore store = new SnapshotStore(this.dir, Logger.getLogger("prueba"));
        store.save(ID, snapshot());
        File one = store.putAside(ID).orElseThrow();
        store.save(ID, snapshot());
        File two = store.putAside(ID).orElseThrow();
        assertTrue(one.exists() && two.exists() && !one.equals(two));
        assertEquals(2, this.dir.listFiles().length);
        assertTrue(store.putAside(ID).isEmpty(), "ya no queda nada que apartar");
    }

    /** Con datos que no son objetos, lo dice en vez de devolver un inventario vacío. */
    @Test
    void itemsThatCannotBeReadAreNotAnEmptyInventory() {
        SnapshotStore store = new SnapshotStore(this.dir, Logger.getLogger("prueba"));
        assertTrue(store.items(snapshot(), "alguien").isEmpty());
    }
}
