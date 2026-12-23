package vbsdmgcal.combat;

import java.util.random.RandomGenerator;

/** Percentage rolls. */
final class Dice {
    static boolean roll(RandomGenerator rng, int percent) {
        if (percent <= 0) return false;
        if (percent >= 100) return true;
        return rng.nextInt(100) < percent;
    }
}
