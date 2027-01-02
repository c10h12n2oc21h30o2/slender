package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.command.SlenderCommand;
import dev.two.slender.map.builders.instituto.InstitutoSections;
import dev.two.slender.night.NightStory;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** Qué mapas se ofrecen sueltos, y qué pasa si unos no se pueden cargar. */
class MapCatalogTest {
    private static final List<String> BUILDERS = List.of("bosque", "instituto", "hw_patio", "ins_patio", "ins_b");

    /** Las fases del instituto no son mapas sueltos: ni en la lista, ni en los menús, ni en lo que lee TwoEconomy. */
    @Test
    void thePhasesOfTheInstituteAreNotOffered() {
        assertEquals(List.of("bosque", "instituto", "hw_patio", "mio"),
                MapCatalog.offered(BUILDERS, List.of("ins_b", "mio", "bosque", "ins_arriba"), InstitutoSections.IDS));
        assertEquals(NightStory.INSTITUTO.sections(), InstitutoSections.IDS);
        assertTrue(InstitutoSections.playedAlone("instituto") && InstitutoSections.playedAlone("hw_patio") && !InstitutoSections.playedAlone("ins_c"));
    }

    /** Una orden hace la noche entera: las cinco fases y la garita. La estación, aparte. */
    @Test
    void oneOrderBuildsTheWholeNight() {
        assertEquals(List.of("ins_patio", "ins_b", "ins_a", "ins_c", "ins_arriba", "garita"), SlenderCommand.expandBuildTargets("noche-instituto", BUILDERS));
        assertEquals(List.of("garita"), SlenderCommand.expandBuildTargets("garita", BUILDERS));
        List<String> all = new ArrayList<>(BUILDERS);
        all.addAll(List.of("garita", "vestibulo"));
        assertEquals(all, SlenderCommand.expandBuildTargets("all", BUILDERS));
        assertEquals(List.of("ins_b"), SlenderCommand.expandBuildTargets("ins_b", BUILDERS));
    }

    /** Un fichero roto de unos mapas no deja el servidor sin los demás. */
    @Test
    void whatCannotBeLoadedIsToldAndLeftOut() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        List<String> said = new ArrayList<>();
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord r) {
                said.add(r.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        assertEquals(List.of(), MapCatalog.safely("La Noche del instituto", () -> {
            throw new IllegalStateException("No está en el jar: suelo.gz");
        }, log));
        assertEquals(List.of("La Noche del instituto no se carga (No está en el jar: suelo.gz); el resto de mapas sigue."), said);
        assertEquals(5, MapCatalog.safely("La Noche del instituto", InstitutoSections::all, log).size());
    }
}
