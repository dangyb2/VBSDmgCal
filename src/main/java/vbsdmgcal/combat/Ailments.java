package vbsdmgcal.combat;

import vbsdmgcal.model.stats.UnitStats;

final class Ailments {
    static final int MAX_POISON = 50;
    static final double CURSE_STAT_MULTIPLIER = 0.9;
    static final int SEAL_ABSOLUTE_CURE_REDUCTION = 1;

    private int poison;
    private boolean cursed;
    private boolean sealed;
    private boolean dispelled;
    private int atkDebuff, defDebuff, spdDebuff;

    /** Stats with every self-gained skill bonus removed. Only atk/def/spd are used. */
    private UnitStats dispelledStats;

    void reset(UnitStats dispelledStats) {
        this.dispelledStats = dispelledStats;
        poison = 0;
        cursed = sealed = dispelled = false;
        atkDebuff = defDebuff = spdDebuff = 0;
    }

    // --- poison ---
    int poison() {
        return poison;
    }

    void addPoison(int amount) {
        poison = Math.min(MAX_POISON, poison + amount);
    }

    // --- curse ---
    boolean isCursed() {
        return cursed;
    }

    /** @return true if this call newly cursed the unit */
    boolean curse() {
        if (cursed) return false;
        cursed = true;
        return true;
    }

    // --- seal ---
    boolean isSealed() {
        return sealed;
    }

    void seal() {
        sealed = true;
    }

    boolean canHeal() {
        return !cursed && !sealed;
    }

    // --- dispel ---
    boolean isDispelled() {
        return dispelled;
    }

    /** @return true if this call newly dispelled the unit */
    boolean dispel() {
        if (dispelled) return false;
        dispelled = true;
        return true;
    }

    UnitStats dispelledStats() {
        return dispelledStats;
    }

    // --- stat debuffs (flat, cumulative) ---
    void addDebuff(int atk, int def, int spd) {
        atkDebuff += atk;
        defDebuff += def;
        spdDebuff += spd;
    }

    int atkDebuff() {
        return atkDebuff;
    }

    int defDebuff() {
        return defDebuff;
    }

    int spdDebuff() {
        return spdDebuff;
    }
}
