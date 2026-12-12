package vbsdmgcal.util;


public record DamageResult(
        double hitChance,
        double critChance,
        double avgDmg,
        double avgDmgTaken
) {
    public static final DamageResult ZERO = new DamageResult(0,  0, 0,0);
    public DamageResult plus(DamageResult o) {
        return new DamageResult(hitChance,critChance,
                avgDmg+o.avgDmg,avgDmgTaken+o.avgDmgTaken);
    }
}