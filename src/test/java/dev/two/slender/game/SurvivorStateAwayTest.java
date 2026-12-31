package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.config.SlenderConfig;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** 1.21: quien está viendo su muerte, pero va a volver. */
class SurvivorStateAwayTest {
    private final SurvivorState st = new SurvivorState(UUID.randomUUID(), new SlenderConfig(new YamlConfiguration()));

    @Test
    void awayIsNotActiveButTheMatchWaitsForHim() {
        assertTrue(this.st.active() && this.st.in());
        this.st.away = true;
        assertFalse(this.st.active(), "ni lo buscan, ni le sube la estática, ni lo pueden volver a matar");
        assertTrue(this.st.in(), "pero la partida no se acaba");
        this.st.away = false;
        assertTrue(this.st.active());
    }

    @Test
    void theDeadAndTheEscapedAreOut() {
        this.st.alive = false;
        assertFalse(this.st.active() || this.st.in());
        this.st.alive = true;
        this.st.escaped = true;
        assertFalse(this.st.active() || this.st.in());
    }
}
