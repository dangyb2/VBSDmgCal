package vbsdmgcal.combat;

import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;

import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

import static vbsdmgcal.combat.Dice.roll;

/**
 * Chances, multipliers and resolution of a single strike.
 */
final class Strikes {
    private static final double COUNTER_ATTACK_REDUCTION_MODIFIER = 3;
    private static final double BASE_CRIT_DMG = 1.5;
    private static final double LETHAL_CRIT_DEF_MODIFIER = 0.75;
    private static final double INTANGIBLE_BODY_REDUCTION_CAP = 60.0;
    private static final double DEFENSE_ONLY_MODIFIER = 0.5;
    private static final double MULTI_ATK_DMG_PER_LV = 0.35;
    private static final int MULTI_ATK_REDUCTION_PER_LVL = 5;
    private static final double HEART_PIERCE_REDUCTION = 25.0;
    private static final double BLOCK_DMG_MODIFIER = 0.25;
    private static final double GIANT_SLAY_PHYSIQUE_REDUCE = 10.0;
    private static final double FOCUSED_ATK_BASE = 1.5;
    private static final double FOCUSED_ATK_PIERCE = 2.0;
    private static final double FOCUSED_ATK_MAX = 2.5;
    static final int MISS = -1;

    static Strike buildAttackProfile(Combatant attacker, Combatant defender, TimeOfDay timeOfDay) {
        double modHS = (100.0 - attacker.getSkill(Skill.HELMET_SPLIT)) / 100.0; // HS and DS only work on attacker
        double modDSl = Math.min(100, 100.0 - attacker.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER)) / 100.0;
        double nonCritMul = calculateDamageMultiplier(attacker)
                * calculateDefenderMitigation(defender, attacker)
                * calculateSlayMultiplier(attacker, defender)
                * (1 + attacker.getUnitClass().getBonus(defender.getUnitClass()));

