package vbsdmgcal.combat;


import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.DamageResult;

import java.util.*;
import java.util.random.RandomGenerator;

public class Fight {
    public static final double COUNTER_ATTACK_REDUCTION_MODIFIER = 3;
    public static final double BASE_CRIT_DMG = 1.5;
    public static final double LETHAL_CRIT_DEF_MODIFIER = 0.75;
    public static final double INTANGIBLE_BODY_REDUCTION_CAP = 60.0;
    public static final double DEFENSE_ONLY_MODIFIER = 0.5;
    public static final double MULTI_ATK_DMG_PER_LV = 0.35;
    public static final int MULTI_ATK_REDUCTION_PER_LVL = 5;
    public static final double HEART_PIERCE_REDUCTION = 25.0;
    public static final double BLOCK_DMG_MODIFIER = 0.25;
    public static final double GIANT_SLAY_PHYSIQUE_REDUCE = 10.0;
    public static final double FOCUSED_ATK_BASE = 1.5;
    public static final double FOCUSED_ATK_PIERCE = 2.0;
    public static final double FOCUSED_ATK_MAX = 2.5;
    private static final int TRIALS = 10_000;
    private static final int MAX_TARGETS = 6;

    private static void applyStatDebuff(Combatant debuffer,
                                        Combatant enemy) {
        int deduction;
        for (Map.Entry<Trait, Integer> entry : debuffer.getSkills().getSaps().entrySet()) {
            if (enemy.hasTrait(entry.getKey())) {
                deduction = -1 * entry.getValue();
                enemy.getCombatStats().add(deduction, deduction, deduction);
            }
        }
        deduction = -1 * debuffer.getSkills().getSap(Race.ALL);
        enemy.getCombatStats().add(deduction, deduction, deduction);
        for (Map.Entry<Trait, Integer> entry : debuffer.getSkills().getDominates().entrySet()) {
            if (enemy.hasTrait(entry.getKey())) {
                deduction = (int) (-0.5 * entry.getValue());
                enemy.getCombatStats().add(deduction, deduction, deduction);
            }
        }
        deduction = (int) (-0.5 * debuffer.getSkills().getDominate(Race.ALL));
        enemy.getCombatStats().add(deduction, deduction, deduction);
        deduction = (int) (-0.5 * debuffer.getSkill(Skill.HEROIC_AURA));
        enemy.getCombatStats().add(deduction, deduction, deduction);
    }


