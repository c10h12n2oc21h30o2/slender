package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;

/** Una baraja (1.17): salen todas antes de repetir y nunca la misma dos veces seguidas, si hay otra que valga. Puro. */
public final class Deck<T> {
    private final List<T> all;
    private final Random rnd;
    private final List<T> left = new ArrayList<>();
    private T last;

    public Deck(List<T> all, Random rnd) {
        this.all = new ArrayList<>(all);
        this.rnd = rnd;
    }

    /** Esa, esta vez, entre las primeras (1.19). */
    public Deck<T> early(T card, int within) {
        this.shuffle();
        this.left.remove(card);
        this.left.add(this.rnd.nextInt(within), card);
        return this;
    }

    /** Esa ya no vuelve a salir (1.19). */
    public void retire(T card) {
        this.all.remove(card);
        this.left.remove(card);
    }

    /** La siguiente que valga ahora; las que no, se quedan para luego. */
    public Optional<T> next(Predicate<T> fits) {
        Optional<T> card = this.peek(fits);
        card.ifPresent(c -> {
            this.left.remove(c);
            this.last = c;
        });
        return card;
    }

    /** La que saldría ahora, sin sacarla. */
    public Optional<T> peek(Predicate<T> fits) {
        if (this.left.isEmpty()) {
            this.shuffle();
        }
        Optional<T> card = this.first(fits);
        if (card.isEmpty()) {
            this.shuffle();
            card = this.first(fits);
        }
        return card;
    }

    private Optional<T> first(Predicate<T> fits) {
        return this.left.stream().filter(fits).findFirst();
    }

    /** Todas otra vez, y la última que salió, al final. */
    private void shuffle() {
        this.left.clear();
        this.left.addAll(this.all);
        Collections.shuffle(this.left, this.rnd);
        if (this.left.remove(this.last)) {
            this.left.add(this.last);
        }
    }
}