        return toStrike(attacker, defender, modHS * modDSl, nonCritMul, timeOfDay);
    }

    static Strike buildCounterProfile(Combatant defender, Combatant attacker, TimeOfDay timeOfDay) {

        double nonCritMul = calculateDamageMultiplier(defender)
                * calculateDefenderMitigation(attacker, defender)
                * calculateSlayMultiplier(defender, attacker)
                * (1 + defender.getUnitClass().getBonus(attacker.getUnitClass()))
                / COUNTER_ATTACK_REDUCTION_MODIFIER;

        return toStrike(defender, attacker, 1, nonCritMul, timeOfDay);
    }

    static Strike toStrike(Combatant striker, Combatant target, double nonCritDefModifier, double nonCritMul, TimeOfDay timeOfDay) {
        int critChanceModifier = calculateCritChanceModifier(striker, target);
        int lethal = striker.getSkill(Skill.LETHAL_CRITICAL);
        double critDefModifier = lethal > 0 ? nonCritDefModifier * LETHAL_CRIT_DEF_MODIFIER : nonCritDefModifier;
        double effectiveLethal = Math.max(0, lethal - target.getSkill(Skill.LETHAL_RESIST));
        double critMul = BASE_CRIT_DMG * (1.0 + effectiveLethal / 100.0);

        return new Strike(target.getSkill(Skill.TINY_PHYSIQUE),
                calculateEvadeChance(striker, target,timeOfDay),
                calculateParryChance(striker, target),
                calculateBlockChance(striker, target),
                critChanceModifier, nonCritDefModifier, critDefModifier,
                nonCritMul, critMul);
    }

    /**
     * Side information about the strike that {@link #hit} resolved last with this object.
     */
    static final class HitFlags {
        /**
         * The strike never happened (a ranged attacker can't be countered).
         */
        boolean noStrike;
        boolean evaded;
        boolean blocked;

        void reset() {
            noStrike = evaded = blocked = false;
        }

        boolean stopsAilments() {
            return noStrike || evaded || blocked;
        }
    }

    static int hit(Combatant striker, Combatant target, Strike strike,
                   int critChance, boolean targetCanAct, TimeOfDay timeOfDay, RandomGenerator rng, HitFlags flags) {
        flags.reset();

        if (!striker.isAttacker() && isRanged(target, striker, timeOfDay)) {
            flags.noStrike = true;
            return MISS;
        }
        flags.blocked = roll(rng, strike.blockChance());
        if (targetCanAct && roll(rng, strike.evadeChance())) {
            flags.evaded = true;
            return MISS;
        }
        if (roll(rng, strike.tiny())) return MISS;
        double blockModifier = flags.blocked ? BLOCK_DMG_MODIFIER : 1;
        boolean critted = roll(rng, critChance);
        if (critted)
            return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defCritModifier()))
                    * strike.critMul() * strike.nonCritMul() * blockModifier);
        if (roll(rng, strike.parryChance())) return MISS;
        return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defNonCritModifier()))
                * strike.nonCritMul() * blockModifier);
    }

    static boolean isRanged(Combatant self, Combatant opponent, TimeOfDay timeOfDay) {
        if (self.hasSkill(Skill.DIMENSIONAL_SLASH))
            return true;
        if (self.hasSkill(Skill.RANGED_ATTACK)) {
            if (opponent.shared(Skill.RANGED_NULL) == 0)
                return true;
            return !self.isDebuffedByTime(timeOfDay);
        }
        return false;
    }

    static boolean isTaunted(Combatant self, Combatant opponent) {
        return opponent.hasSkill(Skill.TAUNT) && !self.hasSkill(Skill.MENTAL_BLOCK);
    }

    static int calculateBaseCritChance(Combatant attacker, Combatant defender) {
        return (int) (3.0 * Math.max(0, Math.sqrt(attacker.getCombatStats().getSpd()) - Math.sqrt(defender.getCombatStats().getSpd())) + 5.0);
    }

    static int calculateCritChance(boolean hasCriticalBoost, int baseCritChance, int critChanceModifier) {
        int cap = hasCriticalBoost ? 75 : 50;
        return Math.clamp(baseCritChance + critChanceModifier, 5, cap);
    }

    static int calculateCritChanceModifier(Combatant attacker, Combatant defender) {
        int ib = defender.getSkill(Skill.INTANGIBLE_BODY);
        if (attacker.getSkill(Skill.HEART_PIERCE) > 0)
            ib = Math.max(0, ib - (int) HEART_PIERCE_REDUCTION);
        return attacker.getSkill(Skill.CRITICAL_BOOST) - defender.getSkill(Skill.CRITICAL_RESIST) - ib;

    }

    static int calculateBlockChance(Combatant attacker, Combatant defender) {

        if (attacker.hasSkill(Skill.FOCUSED_ATTACK))
            return 0;

        return Math.clamp(defender.getSkill(Skill.BLOCK)
                        + defender.getSkill(Skill.DIMENSIONAL_BARRIER)
                        + defender.getSkill(Skill.DEFENSE_MASTER)
                        - attacker.getSkill(Skill.RAMPAGE_ATTACK),
                0, Skill.BLOCK.cap);
    }

    static int calculateParryChance(Combatant attacker, Combatant defender) {
        if (attacker.getSkill(Skill.DIMENSIONAL_SLASH) > 0) return 0;
        int parryChance = defender.getSkill(Skill.PARRY)
                + defender.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DEFENSE_MASTER);

        parryChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        parryChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(parryChance, 0, 100);
    }

    static int calculateEvadeChance(Combatant attacker, Combatant defender, TimeOfDay timeOfDay) {
        if (!isRanged(attacker, defender, timeOfDay))
            return 0;
        int evadeChance = defender.getSkill(Skill.EVADE)
                + defender.getSkill(Skill.DEFENSE_MASTER)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER);
        evadeChance -= attacker.getSkill(Skill.FLANK_ATTACK);
        evadeChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        evadeChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(evadeChance, 0, 100);
    }

    static int multiAttackAvoidancePenalty(SkillLoadOut loadOut) {
        int value = loadOut.getEffectiveNormalSkill(Skill.MULTI_ATTACK);
        if (value == 0) {
            return 0;
        }
        return (value + 1) * MULTI_ATK_REDUCTION_PER_LVL;
    }

    /**
     * Probability (0 to 1) that a strike does not land, for the avoid-chance readout.
     */
    static double avoidChance(Strike s, int critPercent, boolean targetCanAct) {
        double crit = critPercent / 100.0;
        double evade = targetCanAct ? s.evadeChance() / 100.0 : 0;
        double lands = (1 - evade) * (1 - s.tiny() / 100.0)
                * (crit + (1 - crit) * (1 - s.parryChance() / 100.0));
        return 1 - lands;
    }

    static double baseDmgFormula(Combatant attacker, int opponentDef) {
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

    static double calculateDamageMultiplier(Combatant combatant) {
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

    static double calculateDefenderMitigation(Combatant self, Combatant opponent) {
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

    static double calculateSlayMultiplier(Combatant self, Combatant defender) {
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

    static double dragonScaleFactor(Combatant self, Combatant opponent) {
        double s = self.getSkill(Skill.DRAGON_SCALE) / 100.0;
        if (opponent.getSkills().getSlay(Race.DRAGON) > 0) s *= 0.5;
        return s;
    }
}