    private static void buildStats(Combatant self, Combatant opponent, TimeOfDay timeOfDay, MoonCycle moonCycle) {
        int bonus;
        self.getCombatStats().add(
                self.getSkill(Skill.ATTACK_FORMATION),
                self.getSkill(Skill.DEFENSE_FORMATION),
                self.getSkill(Skill.SPEED_FORMATION));
        self.getCombatStats().add(
                self.getSkill(Skill.ATTACK_DOMINATE),
                self.getSkill(Skill.DEFENSE_DOMINATE),
                self.getSkill(Skill.SPEED_DOMINATE));
        bonus = self.getSkill(Skill.DRAGON_SONG);
        self.getCombatStats().add(bonus, bonus, bonus);
        bonus = self.getSkill(Skill.DRAGON_RESONANCE);
        self.getCombatStats().add(bonus, bonus, bonus);
        applyStatDebuff(opponent, self);
        self.getCombatStats().add(
                -1 * opponent.getSkill(Skill.SAP_ATTACK),
                -1 * opponent.getSkill(Skill.SAP_DEFENSE),
                -1 * opponent.getSkill(Skill.SAP_SPEED));
        self.getCombatStats().add(
                (int) (-0.5 * opponent.getSkill(Skill.ATTACK_DOMINATE)),
                (int) (-0.5 * opponent.getSkill(Skill.DEFENSE_DOMINATE)),
                (int) (-0.5 * opponent.getSkill(Skill.SPEED_DOMINATE)));
        if (!self.hasTrait(Race.UNDEAD) && !self.hasTrait(Race.MECHANICAL)
                && !self.hasSkill(Skill.PURE_BLOOD) && !self.hasSkill(Skill.BRAVEHEART)) {
            bonus = (int) (opponent.getSkill(Skill.CURSED_ONES) / -2.0);
            self.getCombatStats().add(bonus, bonus, bonus);
        }

        self.getCombatStats().add(
                (int) (self.getCombatStats().getAtk() * self.getSkill(Skill.ATTACK_COMMAND) / 100.0),
                (int) (self.getCombatStats().getDef() * self.getSkill(Skill.DEFENSE_COMMAND) / 100.0),
                (int) (self.getCombatStats().getSpd() * self.getSkill(Skill.SPEED_COMMAND) / 100.0));
        double multiplier = self.getSkill(Skill.BERSERK) / 100.0;
        self.getCombatStats().add(
                (int) (self.getCombatStats().getAtk() * multiplier),
                (int) (self.getCombatStats().getDef() * multiplier),
                (int) (self.getCombatStats().getSpd() * multiplier));
        multiplier = self.getSkill(Skill.DRAGON_RESONANCE) / 100.0;
        self.getCombatStats().add(
                (int) (self.getCombatStats().getAtk() * multiplier),
                (int) (self.getCombatStats().getDef() * multiplier),
                (int) (self.getCombatStats().getSpd() * multiplier));

        double modifier = 1 + self.getMoonCycleModifier(moonCycle);
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier),
                (int) (self.getCombatStats().getSpd() * modifier));
        if (timeOfDay == TimeOfDay.NONE) return;
        double sunWorship = self.getSkill(Skill.SUN_WORSHIP) / 100.0;
        double nocturnal = self.getSkill(Skill.NOCTURNAL) / 100.0;
        double nightDebuff = 1;
        if (timeOfDay == TimeOfDay.DAY) {
            if (self.hasSkill(Skill.SUN_ADAPTED)) {
                nocturnal = 0;
            } else if (self.hasTrait(Race.NIGHT))
                nightDebuff = 0.5;
            modifier = (1 + sunWorship - nocturnal);
        } else {
            if (self.hasSkill(Skill.NIGHT_ADAPTED)) {
                sunWorship = 0;
            } else if (!self.hasTrait(Race.NIGHT))
                nightDebuff = 0.5;
            modifier = (1 + nocturnal - sunWorship);
        }
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier * nightDebuff),
                (int) (self.getCombatStats().getSpd() * modifier));

    }

    private static boolean isRanged(Combatant self, Combatant opponent) {
        if (self.hasSkill(Skill.DIMENSIONAL_SLASH))
            return true;
        if (self.hasSkill(Skill.RANGED_ATTACK))
            return !opponent.hasSkill(Skill.RANGED_NULL);
        return false;
    }

    private static boolean isTaunted(Combatant self, Combatant opponent) {
        return opponent.hasSkill(Skill.TAUNT) && !self.hasSkill(Skill.MENTAL_BLOCK);
    }

    private static int multiAttackAvoidancePenalty(SkillLoadOut loadOut) {
        int value = loadOut.getEffectiveNormalSkill(Skill.MULTI_ATTACK);
        if (value == 0) {
            return 0;
        }
        return (value + 1) * MULTI_ATK_REDUCTION_PER_LVL;
    }

    private static double calculateBaseCritChance(Combatant attacker, Combatant defender) {
        return 3.0 * Math.max(0, Math.sqrt(attacker.getCombatStats().getSpd()) - Math.sqrt(defender.getCombatStats().getSpd())) + 5.0;
    }

    private static double calculateCritChanceModifier(Combatant attacker, Combatant defender) {
        double ib = defender.getSkill(Skill.INTANGIBLE_BODY);
        if (attacker.getSkill(Skill.HEART_PIERCE) > 0)
            ib = Math.max(0.0, ib - HEART_PIERCE_REDUCTION);
        return attacker.getSkill(Skill.CRITICAL_BOOST) - defender.getSkill(Skill.CRITICAL_RESIST) - ib;

    }

    private static double calculateCritChance(boolean hasCriticalBoost, double baseCritChance, double critChanceModifier) {
        double cap = hasCriticalBoost ? 75.0 : 50.0;
        return Math.clamp(baseCritChance + critChanceModifier, 5, cap) / 100.0;
    }

    private static double calculateBlockChance(Combatant attacker, Combatant defender) {

        if (attacker.hasSkill(Skill.FOCUSED_ATTACK))
            return 0;

        return Math.clamp(defender.getSkill(Skill.BLOCK)
                        + defender.getSkill(Skill.DIMENSIONAL_BARRIER)
                        + defender.getSkill(Skill.DEFENSE_MASTER)
                        - attacker.getSkill(Skill.RAMPAGE_ATTACK),
                0, Skill.BLOCK.cap) / 100.0;
    }

    private static double calculateParryChance(Combatant attacker, Combatant defender) {
        if (attacker.getSkill(Skill.DIMENSIONAL_SLASH) > 0) return 0;
        double parryChance = defender.getSkill(Skill.PARRY)
                + defender.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DEFENSE_MASTER);

        parryChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        parryChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        parryChance = Math.clamp(parryChance, 0, 100);
        return parryChance / 100.0;
    }

    private static double calculateEvadeChance(Combatant attacker, Combatant defender) {
        if (!isRanged(attacker, defender))
            return 0;
        double evadeChance = defender.getSkill(Skill.EVADE)
                + defender.getSkill(Skill.DEFENSE_MASTER)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER);
        evadeChance -= attacker.getSkill(Skill.FLANK_ATTACK);
        evadeChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        evadeChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(evadeChance, 0, 100) / 100.0;
    }

    private static double avoidChance(Strike s, double critChance) {
        double lands = (1 - s.evadeChance) * (1 - s.tiny)
                * (critChance + (1 - critChance) * (1 - s.parryChance));
        return 1 - lands;
    }

    private static double calculateSlayMultiplier(Combatant self, Combatant defender) {
        double bonus = 0;
        for (Map.Entry<Trait, Integer> entry : self.getSkills().getSlays().entrySet()) {
            if (defender.hasTrait(entry.getKey())) bonus += entry.getValue();
        }
        bonus += defender.getRaces().size() * self.getSkills().getSlay(Race.ALL);
        if (bonus <= 0) return 1.0;

        double factor = Math.max(0, 100 - defender.getSkill(Skill.SLAYER_DEFENSE)
                - defender.getSkill(Skill.GODLY_PHYSIQUE)) / 100.0;
        return 1.0 + bonus * factor;
    }

    private static double dragonScaleFactor(Combatant self, Combatant opponent) {
        double s = self.getSkill(Skill.DRAGON_SCALE) / 100.0;
        if (opponent.getSkills().getSlay(Race.DRAGON) > 0) s *= 0.5;
        return s;
    }

    private static double baseDmgFormula(Combatant attacker, int opponentDef) {
        if (attacker.getCombatStats().getHp() <= 0) return 0;
        double numerator = (2 * attacker.getCombatStats().getAtk() + 5) * Math.sqrt(attacker.getCombatStats().getHp());
        double denominator = opponentDef + 1;
        double res = Math.max(1, numerator / denominator);
        double maxPowerAttack = attacker.isAttacker() ? Math.min(0.75, attacker.getSkill(Skill.MAX_POWER_ATTACK) / 100.0) : 0;
        if (maxPowerAttack > 0
        ) {
            numerator = (2 * attacker.getCombatStats().getAtk() + 5) * Math.sqrt(attacker.maxHp);
            double best = Math.max(1, numerator / denominator);
            double loss = best - res;
            res = Math.min(res + loss * maxPowerAttack, best);
        }
        return res;
    }

    private static double calculateDamageMultiplier(Combatant combatant) {
        double mult = 1.0;
        Set<Skill> mulSkills = combatant.isAttacker() ? Skill.ATTACKER_MUL_SKILLS : Skill.DEFENDER_MUL_SKILLS;
        for (Skill mulSkill : mulSkills)
            mult *= 1.0 + combatant.getSkill(mulSkill) / 100.0;
        mult *= 1.0 + MULTI_ATK_DMG_PER_LV * combatant.getSkill(Skill.MULTI_ATTACK);
        double fgBonus = combatant.getSkill(Skill.FINAL_GAMBIT) / 100.0;
        if (fgBonus > 0) {
            fgBonus += combatant.getSkill(Skill.ADDED_ATTACK) / 100.0;
            mult *= 1.0 + fgBonus;
        }
        if (combatant.hasSkill(Skill.FOCUSED_ATTACK)) {
            double factor = FOCUSED_ATK_BASE;
            if (combatant.getSkill(Skill.PIERCE_ATTACK) > 0 || combatant.getSkill(Skill.WIDE_ATTACK) > 0)
                factor = FOCUSED_ATK_PIERCE;
            if (combatant.getSkill(Skill.CROSS_ATTACK) > 0 || combatant.getSkill(Skill.ALL_ATTACK) > 0 || combatant.getSkill(Skill.LEGION_ATTACK) > 0)
                factor = FOCUSED_ATK_MAX;
            mult *= factor;
        }
        if (!combatant.isAttacker())
            mult *= 1 + combatant.getSkill(Skill.COUNTER_AMP);
        if (combatant.hasSkill(Skill.LEGION_ATTACK))
            mult *= 0.5;
        return mult;
    }

    private static double healingModifier(Combatant combatant) {
        return 1 - Math.max(combatant.getSkill(Skill.HARDY_PHYSIQUE), combatant.getSkill(Skill.GODLY_PHYSIQUE)) / 100.0;
    }

    private static void endTurnHeal(Combatant c, Combatant opponent,
                                    TimeOfDay time, double manualHeal) {
        if (!opponent.hasSkill(Skill.EVOLVE)) {
            double regression = c.getSkill(Skill.REGRESSION_HEAL) / 100.0;
            heal(c, (int) (regression * c.maxHp), regression);
        }
        heal(c, c.getSkill(Skill.SELF_HEAL) / 100.0);
        if (time == TimeOfDay.DAY) {
            heal(c, c.getSkill(Skill.DAY_REGEN) / 100.0);
        } else if (time == TimeOfDay.NIGHT) {
            heal(c, c.getSkill(Skill.NIGHT_REGEN) / 100.0);
        }
        heal(c, c.maxHp, manualHeal);
    }

    private static double calculateDefenderMitigation(Combatant self, Combatant opponent) {
        double ibMul = 1 - (Math.min(INTANGIBLE_BODY_REDUCTION_CAP, self.getSkill(Skill.INTANGIBLE_BODY))) / 100.0;
        if (opponent.getSkill(Skill.HEART_PIERCE) > 0)
            ibMul = Math.min(1, ibMul + HEART_PIERCE_REDUCTION / 100.0);
        double hardy = self.getSkill(Skill.HARDY_PHYSIQUE);
        if (opponent.getSkill(Skill.GIANT_SLAY) > 0 && !self.hasSkill(Skill.GODLY_PHYSIQUE))
            hardy = Math.max(0, hardy - GIANT_SLAY_PHYSIQUE_REDUCE);
        double physMul = (100.0 - Math.max(hardy, self.getSkill(Skill.GODLY_PHYSIQUE))) / 100.0;
        double tinyMul = physMul < 1 ? 1 : 1 + self.getSkill(Skill.TINY_PHYSIQUE) / 100.0;
        double regressMul = (100.0 - self.getSkill(Skill.REGRESSION_HEAL)) / 100.0;
        double maxPowerAttackMul = 1;
        double counterResistMul = 1;
        if (self.isAttacker()) {
            maxPowerAttackMul += self.getSkill(Skill.MAX_POWER_ATTACK) / 100.0;
            counterResistMul -= self.getSkill(Skill.COUNTER_RESIST) / 100.0;
        }

        double dOMul = (self.hasSkill(Skill.DEFENSE_ONLY)
                && !isTaunted(self, opponent))
                ? DEFENSE_ONLY_MODIFIER : 1.0;
        return ibMul * physMul * dOMul * tinyMul * maxPowerAttackMul * counterResistMul * regressMul;
    }

    private static boolean hasResistAilment(Combatant combatant) {
        return combatant.hasSkill(Skill.RESIST_AILMENT) || combatant.hasTrait(Race.SUPREME) || combatant.hasSkill(Skill.GODLY_PHYSIQUE);
    }

    private static int vamp(double dealt, Combatant self, Combatant opponent) {
        if (dealt <= 0 || self.getCombatStats().getHp() <= 0 || opponent.hasTrait(Race.UNDEAD) || opponent.hasTrait(Race.MECHANICAL) || hasResistAilment(opponent))
            return 0;
        if (!self.isAttacker() && !self.hasSkill(Skill.COUNTER_AILMENT))
            return 0;
        int hp = self.getCombatStats().getHp();
        return (int) (hp * self.getSkill(Skill.VAMPIRIC_ATTACK) / 100.0);
    }

    private static void heal(Combatant c, int maxHP, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        if (hp > maxHP) {
            return;
        }
        c.getCombatStats().setHp(Math.min(maxHP, hp + (int) (c.maxHp * fraction * healingModifier(c))));
    }

    private static void heal(Combatant c, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        c.getCombatStats().setHp(Math.min(c.maxHp, hp + (int) (hp * fraction * healingModifier(c))));
    }

    private static Strike buildAttackProfile(Combatant attacker, Combatant defender) {
        double modHS = (100.0 - attacker.getSkill(Skill.HELMET_SPLIT)) / 100.0; // HS and DS only work on attacker
        double modDSl = Math.min(100, 100.0 - attacker.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER)) / 100.0;
        double nonCritMul = calculateDamageMultiplier(attacker)
                * calculateDefenderMitigation(defender, attacker)
                * calculateSlayMultiplier(attacker, defender)
                * (1 + attacker.getUnitClass().getBonus(defender.getUnitClass()));

        return toStrike(attacker, defender, modHS * modDSl, nonCritMul);
    }


    private static Strike buildCounterProfile(Combatant defender, Combatant attacker) {

        double nonCritMul = calculateDamageMultiplier(defender)
                * calculateDefenderMitigation(attacker, defender)
                * calculateSlayMultiplier(defender, attacker)
                * (1 + defender.getUnitClass().getBonus(attacker.getUnitClass()))
                / COUNTER_ATTACK_REDUCTION_MODIFIER;

        return toStrike(defender, attacker, 1, nonCritMul);
    }

    private static Strike toStrike(Combatant striker, Combatant target, double nonCritDefModifier, double nonCritMul) {
        double critChanceModifier = calculateCritChanceModifier(striker, target);
        int lethal = striker.getSkill(Skill.LETHAL_CRITICAL);
        double critDefModifier = lethal > 0 ? nonCritDefModifier * LETHAL_CRIT_DEF_MODIFIER : nonCritDefModifier;
        double effectiveLethal = Math.max(0, lethal - target.getSkill(Skill.LETHAL_RESIST));
        double critMul = BASE_CRIT_DMG * (1.0 + effectiveLethal / 100.0);

        return new Strike(target.getSkill(Skill.TINY_PHYSIQUE) / 100.0,
                calculateEvadeChance(striker, target),
                calculateParryChance(striker, target),
                calculateBlockChance(striker, target),
                critChanceModifier, nonCritDefModifier, critDefModifier,
                nonCritMul, critMul);
    }
    // ── Main Calculation ──────────────────────────────────────────────────────

    private static int hit(Combatant striker, Combatant target, Strike strike,
                           double critChance, RandomGenerator rng) {
        if (!striker.isAttacker() && isRanged(target, striker)) return 0;
        if (rng.nextDouble() < strike.evadeChance) return 0;
        if (rng.nextDouble() < strike.tiny) return 0;
        double blockModifier = rng.nextDouble() < strike.blockChance ? BLOCK_DMG_MODIFIER : 1;
        boolean critted = rng.nextDouble() < critChance;
        if (critted)
            return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defCritModifier()))
                    * strike.critMul() * strike.nonCritMul() * blockModifier);
        if (rng.nextDouble() < strike.parryChance) return 0;
        return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defNonCritModifier()))
                * strike.nonCritMul() * blockModifier);
    }

    /**
     * The defender first, followed by reusable copies for splash attacks.
     */
    private static List<Combatant> createTargetPool(Combatant defender) {
        List<Combatant> pool = new ArrayList<>(MAX_TARGETS);
        pool.add(defender);
        while (pool.size() < MAX_TARGETS) {
            pool.add(new Combatant(defender));
        }
        return pool;
    }

    private static boolean getsThrough(Combatant defender, boolean bypass, Skill... nulls) {
        return bypass || Arrays.stream(nulls).noneMatch(defender::hasSkill);
    }

    private static List<Combatant> spawnTargets(Combatant attacker, List<Combatant> pool,
                                                RandomGenerator rng) {
        if (attacker.hasSkill(Skill.FOCUSED_ATTACK)) return pool.subList(0, 1);

        Combatant defender = pool.getFirst();
        boolean bypass = rng.nextDouble() < attacker.getSkill(Skill.NULL_DEVOUR) / 100.0;
        boolean cross = attacker.hasSkill(Skill.CROSS_ATTACK);
        int count = 1;

        if ((cross || attacker.hasSkill(Skill.PIERCE_ATTACK))
                && getsThrough(defender, bypass, Skill.PIERCE_NULL, Skill.CROSS_NULL, Skill.SURROUND_NULL)) {
            count += 1;
        }
        if ((cross || attacker.hasSkill(Skill.WIDE_ATTACK))
                && getsThrough(defender, bypass, Skill.WIDE_NULL, Skill.CROSS_NULL, Skill.SURROUND_NULL)) {
            count += 2;
        }
        if (attacker.hasSkill(Skill.ALL_ATTACK)
                && getsThrough(defender, bypass, Skill.ALL_NULL, Skill.SURROUND_NULL)) {
            count = MAX_TARGETS;
        }
        if (attacker.hasSkill(Skill.LEGION_ATTACK)
                && getsThrough(defender, bypass, Skill.SURROUND_NULL)) {
            count = MAX_TARGETS;
        }
        return pool.subList(0, count);
    }

    public static DamageResult dmgCal(@NotNull Unit attackerUnit, @NotNull Unit defenderUnit,
                                      @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      int numberOfTurns, int attackerHealPct, int defenderHealPct) {
        Objects.requireNonNull(attackerUnit);
        Objects.requireNonNull(defenderUnit);
        Objects.requireNonNull(moonCycle);
        Objects.requireNonNull(timeOfDay);
        SimResult r = simulate(attackerUnit, defenderUnit, timeOfDay, moonCycle,
                numberOfTurns, attackerHealPct, defenderHealPct, TRIALS, System.nanoTime());
        return new DamageResult(100.0 - r.avgAvoidPercent(), r.avgCritPercent(),
                r.meanDealt(), r.meanTaken());
    }

    private static Trial runTrial(Combatant attacker, List<Combatant> pool,
                                  Snapshot a0, Snapshot d0,
                                  Strike attack, Strike counter, double totalHits,
                                  double atkDragonScale, double defDragonScale,
                                  int turns, TimeOfDay timeOfDay, double attackerHeal, double defenderHeal, RandomGenerator rng) {
        a0.restore(attacker);
        List<Combatant> enemies = spawnTargets(attacker, pool, rng);
        enemies.forEach(d0::restore);
        Combatant defender = enemies.getFirst();
        int wildFangProcs = 0, kills = 0, swings = 0;
        double dealtSum = 0, takenSum = 0, critSum = 0, avoidSum = 0;
        boolean dead = false;
        for (int i = 0; i < turns; i++) {
            double left = totalHits;
            while (left > 0) {
                if (rng.nextDouble() > left) break;
                left--;
                double aCrit = calculateCritChance(attacker.hasSkill(Skill.CRITICAL_BOOST),
                        calculateBaseCritChance(attacker, defender), attack.critChanceModifier);
                double dCrit = calculateCritChance(defender.hasSkill(Skill.CRITICAL_BOOST),
                        calculateBaseCritChance(defender, attacker), counter.critChanceModifier);
                critSum += aCrit;
                avoidSum += avoidChance(attack, aCrit);
                swings++;
                int newWildFangProcs = wildFangProcs;
                for (int j = 0; j < enemies.size(); j++) {
                    int rawDealt = hit(attacker, enemies.get(j), attack, aCrit, rng);
                    if (j != 0) rawDealt /= 2;

                    int rawTaken = j == 0 ? hit(enemies.get(j), attacker, counter, dCrit, rng) : 0;
                    int dealt = rawDealt < rawTaken * defDragonScale ? 0 : rawDealt;
                    int taken = rawTaken < rawDealt * atkDragonScale ? 0 : rawTaken;
                    int attackerVamp = 0, enemyVamp;
                    if (j == 0 || attacker.hasSkill(Skill.MULTI_AILMENT))
                        attackerVamp += vamp(dealt, attacker, enemies.get(j));
                    enemyVamp = vamp(taken, enemies.get(j), attacker);
                    enemies.get(j).getCombatStats().setHp(enemies.get(j).getCombatStats().getHp() - dealt + enemyVamp);
                    if (enemies.get(j).getCombatStats().getHp() <= 0) {
                        enemies.get(j).getCombatStats().setHp(enemies.get(j).maxHp);
                        kills++;
                        if (newWildFangProcs < 6) {
                            newWildFangProcs++;
                        }
                    }

                    attacker.getCombatStats().setHp(attacker.getCombatStats().getHp() - taken + attackerVamp);
                    dealtSum += dealt - enemyVamp;
                    takenSum += taken - attackerVamp;
                    if (attacker.getCombatStats().getHp() <= 0) {
                        dead = true;
                        break;
                    }
                }
                if (dead) break;
                for (int j = wildFangProcs; j < newWildFangProcs; j++) {
                    attacker.getCombatStats().ex(attacker.getSkill(Skill.WILD_FANG) / 100.0);
                }
                wildFangProcs = newWildFangProcs;
            }
            if (dead) break;
            endTurnHeal(attacker, defender, timeOfDay, attackerHeal);
            for (Combatant enemy : enemies) {
                endTurnHeal(enemy, attacker, timeOfDay, defenderHeal);
                enemy.getCombatStats().ex(enemy.getSkill(Skill.EVOLVE) / 100.0);
            }
            attacker.getCombatStats().ex(attacker.getSkill(Skill.EVOLVE) / 100.0);
        }
        return new Trial(dealtSum, takenSum, critSum, avoidSum, swings, kills, dead);
    }

    public static SimResult simulate(Unit attackerUnit, Unit defenderUnit, TimeOfDay timeOfDay,
                                     MoonCycle moonCycle, int turns,
                                     int attackerHealPct, int defenderHealPct, int trials, long seed) {
        Combatant attacker = new Combatant(attackerUnit, true);
        Combatant defender = new Combatant(defenderUnit, false);
        if (attacker.hasSkill(Skill.DEFENSE_ONLY) && !isRanged(attacker, defender) && !isTaunted(attacker, defender))
            return new SimResult(trials, 0, 0, 0, 0, 0, 0, 0, 0, 0, 100);

        // deterministic setup, done once
        buildStats(attacker, defender, timeOfDay, moonCycle);
        buildStats(defender, attacker, timeOfDay, moonCycle);
        Strike attack = buildAttackProfile(attacker, defender);
        Strike counter = buildCounterProfile(defender, attacker);
        double totalHits = 1 + attacker.getSkill(Skill.ADDED_ATTACK) / 100.0
                + Math.max(0, attacker.getSkill(Skill.LEGION_ATTACK) - 1);
        double atkDS = dragonScaleFactor(attacker, defender);
        double defDS = dragonScaleFactor(defender, attacker);
        Snapshot a0 = Snapshot.of(attacker), d0 = Snapshot.of(defender);
        List<Combatant> pool = createTargetPool(defender);
        RandomGenerator rng = new java.util.SplittableRandom(seed);
        double[] dealt = new double[trials];
        double taken = 0, crit = 0, avoid = 0, kills = 0;
        long swings = 0;
        int deaths = 0;

        for (int t = 0; t < trials; t++) {
            Trial r = runTrial(attacker, pool, a0, d0, attack, counter, totalHits,
                    atkDS, defDS, turns, timeOfDay, attackerHealPct / 100.0, defenderHealPct / 100.0, rng);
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

    private record Strike(double tiny, double evadeChance, double parryChance, double blockChance,
                          double critChanceModifier, double defNonCritModifier, double defCritModifier,
                          double nonCritMul, double critMul) {
    }

    private record Snapshot(UnitStats unitStats) {
        static Snapshot of(Combatant c) {
            return new Snapshot(c.getCombatStats().toUnitStats());
        }

        void restore(Combatant c) {
            c.getCombatStats().set(unitStats);
        }
    }

    private record Trial(double dealt, double taken, double critSum, double avoidSum,
                         int swings, int kills, boolean attackerDied) {
    }

    public record SimResult(int trials, double meanDealt, double sdDealt,
                            double p5Dealt, double medianDealt, double p95Dealt,
                            double meanTaken, double attackerDeathRate, double meanKills,
                            double avgCritPercent, double avgAvoidPercent) {
    }
}