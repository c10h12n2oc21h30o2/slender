package dev.two.slender.night.items;

import java.util.ArrayList;
import java.util.List;

/** Lo de un jugador en la noche: casa, niveles, objetos guardados, cargas del kit y carta pendiente. */
public final class Loadout {
    public static final int MAX_FOUND = 2;
    public static final int MAX_ITEM = 3;
    public static final int MAX_PASSIVE = 2;

    private final House house;
    private int itemLevel = 1;
    private int passiveLevel = 1;
    private final List<FoundItem> found = new ArrayList<>();
    private int charges;
    private int extraCharges;
    private final List<RewardCard> pending = new ArrayList<>();

    public Loadout(House house) {
        this.house = house;
    }

    public House house() {
        return this.house;
    }

    public int itemLevel() {
        return this.itemLevel;
    }

    public int passiveLevel() {
        return this.passiveLevel;
    }

    public boolean upgradeItem() {
        if (this.itemLevel >= MAX_ITEM) {
            return false;
        }
        this.itemLevel++;
        return true;
    }

    public boolean upgradePassive() {
        if (this.passiveLevel >= MAX_PASSIVE) {
            return false;
        }
        this.passiveLevel++;
        return true;
    }

    /** Para cargar lo guardado: niveles acotados a 1…máximo. */
    public void setLevels(int item, int passive) {
        this.itemLevel = Math.max(1, Math.min(MAX_ITEM, item));
        this.passiveLevel = Math.max(1, Math.min(MAX_PASSIVE, passive));
    }

    public List<FoundItem> found() {
        return List.copyOf(this.found);
    }

    public boolean addFound(FoundItem f) {
        if (this.found.size() >= MAX_FOUND) {
            return false;
        }
        this.found.add(f);
        return true;
    }

    public boolean removeFound(int index) {
        if (index < 0 || index >= this.found.size()) {
            return false;
        }
        this.found.remove(index);
        return true;
    }

    public int charges() {
        return this.charges;
    }

    /** Al empezar una fase: 1 carga, más el bono de grupo y las cargas extra (que se gastan aquí). */
    public void recharge(int bonus) {
        this.charges = 1 + Math.max(0, bonus) + this.extraCharges;
        this.extraCharges = 0;
    }

    public boolean useCharge() {
        if (this.charges <= 0) {
            return false;
        }
        this.charges--;
        return true;
    }

    public int extraCharges() {
        return this.extraCharges;
    }

    public void addExtraCharge() {
        this.extraCharges++;
    }

    public void setExtraCharges(int n) {
        this.extraCharges = Math.max(0, n);
    }

    public List<RewardCard> pendingCards() {
        return List.copyOf(this.pending);
    }

    public void offer(List<RewardCard> cards) {
        this.pending.clear();
        this.pending.addAll(cards);
    }

    public void clearCards() {
        this.pending.clear();
    }

    public Loadout copy() {
        Loadout c = new Loadout(this.house);
        c.itemLevel = this.itemLevel;
        c.passiveLevel = this.passiveLevel;
        c.found.addAll(this.found);
        c.charges = this.charges;
        c.extraCharges = this.extraCharges;
        c.pending.addAll(this.pending);
        return c;
    }
}
