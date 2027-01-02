package dev.two.slender.night;

import dev.two.slender.logic.DirectorMath;
import dev.two.slender.logic.SoloRules;
import java.util.EnumSet;
import java.util.Set;

/**
 * Reglas puras de las fases de una noche: páginas, tiempo, poder de Slender y calendario de habilidades (spec §5). Se pregunta
 * por la fase; lo que vale cada una sale de su nivel en la historia.
 */
public final class NightPlan {
    private final NightSettings s;
    private final NightStory story;

    public NightPlan(NightSettings s, NightStory story) {
        this.s = s;
        this.story = story;
    }

    public NightSettings settings() {
        return this.s;
    }

    private int level(int phase) {
        return this.story.level(phase);
    }

    public int pages(int phase, int players, int spots) {
        double factor = this.s.playerFactor().floorEntry(Math.max(1, players)).getValue();
        int p = (int) Math.floor(this.s.pagesBase().get(this.level(phase) - 1) * factor + 0.5);
        return Math.max(this.s.pagesMin(), Math.min(p, Math.min(this.s.pagesMax(), spots)));
    }

    /** Segundos de la fase: base más el tiempo por página, escalado en las secciones grandes. */
    public int timeSeconds(int phase, int pages) {
        return (int) Math.round(this.s.timeBase() + this.s.timePerPage() * pages * this.timeScale(phase));
    }

    public double timeScale(int phase) {
        return this.s.timeScale().getOrDefault(this.story.sectionOf(phase), 1.0);
    }

    public double aggression(int phase, int collected, int total, double secsSincePage, boolean escape) {
        return aggression(phase, collected, total, secsSincePage, escape, SoloRules.GROUP);
    }

    public double aggression(int phase, int collected, int total, double secsSincePage, boolean escape, SoloRules rules) {
        if (escape) {
            return rules.escapeAggression() + this.s.escapePerPhase() * (this.level(phase) - 1);
        }
        double progress = total <= 0 ? 0 : 8.0 * collected / total * rules.pageWeight();
        return Math.min(8.0, progress + DirectorMath.anger(secsSincePage, this.s.angerSeconds(), rules))
                + this.s.aggressionPerPhase() * (this.level(phase) - 1);
    }

    public double staticFactor(int phase) {
        return 1.0 + this.s.staticPerPhase() * (this.level(phase) - 1);
    }

    public boolean dormantAllowed(int phase) {
        return this.level(phase) == 1;
    }

    public Set<Ability> abilities(int phase) {
        EnumSet<Ability> out = EnumSet.noneOf(Ability.class);
        for (Ability a : Ability.values()) {
            if (this.level(phase) >= a.unlock()) {
                out.add(a);
            }
        }
        return out;
    }

    /** Multiplicador de frecuencia de una habilidad en la fase (0 si aún no se ha estrenado). */
    public double frequency(Ability a, int phase) {
        int level = this.level(phase);
        return level < a.unlock() ? 0.0 : 1.0 + this.s.frequencyPerPhase() * (level - a.unlock());
    }

    /** Segundos corriendo seguidos para que Slender te oiga. */
    public double sprintThreshold(int phase) {
        return this.s.sprint().threshold() - this.s.sprint().dropPerPhase() * (this.level(phase) - Ability.SPRINT.unlock());
    }
}
