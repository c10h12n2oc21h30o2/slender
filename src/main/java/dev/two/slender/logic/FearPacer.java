package dev.two.slender.logic;

import java.util.Random;

/**
 * El ritmo del miedo de un jugador (1.17): calma, señales cada vez más seguidas, cinco segundos de silencio, susto y
 * respiro. Los tiempos, en segundos de partida; la tensión, de 0 a 1 según las páginas. Puro.
 */
public final class FearPacer {
    /** Lo que toca: nada, un ruido, silencio porque viene uno, o el susto. */
    public enum Beat { REST, CUE, HUSH, SCARE }

    /** Silencio antes del susto y margen mínimo entre uno visto y el siguiente. */
    private static final double SILENCE = 5;
    private static final double APART = 30;

    private final double frequency;
    private final Random rnd;
    private double calmUntil;
    private double scareAt;
    private double nextCue;
    private double lastScare = Double.NEGATIVE_INFINITY;
    private boolean showing;
    private int nextPage;

    /** @param frequency 1 = lo normal; 2 = el doble de sustos; 0 = ninguno */
    public FearPacer(double frequency, Random rnd, double now) {
        this.frequency = frequency;
        this.rnd = rnd;
        this.nextPage = 1 + rnd.nextInt(2);
        this.plan(now, 15, this.between(45, 75));
    }

    /** Qué toca en este momento (se pregunta cada segundo). */
    public Beat beat(double now, double tension) {
        if (this.frequency <= 0) {
            return Beat.REST;
        }
        if (this.showing) {
            return Beat.HUSH;
        }
        if (now >= this.scareAt) {
            return Beat.SCARE;
        }
        if (now >= this.scareAt - SILENCE) {
            return Beat.HUSH;
        }
        if (now < this.calmUntil || now < this.nextCue) {
            return Beat.REST;
        }
        double k = (now - this.calmUntil) / Math.max(1, this.scareAt - this.calmUntil);
        this.nextCue = now + (20 - 12 * k) * this.between(0.75, 1.25);
        return Beat.CUE;
    }

    /** ¿Tiene que callarse la música? Viene uno o lo tiene delante. */
    public boolean quiet(double now) {
        return this.frequency > 0 && (this.showing || now >= this.scareAt - SILENCE);
    }

    /** Hay uno a la vista (o a su espalda): nada más hasta saber si lo ha visto. */
    public void launched(double now) {
        this.showing = true;
    }

    /** Lo ha visto: respiro y vuelta a empezar, más corta cuantas más páginas lleve. */
    public void seen(double now, double tension) {
        this.showing = false;
        this.lastScare = now;
        this.plan(now, this.between(22, 35), (125 - 55 * tension) * this.between(0.8, 1.2));
    }

    /** No lo ha visto: otro en medio minuto. */
    public void missed(double now) {
        this.showing = false;
        this.plan(now, 4, this.between(18, 30));
    }

    /** No había dónde ponerlo: se vuelve a intentar en unos segundos. */
    public void retry(double now) {
        this.showing = false;
        this.scareAt = now + this.between(4, 7);
    }

    /** Se espera a que pase por donde quepa (1.19): se mira cada segundo, y en silencio. */
    public void lookOut(double now) {
        this.showing = false;
        this.scareAt = now + 0.9;
    }

    /** ¿Vale ahora uno que se quedó sin su turno (1.19)? Ni en la calma ni pegado a otro. */
    public boolean ripe(double now) {
        return this.frequency > 0 && !this.showing && now >= this.calmUntil && now - this.lastScare >= APART;
    }

    /** El de verdad anda cerca: ese ya es el susto. */
    public void real(double now) {
        this.lastScare = now;
        this.scareAt = Math.max(this.scareAt, now + APART);
        this.calmUntil = Math.max(this.calmUntil, now + 12);
    }

    /** Coge una página: ¿está detrás al girarse? En la primera o la segunda, y luego cada dos o tres; en la última, no. */
    public boolean page(double now, int collected, int total) {
        if (this.frequency <= 0 || this.showing || collected >= total || collected < this.nextPage) {
            return false;
        }
        if (now - this.lastScare < APART) {
            this.nextPage = collected + 1;
            return false;
        }
        this.nextPage = collected + 2 + this.rnd.nextInt(2);
        return true;
    }

    private void plan(double now, double rest, double gap) {
        this.calmUntil = now + rest;
        this.nextCue = this.calmUntil;
        this.scareAt = now + gap / this.frequency;
    }

    private double between(double a, double b) {
        return a + this.rnd.nextDouble() * (b - a);
    }
}
