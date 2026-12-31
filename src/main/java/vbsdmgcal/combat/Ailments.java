package vbsdmgcal.combat;

import vbsdmgcal.model.stats.UnitStats;

final class Ailments {
    static final int MAX_POISON = 50;
    static final double CURSE_STAT_MULTIPLIER = 0.9;
    static final int SEAL_ABSOLUTE_CURE_REDUCTION = 1;
    /** Paralysis stacks at which the unit can no longer act. */
    static final int PARALYSIS_THRESHOLD = 2;
    static final int FREEZE_ROUNDS = 2;
    static final double FREEZE_HP_DAMAGE = 0.10;
    static final int FREEZE_STALL_PERCENT = 35;
    private int poison;
    private boolean cursed;
    private boolean sealed;
    private boolean dispelled;
    private boolean revived;
    private int atkDebuff, defDebuff, spdDebuff;
    private int paralysis;
    private boolean turnLostToParalysis;
    private boolean charmed;
    private int freezeRounds;
    /** This round's "frozen, can't act" roll; null until it is first needed. */
    private Boolean freezeStall;

    /** Stats with every self-gained skill bonus removed. Only atk/def/spd are used. */
    private UnitStats dispelledStats;

    void reset(UnitStats dispelledStats) {
        this.dispelledStats = dispelledStats;
        poison = 0;
        cursed = sealed = dispelled = revived = false;
        atkDebuff = defDebuff = spdDebuff = 0;
        paralysis = freezeRounds = 0;
        turnLostToParalysis = charmed = false;
        freezeStall = null;
    }

    // --- paralysis ---
    void addParalysis(int amount) {
        paralysis = Math.min(PARALYSIS_THRESHOLD, paralysis + amount);
    }

    boolean isParalyzed() {
        return paralysis >= PARALYSIS_THRESHOLD;
    }

    void loseTurnToParalysis() {
        turnLostToParalysis = true;
    }

    boolean isCharmed() {
        return charmed;
    }

    void charm() {
        charmed = true;
    }
    boolean isFrozen() {
        return freezeRounds > 0;
    }

    /** Applies freeze, or restarts its duration if already frozen. */
    void freeze() {
        freezeRounds = FREEZE_ROUNDS;
    }

    Boolean freezeStall() {
        return freezeStall;
    }

    void setFreezeStall(boolean stall) {
        freezeStall = stall;
    }

    /** Expires whatever ends with the round. Call after end-of-round damage. */
    void endRound() {
        // Paralysis stays until it has actually cost the unit a turn.
        if (turnLostToParalysis) paralysis = 0;
        turnLostToParalysis = false;
        charmed = false;
        if (freezeRounds > 0) freezeRounds--;
        freezeStall = null;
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

    // --- revival (once per fight) ---
    boolean hasRevived() {
        return revived;
    }

    void markRevived() {
        revived = true;
    }

    void resetRevival() {
        revived = false;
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
