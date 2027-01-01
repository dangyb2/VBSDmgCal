package vbsdmgcal.model.stats;
public record UnitStats(int hp, int atk, int def, int spd, int wis) {
    public static final int MIN_STATS=1;
    public static final int MAX_STATS=9999;

    public UnitStats(int hp, int atk, int def, int spd) {
        this(hp, atk, def, spd, 0);
    }

    public UnitStats {
        if (wis < 0 || wis > MAX_STATS) throw new IllegalArgumentException("WIS out of range");
        if (hp < MIN_STATS || atk < MIN_STATS || def < MIN_STATS || spd < MIN_STATS) {
            throw new IllegalArgumentException(
                    "Stats must be greater than zero"
            );
        }
        if (hp > MAX_STATS || atk > MAX_STATS || def > MAX_STATS || spd > MAX_STATS) {
            throw new IllegalArgumentException(
                    "Stats must be at most " + MAX_STATS
            );
        }

    }
    public MutableUnitStats toMutableUnitStats() {
        MutableUnitStats out = new MutableUnitStats(hp, atk, def, spd);
        out.setWis(wis);
        return out;
    }
}