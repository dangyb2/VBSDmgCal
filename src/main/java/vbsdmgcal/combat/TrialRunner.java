package vbsdmgcal.combat;

import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.stats.UnitStats;

import java.util.List;
import java.util.random.RandomGenerator;

import vbsdmgcal.combat.Strikes.HitFlags;
import static vbsdmgcal.combat.AilmentEffects.*;
import static vbsdmgcal.combat.Dice.roll;
import static vbsdmgcal.combat.Recovery.*;
import static vbsdmgcal.combat.Strikes.*;

/** Plays out fights between one attacker and one defender. Reuses its combatants, so it is not thread-safe. */
final class TrialRunner {
    private static final int MAX_WILD_FANG_PROCS = 6;

    private final Combatant attacker;
    private final List<Combatant> pool;
    private final Snapshot attackerStart, defenderStart;
    private final Strike attack, counter;
    private final int totalHitsPercent;
    private final double attackerDragonScale, defenderDragonScale;
    private final int turns;
    private final TimeOfDay timeOfDay;
    private final RandomGenerator rng;

    TrialRunner(Combatant attacker, Combatant defender, Snapshot attackerStart, Snapshot defenderStart,
                int turns, TimeOfDay timeOfDay, RandomGenerator rng) {
        this.attacker = attacker;
        this.pool = Targeting.createTargetPool(defender);
        this.attackerStart = attackerStart;
        this.defenderStart = defenderStart;
        this.attack = buildAttackProfile(attacker, defender, timeOfDay);
        this.counter = buildCounterProfile(defender, attacker, timeOfDay);
        this.totalHitsPercent = 100 + attacker.getSkill(Skill.ADDED_ATTACK)
                + 100 * Math.max(0, attacker.getSkill(Skill.LEGION_ATTACK) - 1);
        this.attackerDragonScale = dragonScaleFactor(attacker, defender);
        this.defenderDragonScale = dragonScaleFactor(defender, attacker);
        this.turns = turns;
        this.timeOfDay = timeOfDay;
        this.rng = rng;
    }

    Trial run() {
        attackerStart.restore(attacker);
        List<List<Combatant>> groups = Targeting.spawnTargets(attacker, pool, rng);
        List<Combatant> enemies = groups.stream().flatMap(List::stream).toList();
        enemies.forEach(defenderStart::restore);
        Tally tally = new Tally();
        for (int i = 0; i < turns && !tally.dead; i++) {
            attackPhase(groups, tally);
            if (!tally.dead) endRound(enemies, tally);
        }
        return new Trial(tally.dealt, tally.taken, tally.crit, tally.avoid, tally.swings, tally.kills, tally.dead);
    }

    private void attackPhase(List<List<Combatant>> groups, Tally tally) {
        int left = totalHitsPercent; // 100 per guaranteed swing; a remainder is the chance of one more
        int swingsThisTurn = 0; // restarts the division cycle every turn
        while (left > 0 && !tally.dead) {
            if (!roll(rng, left)) break;
            left -= 100;
            if (canAct(attacker, rng)) swing(groups.get(swingsThisTurn++ % groups.size()), tally);
        }
    }

    private void swing(List<Combatant> enemies, Tally tally) {
        Combatant defender = enemies.getFirst();
        int attackerCrit = critChance(attacker, defender, attack);
        int defenderCrit = critChance(defender, attacker, counter);
        tally.crit += attackerCrit / 100.0;
        tally.avoid += avoidChance(attack, attackerCrit, canAct(defender, rng));
        tally.swings++;
        // Wild Fang gains from this swing's kills only apply once the whole swing is over.
        int procsBefore = tally.wildFangProcs;
        for (int j = 0; j < enemies.size(); j++) {
            strikeTarget(enemies.get(j), j == 0, attackerCrit, defenderCrit, tally);
            if (tally.dead) return;
        }
        for (int j = procsBefore; j < tally.wildFangProcs; j++) {
            gainStatsFromSkill(attacker, Skill.WILD_FANG);
        }
    }

    private static int critChance(Combatant striker, Combatant target, Strike strike) {
        return calculateCritChance(striker.hasSkill(Skill.CRITICAL_BOOST),
                calculateBaseCritChance(striker, target), strike.critChanceModifier());
    }

