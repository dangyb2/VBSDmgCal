package vbsdmgcal.combat;


import java.util.ArrayList;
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
                                      int numberOfTurns) {
        return dmgCal(attackerUnit, List.of(), defenderUnit, List.of(), timeOfDay, moonCycle,
                numberOfTurns);
    }

    public static DamageResult dmgCal(@NotNull Unit attackerUnit, @NotNull List<Unit> attackerAllies,
                                      @NotNull Unit defenderUnit, @NotNull List<Unit> defenderAllies,
                                      @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      int numberOfTurns) {
        return dmgCal(attackerUnit, attackerAllies, List.of(), defenderUnit, defenderAllies, List.of(),
                timeOfDay, moonCycle, numberOfTurns);
    }

    public static DamageResult dmgCal(@NotNull Unit attackerUnit, @NotNull List<Unit> attackerAllies,
                                      @NotNull List<List<Unit>> attackerLegion,
                                      @NotNull Unit defenderUnit, @NotNull List<Unit> defenderAllies,
                                      @NotNull List<List<Unit>> defenderLegion,
                                      @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      int numberOfTurns) {
        Objects.requireNonNull(attackerUnit);
        Objects.requireNonNull(defenderUnit);
        Objects.requireNonNull(moonCycle);
        Objects.requireNonNull(timeOfDay);
        SimResult r = simulate(attackerUnit, attackerAllies, attackerLegion, defenderUnit, defenderAllies,
                defenderLegion, timeOfDay, moonCycle, numberOfTurns, TRIALS, System.nanoTime());
        return new DamageResult(100.0 - r.avgAvoidPercent(), r.avgCritPercent(),
                r.meanDealt(), r.meanTaken());
    }

    /** Gives every teammate and legion member the WIS it has in battle, which its heals use. */
    private static void buildHealerWis(Combatant self, Unit selfUnit, List<Unit> allies, List<List<Unit>> others,
                                       Combatant opponent, TimeOfDay timeOfDay, MoonCycle moonCycle) {
        List<List<Unit>> divisions = new ArrayList<>();
        List<Unit> own = new ArrayList<>();
        own.add(selfUnit);
        own.addAll(allies);
        divisions.add(own);
        divisions.addAll(others);

        List<Combatant> members = self.legionAllies(); // same order as the divisions, without self
        int next = 0;
        for (int d = 0; d < divisions.size(); d++) {
            for (int m = d == 0 ? 1 : 0; m < divisions.get(d).size(); m++) {
                List<Unit> mates = new ArrayList<>(divisions.get(d));
                Unit unit = mates.remove(m);
                List<List<Unit>> rest = new ArrayList<>(divisions);
                rest.remove(d);
                Combatant healer = new Combatant(unit, self.isAttacker());
                healer.setAllies(mates);
                healer.setOtherDivisions(rest);
                buildStats(healer, opponent, timeOfDay, moonCycle, false);
                members.get(next++).getCombatStats().setWis(healer.getCombatStats().getWis());
            }
        }
    }

    public static SimResult simulate(Unit attackerUnit, Unit defenderUnit, TimeOfDay timeOfDay,
                                     MoonCycle moonCycle, int turns,
                                     int trials, long seed) {
        return simulate(attackerUnit, List.of(), defenderUnit, List.of(), timeOfDay, moonCycle,
                turns, trials, seed);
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
                                     int trials, long seed) {
        return simulate(attackerUnit, attackerAllies, List.of(), defenderUnit, defenderAllies, List.of(),
                timeOfDay, moonCycle, turns, trials, seed);
    }

    /**
     * Same as above, with each side's whole legion.
     *
     * @param attackerLegion the attacker's other two divisions
     * @param defenderLegion the defender's other two divisions
     */
    public static SimResult simulate(Unit attackerUnit, List<Unit> attackerAllies, List<List<Unit>> attackerLegion,
                                     Unit defenderUnit, List<Unit> defenderAllies, List<List<Unit>> defenderLegion,
                                     TimeOfDay timeOfDay, MoonCycle moonCycle, int turns,
                                     int trials, long seed) {
        // Assist skills first, so that everything after sees the units as they fight.
        List<List<Unit>> attackers = new ArrayList<>();
        attackers.add(Assists.division(attackerUnit, attackerAllies));
        attackers.addAll(attackerLegion);
        attackers = Assists.apply(attackers);
        attackerUnit = attackers.getFirst().getFirst();
        attackerAllies = attackers.getFirst().subList(1, attackers.getFirst().size());
        attackerLegion = attackers.subList(1, attackers.size());
        List<List<Unit>> defenders = new ArrayList<>();
        defenders.add(Assists.division(defenderUnit, defenderAllies));
        defenders.addAll(defenderLegion);
        defenders = Assists.apply(defenders);
        defenderUnit = defenders.getFirst().getFirst();
        defenderAllies = defenders.getFirst().subList(1, defenders.getFirst().size());
        defenderLegion = defenders.subList(1, defenders.size());

        Combatant attacker = new Combatant(attackerUnit, true);
        Combatant defender = new Combatant(defenderUnit, false);
        attacker.setAllies(attackerAllies);
        defender.setAllies(defenderAllies);
        attacker.setOtherDivisions(attackerLegion);
        defender.setOtherDivisions(defenderLegion);
        if (attacker.hasSkill(Skill.DEFENSE_ONLY) && !isRanged(attacker, defender) && !isTaunted(attacker, defender))
            return new SimResult(trials, 0, 0, 0, 0, 0, 0, 0, 0, 0, 100);

        // Pristine copies, used only to precompute the stats each side has after being dispelled.
        Combatant attackerDispelled = new Combatant(attacker);
        Combatant defenderDispelled = new Combatant(defender);

        // deterministic setup, done once
        buildHealerWis(attacker, attackerUnit, attackerAllies, attackerLegion, defender, timeOfDay, moonCycle);
        buildHealerWis(defender, defenderUnit, defenderAllies, defenderLegion, attacker, timeOfDay, moonCycle);
        buildStats(attacker, defender, timeOfDay, moonCycle, false);
        buildStats(defender, attacker, timeOfDay, moonCycle, false);
        buildStats(attackerDispelled, defender, timeOfDay, moonCycle, true);
        buildStats(defenderDispelled, attacker, timeOfDay, moonCycle, true);
        TrialRunner runner = new TrialRunner(attacker, defender,
                TrialRunner.Snapshot.of(attacker, attackerDispelled),
                TrialRunner.Snapshot.of(defender, defenderDispelled),
                turns, timeOfDay,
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
