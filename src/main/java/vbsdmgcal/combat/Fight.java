package vbsdmgcal.combat;


import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.DamageResult;

import java.util.List;
import java.util.Objects;

import static vbsdmgcal.combat.StatBuilder.buildStats;
import static vbsdmgcal.combat.Strikes.isRanged;
import static vbsdmgcal.combat.Strikes.isTaunted;

/** Entry point of the damage calculation: sets up a matchup and aggregates many trials. */
public class Fight {
    private static final int TRIALS = 10_000;

    public static DamageResult dmgCal(@NotNull Unit attackerUnit, @NotNull Unit defenderUnit,
                                      @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      int numberOfTurns, int attackerHealPct, int defenderHealPct) {
        return dmgCal(attackerUnit, List.of(), defenderUnit, List.of(), timeOfDay, moonCycle,
                numberOfTurns, attackerHealPct, defenderHealPct);
    }

    public static DamageResult dmgCal(@NotNull Unit attackerUnit, @NotNull List<Unit> attackerAllies,
                                      @NotNull Unit defenderUnit, @NotNull List<Unit> defenderAllies,
                                      @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      int numberOfTurns, int attackerHealPct, int defenderHealPct) {
        Objects.requireNonNull(attackerUnit);
        Objects.requireNonNull(defenderUnit);
        Objects.requireNonNull(moonCycle);
        Objects.requireNonNull(timeOfDay);
        SimResult r = simulate(attackerUnit, attackerAllies, defenderUnit, defenderAllies, timeOfDay, moonCycle,
                numberOfTurns, attackerHealPct, defenderHealPct, TRIALS, System.nanoTime());
        return new DamageResult(100.0 - r.avgAvoidPercent(), r.avgCritPercent(),
                r.meanDealt(), r.meanTaken());
    }

    public static SimResult simulate(Unit attackerUnit, Unit defenderUnit, TimeOfDay timeOfDay,
                                     MoonCycle moonCycle, int turns,
                                     int attackerHealPct, int defenderHealPct, int trials, long seed) {
        return simulate(attackerUnit, List.of(), defenderUnit, List.of(), timeOfDay, moonCycle,
                turns, attackerHealPct, defenderHealPct, trials, seed);
    }

    /**
     * Same as above, with the rest of each side's division.
     *
     * @param attackerAllies up to 5 units, not including the attacker
     * @param defenderAllies up to 5 units, not including the defender
     */
    public static SimResult simulate(Unit attackerUnit, List<Unit> attackerAllies,
                                     Unit defenderUnit, List<Unit> defenderAllies,
                                     TimeOfDay timeOfDay, MoonCycle moonCycle, int turns,
                                     int attackerHealPct, int defenderHealPct, int trials, long seed) {
        Combatant attacker = new Combatant(attackerUnit, true);
        Combatant defender = new Combatant(defenderUnit, false);
        attacker.setAllies(attackerAllies);
        defender.setAllies(defenderAllies);
        if (attacker.hasSkill(Skill.DEFENSE_ONLY) && !isRanged(attacker, defender) && !isTaunted(attacker, defender))
            return new SimResult(trials, 0, 0, 0, 0, 0, 0, 0, 0, 0, 100);

        // Pristine copies, used only to precompute the stats each side has after being dispelled.
        Combatant attackerDispelled = new Combatant(attacker);
        Combatant defenderDispelled = new Combatant(defender);

        // deterministic setup, done once
        buildStats(attacker, defender, timeOfDay, moonCycle, false);
        buildStats(defender, attacker, timeOfDay, moonCycle, false);
        buildStats(attackerDispelled, defender, timeOfDay, moonCycle, true);
        buildStats(defenderDispelled, attacker, timeOfDay, moonCycle, true);
        TrialRunner runner = new TrialRunner(attacker, defender,
                TrialRunner.Snapshot.of(attacker, attackerDispelled),
                TrialRunner.Snapshot.of(defender, defenderDispelled),
                turns, timeOfDay, attackerHealPct / 100.0, defenderHealPct / 100.0,
                new java.util.SplittableRandom(seed));
        double[] dealt = new double[trials];
        double taken = 0, crit = 0, avoid = 0, kills = 0;
        long swings = 0;
        int deaths = 0;

        for (int t = 0; t < trials; t++) {
            TrialRunner.Trial r = runner.run();
            dealt[t] = r.dealt();
            taken += r.taken();
            kills += r.kills();
            crit += r.critSum();
            avoid += r.avoidSum();
            swings += r.swings();
            if (r.attackerDied()) deaths++;
        }

        double mean = java.util.Arrays.stream(dealt).average().orElse(0);
        double var = trials > 1
                ? java.util.Arrays.stream(dealt).map(x -> (x - mean) * (x - mean)).sum() / (trials - 1) : 0;
        java.util.Arrays.sort(dealt);

        return new SimResult(trials, mean, Math.sqrt(var),
                pct(dealt, 0.05), pct(dealt, 0.50), pct(dealt, 0.95),
                taken / trials, deaths / (double) trials, kills / trials,
                swings == 0 ? 0 : crit / swings * 100.0,
                swings == 0 ? 0 : avoid / swings * 100.0);
    }

    private static double pct(double[] sorted, double p) {
        if (sorted.length == 0) return 0;
        return sorted[Math.min(sorted.length - 1, (int) (p * sorted.length))];
    }

    public record SimResult(int trials, double meanDealt, double sdDealt,
                            double p5Dealt, double medianDealt, double p95Dealt,
                            double meanTaken, double attackerDeathRate, double meanKills,
                            double avgCritPercent, double avgAvoidPercent) {
    }
}
