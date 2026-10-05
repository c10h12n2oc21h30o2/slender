package dev.two.slender.night.items;

import java.util.Optional;

/** Huecos del menú de recompensa de la sala: arriba las 3 cartas, abajo las 2 opciones del voto (spec B §7.3). */
public final class RewardMenu {
    private static final int[] CARDS = {11, 13, 15};
    private static final int[] VOTES = {20, 24};

    private RewardMenu() {
    }

    public static int[] cardSlots() {
        return CARDS.clone();
    }

    public static int[] voteSlots() {
        return VOTES.clone();
    }

    public static Optional<Integer> cardAt(int slot) {
        return index(CARDS, slot);
    }

    public static Optional<Integer> voteAt(int slot) {
        return index(VOTES, slot);
    }

    private static Optional<Integer> index(int[] slots, int slot) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }
}