    /** One attack on one target, plus the counter if this is the primary target. */
    private void strikeTarget(Combatant target, boolean primary, int attackerCrit, int defenderCrit, Tally tally) {
        HitFlags attackFlags = new HitFlags(), counterFlags = new HitFlags();
        boolean targetCanAct = canAct(target, rng);
        int rawDealt = Math.max(0, hit(attacker, target, attack, attackerCrit, targetCanAct, timeOfDay, rng, attackFlags));
        if (!primary) rawDealt /= 2;

        int counterHit = MISS;
        if (primary) {
            if (targetCanAct) counterHit = hit(target, attacker, counter, defenderCrit, true, timeOfDay, rng,counterFlags);
            else counterFlags.noStrike = true;
        }
        int rawTaken = Math.max(0, counterHit);

        boolean dealtNullified = rawDealt < rawTaken * defenderDragonScale;
        boolean takenNullified = rawTaken < rawDealt * attackerDragonScale;
        int dealt = dealtNullified ? 0 : rawDealt;
        int taken = takenNullified ? 0 : rawTaken;
        // Clamp before ailments and life steal, so both see the damage actually done.
        dealt = spare(attacker, target, dealt);
        taken = spare(target, attacker, taken);

        boolean attackerAilmentsReach = primary || attacker.hasSkill(Skill.MULTI_AILMENT);
        // Attack lands first: if it stops the target, the counter never happens.
        boolean charmSeals = false;
        if (attackerAilmentsReach && !attackFlags.stopsAilments()
                && dealt < target.getCombatStats().getHp()) {
            charmSeals = inflictControl(attacker, target, dealt, rng);
            if (primary && targetCanAct && !canAct(target, rng)) {
                taken = 0;
                counterFlags.noStrike = true;
            }
        }

        int attackerVamp = attackerAilmentsReach ? vamp(dealt, attacker, target) : 0;
        int enemyVamp = vamp(taken, target, attacker);

        int targetHpBefore = target.getCombatStats().getHp();
        int enemyHealed = applyDamageAndLifeSteal(target, dealt, enemyVamp);
        boolean killed = target.getCombatStats().getHp() <= 0;
        int blastOnAttacker = 0;
        if (killed) {
            blastOnAttacker = selfDestructDamage(target, attacker, targetHpBefore, timeOfDay);
            recordKill(target, tally);
        } else if (attackerAilmentsReach && !attackFlags.stopsAilments()) {
            inflictAilments(attacker, target, dealt, rng);
            if (charmSeals) target.getAilments().seal();
        }

        int attackerHpBefore = attacker.getCombatStats().getHp();
        int attackerHealed = applyDamageAndLifeSteal(attacker, taken, attackerVamp);
        boolean countered = attacker.getCombatStats().getHp() <= 0;
        tally.dealt += dealt - enemyHealed;
        tally.taken += taken - attackerHealed;

        // Self Destruct answers attacks and counters only, so the two cannot chain.
        attacker.getCombatStats().setHp(attacker.getCombatStats().getHp() - blastOnAttacker);
        tally.taken += blastOnAttacker;
        if (countered) {
            if (!killed) {
                int blast = selfDestructDamage(attacker, target, attackerHpBefore, timeOfDay);
                tally.dealt += blast;
                target.getCombatStats().setHp(target.getCombatStats().getHp() - blast);
                if (target.getCombatStats().getHp() <= 0) recordKill(target, tally);
            }
        }
        if (attacker.getCombatStats().getHp() <= 0 && !tryRevive(attacker)) {
            tally.dead = true;
            return;
        }
        if (primary && !counterFlags.stopsAilments() && target.hasSkill(Skill.COUNTER_AILMENT)) {
            boolean counterCharmSeals = inflictControl(target, attacker, taken, rng);
            inflictAilments(target, attacker, taken, rng);
            if (counterCharmSeals) attacker.getAilments().seal();
        }
    }

    /** Pacifist: a hit from this striker leaves its target with at least 1 HP. */
    private static int spare(Combatant striker, Combatant target, int damage) {
        if (!striker.hasSkill(Skill.PACIFIST)) return damage;
        return Math.min(damage, Math.max(0, target.getCombatStats().getHp() - 1));
    }

    private void recordKill(Combatant target, Tally tally) {
        if (tryRevive(target)) return;
        defenderStart.restore(target);
        for (int e = 0; e < tally.evolveStacks; e++) {
            gainStatsFromSkill(target, Skill.EVOLVE);
        }
        tally.kills++;
        if (tally.wildFangProcs < MAX_WILD_FANG_PROCS) tally.wildFangProcs++;
    }

    /** Poison and healing resolve together (see Recovery.endOfRound). */
    private void endRound(List<Combatant> enemies, Tally tally) {
        Combatant defender = enemies.getFirst();
        tally.taken += endOfRound(attacker, defender, timeOfDay);
        if (attacker.getCombatStats().getHp() <= 0 && !tryRevive(attacker)) {
            tally.dead = true;
            return;
        }
        for (Combatant enemy : enemies) {
            tally.dealt += endOfRound(enemy, attacker, timeOfDay);
            if (enemy.getCombatStats().getHp() <= 0) {
                int procsBefore = tally.wildFangProcs;
                recordKill(enemy, tally);
                if (tally.wildFangProcs > procsBefore) gainStatsFromSkill(attacker, Skill.WILD_FANG);
            }
            gainStatsFromSkill(enemy, Skill.EVOLVE);
        }
        tally.evolveStacks++;
        gainStatsFromSkill(attacker, Skill.EVOLVE);
    }

    /** Running totals for one trial. */
    private static final class Tally {
        double dealt, taken, crit, avoid;
        int swings, kills, wildFangProcs, evolveStacks;
        boolean dead;
    }

    record Trial(double dealt, double taken, double critSum, double avoidSum,
                 int swings, int kills, boolean attackerDied) {
    }

    /** Starting stats of a combatant, plus the stats it falls back to when dispelled. */
    record Snapshot(UnitStats stats, UnitStats dispelledStats) {
        static Snapshot of(Combatant built, Combatant dispelledVersion) {
            return new Snapshot(built.getCombatStats().toUnitStats(),
                    dispelledVersion.getCombatStats().toUnitStats());
        }

        void restore(Combatant c) {
            c.getCombatStats().set(stats);
            c.getAilments().reset(dispelledStats);
        }
    }
}
