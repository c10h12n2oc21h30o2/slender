package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.StaminaModel;
import dev.two.slender.logic.StaticModel;
import java.util.UUID;

public final class SurvivorState {
    public final UUID id;
    public final StaticModel stat;
    public final StaminaModel stamina;
    public int pages;
    public boolean alive = true;
    public boolean escaped;
    public long nextHeartbeatTick;
    /** Hasta este tick se le ve un chispazo de estática: acaba de ver a uno (1.17). */
    public long glitchUntil;
    /** Hasta cuándo se corta la señal: el falso acaba de desaparecer. */
    public long cutUntil;
    /** Hasta cuándo dura el sonido de la mirada, que se pone una sola vez (1.17). */
    public long stareUntil;

    public SurvivorState(UUID var1, SlenderConfig var2) {
        this(var1, var2, 1.0);
    }

    /** staticFactor multiplica lo rápido que sube la estática (LA NOCHE ENTERA la sube por fase). */
    public SurvivorState(UUID var1, SlenderConfig var2, double staticFactor) {
        this.id = var1;
        this.stat = new StaticModel(var2.staticLookRate * staticFactor, var2.staticProximityRate * staticFactor, var2.staticProximityRadius, var2.staticDecayRate);
        this.stamina = new StaminaModel(var2.staminaDrain, var2.staminaRegen, var2.staminaRecoverAt);
    }

    public boolean active() {
        return this.alive && !this.escaped;
    }
}
