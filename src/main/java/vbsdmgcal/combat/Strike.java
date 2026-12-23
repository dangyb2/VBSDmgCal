package vbsdmgcal.combat;

/** Precomputed numbers for one side hitting the other. */
record Strike(int tiny, int evadeChance, int parryChance, int blockChance,
                      int critChanceModifier, double defNonCritModifier, double defCritModifier,
                      double nonCritMul, double critMul) {
}
