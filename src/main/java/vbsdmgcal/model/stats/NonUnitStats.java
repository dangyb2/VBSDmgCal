package vbsdmgcal.model.stats;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public record NonUnitStats(int atk, int def, int spd, int wis) {
    public NonUnitStats(int atk, int def, int spd) {
        this(atk, def, spd, 0);
    }

    public NonUnitStats() {
        this(0, 0, 0, 0);
    }
    public NonUnitStats plus(@NotNull NonUnitStats other) {
        Objects.requireNonNull(other, "other");
        return new NonUnitStats(this.atk + other.atk, this.def + other.def, this.spd + other.spd, this.wis + other.wis);
    }
}