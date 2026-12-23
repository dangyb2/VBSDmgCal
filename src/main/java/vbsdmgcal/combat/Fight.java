package vbsdmgcal.combat;


import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.MutableUnitStats;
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
    private static final int MAX_WILD_FANG_PROCS = 6;
    // Forced Ailment chance formula
    private static final double FORCED_SUPREME_PENALTY = 15.0;
    private static final double FORCED_ABSOLUTE_CURE_PENALTY_PER_LEVEL = 10.0;
    private static final double FORCED_RESIST_AILMENT_PENALTY = 10.0;
    private static final int FORCED_LEVEL_DIFF_CAP = 30;
    /**
     * Returned by {@link #hit} when the strike did not connect (evaded, parried, tiny dodge, out of range).
     */
    private static final int MISS = -1;

    /**
     * Rolls a whole-percent chance; the game works in integer percents. 0 never succeeds, 100 always does.
     */
    private static boolean roll(RandomGenerator rng, int percent) {
        if (percent <= 0) return false;
        if (percent >= 100) return true;
        return rng.nextInt(100) < percent;
    }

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

    /**
     * @param dispelled when true, builds the stats the unit has once Dispel Attack has stripped everything
     *                  it gained from its own skills. Penalties from the opponent, moon cycle and the
     *                  night penalty still apply.
     */
    private static void buildStats(Combatant self, Combatant opponent, TimeOfDay timeOfDay, MoonCycle moonCycle,
                                   boolean dispelled) {
        int bonus;
        if (!dispelled) {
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
        }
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
                && !self.hasSkill(Skill.PURE_BLOOD) && !self.hasSkill(Skill.BRAVEHEART) && !self.hasSkill(Skill.MENTAL_BLOCK)) {
            bonus = (int) (opponent.getSkill(Skill.CURSED_ONES) / -2.0);
            self.getCombatStats().add(bonus, bonus, bonus);
        }

        if (!dispelled) {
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
        }

        double modifier = 1 + self.getMoonCycleModifier(moonCycle);
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier),
                (int) (self.getCombatStats().getSpd() * modifier));
        if (timeOfDay == TimeOfDay.NONE) return;
        double sunWorship = dispelled ? 0 : self.getSkill(Skill.SUN_WORSHIP) / 100.0;
        double nocturnal = dispelled ? 0 : self.getSkill(Skill.NOCTURNAL) / 100.0;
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

    private static int calculateBaseCritChance(Combatant attacker, Combatant defender) {
        return (int) (3.0 * Math.max(0, Math.sqrt(attacker.getCombatStats().getSpd()) - Math.sqrt(defender.getCombatStats().getSpd())) + 5.0);
    }

    private static int calculateCritChanceModifier(Combatant attacker, Combatant defender) {
        int ib = defender.getSkill(Skill.INTANGIBLE_BODY);
        if (attacker.getSkill(Skill.HEART_PIERCE) > 0)
            ib = Math.max(0, ib - (int) HEART_PIERCE_REDUCTION);
        return attacker.getSkill(Skill.CRITICAL_BOOST) - defender.getSkill(Skill.CRITICAL_RESIST) - ib;

    }

    private static int calculateCritChance(boolean hasCriticalBoost, int baseCritChance, int critChanceModifier) {
        int cap = hasCriticalBoost ? 75 : 50;
        return Math.clamp(baseCritChance + critChanceModifier, 5, cap);
    }

    private static int calculateBlockChance(Combatant attacker, Combatant defender) {

        if (attacker.hasSkill(Skill.FOCUSED_ATTACK))
            return 0;

        return Math.clamp(defender.getSkill(Skill.BLOCK)
                        + defender.getSkill(Skill.DIMENSIONAL_BARRIER)
                        + defender.getSkill(Skill.DEFENSE_MASTER)
                        - attacker.getSkill(Skill.RAMPAGE_ATTACK),
                0, Skill.BLOCK.cap);
    }

    private static int calculateParryChance(Combatant attacker, Combatant defender) {
        if (attacker.getSkill(Skill.DIMENSIONAL_SLASH) > 0) return 0;
        int parryChance = defender.getSkill(Skill.PARRY)
                + defender.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DEFENSE_MASTER);

        parryChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        parryChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(parryChance, 0, 100);
    }

    private static int calculateEvadeChance(Combatant attacker, Combatant defender) {
        if (!isRanged(attacker, defender))
            return 0;
        int evadeChance = defender.getSkill(Skill.EVADE)
                + defender.getSkill(Skill.DEFENSE_MASTER)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER);
        evadeChance -= attacker.getSkill(Skill.FLANK_ATTACK);
        evadeChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        evadeChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(evadeChance, 0, 100);
    }

    /**
     * Probability (0 to 1) that a strike does not land, for the avoid-chance readout.
     */
    private static double avoidChance(Strike s, int critPercent, boolean targetCanAct) {
        double crit = critPercent / 100.0;
        double evade = targetCanAct ? s.evadeChance / 100.0 : 0;
        double lands = (1 - evade) * (1 - s.tiny / 100.0)
                * (crit + (1 - crit) * (1 - s.parryChance / 100.0));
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
        if (!c.getAilments().canHeal()) return; // cursed or sealed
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

    private static int vamp(double dealt, Combatant self, Combatant opponent) {
        if (dealt <= 0 || self.getCombatStats().getHp() <= 0
                || !self.getAilments().canHeal()
                || opponent.isImmuneTo(Skill.VAMPIRIC_ATTACK))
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


    /**
     * Whether the unit can attack, counter or evade right now. Block, parry and tiny physique don't
     * depend on this. A frozen unit rolls once per round.
     */
    private static boolean canAct(Combatant c, RandomGenerator rng) {
        Ailments state = c.getAilments();
        if (state.isParalyzed()) {
            state.loseTurnToParalysis();
            return false;
        }
        if (state.isCharmed()) return false;
        if (!state.isFrozen()) return true;
        if (state.freezeStall() == null) state.setFreezeStall(roll(rng, Ailments.FREEZE_STALL_PERCENT));
        return !state.freezeStall();
    }

    /**
     * Applies the ailments that can stop a unit from acting. They go on before the target's counter.
     *
     * @return true if Charm 2 should also seal the target; the caller seals after the other ailments.
     */
    private static boolean inflictControl(Combatant source, Combatant target, int damageDealt,
                                          RandomGenerator rng) {
        Ailments state = target.getAilments();

        int paralysis = source.getSkill(Skill.PARALYSIS_ATTACK) + source.getSkill(Skill.RAINBOW_VENOM);
        if (paralysis > 0 && breaksThrough(source, target, Skill.PARALYSIS_ATTACK, rng)) {
            state.addParalysis(paralysis);
        }

        if (roll(rng, source.getSkill(Skill.FREEZING_ATTACK))
                && breaksThrough(source, target, Skill.FREEZING_ATTACK, rng)) {
            state.freeze();
        }

        int charm = source.getSkill(Skill.CHARM_ATTACK);
        if (charm <= 0 || damageDealt <= 0) return false;
        if (source.isOppositeGender(target)) {
            if (target.isImmuneTo(Skill.CHARM_ATTACK)) return false;
            state.charm();
            return charm >= 2;
        }
        // Wrong gender: one paralysis stack, which ignores race immunity, Paralysis Cure and Absolute Cure.
        boolean resisted = target.getSkill(Skill.RESIST_AILMENT) > 0 || target.getSkill(Skill.GODLY_PHYSIQUE) > 0;
        if (!resisted) {
            state.addParalysis(1);
        }
        return false;
    }

    private static void inflictAilments(Combatant source, Combatant target, int damageDealt,
                                        RandomGenerator rng) {
        Ailments state = target.getAilments();
        int rainbow = source.getSkill(Skill.RAINBOW_VENOM);

        int poison = source.getSkill(Skill.POISON_ATTACK) + rainbow;
        if (poison > 0 && breaksThrough(source, target, Skill.POISON_ATTACK, rng)) {
            state.addPoison(poison);
        }

        if ((source.hasSkill(Skill.CURSE_ATTACK) || rainbow > 0) && !state.isCursed()
                && breaksThrough(source, target, Skill.CURSE_ATTACK, rng)) {
            applyCurse(target);
        }

        if (source.hasSkill(Skill.DISPEL_ATTACK) && !state.isDispelled()
                && breaksThrough(source, target, Skill.DISPEL_ATTACK, rng)) {
            applyDispel(target);
        }

        int atkDown = source.getSkill(Skill.DEBUFF_ATTACK) + rainbow;
        int defDown = source.getSkill(Skill.DEBUFF_DEFENSE) + rainbow;
        int spdDown = source.getSkill(Skill.DEBUFF_SPEED) + rainbow;
        applyDebuff(target,
                atkDown > 0 && breaksThrough(source, target, Skill.DEBUFF_ATTACK, rng) ? atkDown : 0,
                defDown > 0 && breaksThrough(source, target, Skill.DEBUFF_DEFENSE, rng) ? defDown : 0,
                spdDown > 0 && breaksThrough(source, target, Skill.DEBUFF_SPEED, rng) ? spdDown : 0);

        // Last, so every other effect of this hit is judged against the pre-seal Absolute Cure level.
        if (damageDealt > 0 && source.hasSkill(Skill.SEALING_ATTACK) && !target.isImmuneTo(Skill.SEALING_ATTACK)) {
            state.seal();
        }
    }

    private static boolean breaksThrough(Combatant source, Combatant target, Skill ailment, RandomGenerator rng) {
        if (!target.isImmuneTo(ailment)) return true;
        return roll(rng, forcedAilmentChance(source, target));
    }

    private static int forcedAilmentChance(Combatant source, Combatant target) {
        int value = source.getSkill(Skill.FORCED_AILMENT);
        if (value <= 0) return 0;

        double chance = value;
        chance += Math.sqrt(Math.max(0, source.getCombatStats().getSpd() - target.getCombatStats().getSpd()));
        if (target.hasTrait(Race.SUPREME)) chance -= FORCED_SUPREME_PENALTY;
        chance -= FORCED_ABSOLUTE_CURE_PENALTY_PER_LEVEL * target.getSkill(Skill.ABSOLUTE_CURE);
        if (target.getSkill(Skill.RESIST_AILMENT) > 0) chance -= FORCED_RESIST_AILMENT_PENALTY;
        chance += Math.clamp(source.getLevel() - target.getLevel(), -FORCED_LEVEL_DIFF_CAP, FORCED_LEVEL_DIFF_CAP);
        chance *= source.forcedAilmentMoonCorrection(target);
        return (int) Math.clamp(chance, 0, 100);
    }

    private static void applyCurse(Combatant target) {
        if (!target.getAilments().curse()) return;
        scaleStats(target.getCombatStats());
    }

    private static void scaleStats(MutableUnitStats stats) {
        stats.set((int) (stats.getAtk() * Ailments.CURSE_STAT_MULTIPLIER),
                (int) (stats.getDef() * Ailments.CURSE_STAT_MULTIPLIER),
                (int) (stats.getSpd() * Ailments.CURSE_STAT_MULTIPLIER));
    }

    private static void applyDebuff(Combatant target, int atk, int def, int spd) {
        if (atk <= 0 && def <= 0 && spd <= 0) return;
        target.getAilments().addDebuff(Math.max(0, atk), Math.max(0, def), Math.max(0, spd));
        target.getCombatStats().add(-Math.max(0, atk), -Math.max(0, def), -Math.max(0, spd));
    }

    /**
     * Strips skill-gained stats: resets atk/def/spd to the precomputed dispelled baseline,
     * then re-applies the curse and debuffs already on the unit. HP is untouched.
     */
    private static void applyDispel(Combatant target) {
        Ailments state = target.getAilments();
        if (!state.dispel()) return;
        UnitStats base = state.dispelledStats();
        MutableUnitStats stats = target.getCombatStats();
        stats.set(base.atk(), base.def(), base.spd());
        if (state.isCursed()) scaleStats(stats);
        stats.add(-state.atkDebuff(), -state.defDebuff(), -state.spdDebuff());
    }

    /**
     * Evolve and Wild Fang are skill gains, so a dispelled unit no longer gets them.
     */
    private static void gainStatsFromSkill(Combatant c, Skill skill) {
        if (c.getAilments().isDispelled()) return;
        c.getCombatStats().ex(c.getSkill(skill) / 100.0);
    }

    private static int poisonDamage(Combatant c) {
        int poison = c.getAilments().poison();
        if (poison <= 0) return 0;
        int hp = c.getCombatStats().getHp();
        return Math.min(hp, (int) (hp * poison / 100.0));
    }

    private static int freezeDamage(Combatant c) {
        if (!c.getAilments().isFrozen()) return 0;
        return (int) (c.getCombatStats().getHp() * Ailments.FREEZE_HP_DAMAGE);
    }

    private static int applyDamageAndLifesteal(Combatant c, int damage, int lifesteal) {
        int afterDamage = c.getCombatStats().getHp() - damage;
        int healed = Math.max(0, Math.min(lifesteal, c.maxHp - afterDamage));
        c.getCombatStats().setHp(afterDamage + healed);
        return healed;
    }

    private static int endOfRound(Combatant c, Combatant opponent, TimeOfDay time, double manualHeal) {
        MutableUnitStats stats = c.getCombatStats();
        int hpBefore = stats.getHp();
        int damage = poisonDamage(c) + freezeDamage(c);
        endTurnHeal(c, opponent, time, manualHeal);
        int healed = stats.getHp() - hpBefore;
        if (damage > 0) {
            stats.setHp(stats.getHp() - damage);
        }
        c.getAilments().endRound();
        return damage - healed;
    }

    // ── Strike profiles ───────────────────────────────────────────────────────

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
        int critChanceModifier = calculateCritChanceModifier(striker, target);
        int lethal = striker.getSkill(Skill.LETHAL_CRITICAL);
        double critDefModifier = lethal > 0 ? nonCritDefModifier * LETHAL_CRIT_DEF_MODIFIER : nonCritDefModifier;
        double effectiveLethal = Math.max(0, lethal - target.getSkill(Skill.LETHAL_RESIST));
        double critMul = BASE_CRIT_DMG * (1.0 + effectiveLethal / 100.0);

        return new Strike(target.getSkill(Skill.TINY_PHYSIQUE),
                calculateEvadeChance(striker, target),
                calculateParryChance(striker, target),
                calculateBlockChance(striker, target),
                critChanceModifier, nonCritDefModifier, critDefModifier,
                nonCritMul, critMul);
    }
    // ── Main Calculation ──────────────────────────────────────────────────────

    /**
     * Side information about the strike that {@link #hit} resolved last with this object.
     */
    private static final class HitFlags {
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

    private static int hit(Combatant striker, Combatant target, Strike strike,
                           int critChance, boolean targetCanAct, RandomGenerator rng, HitFlags flags) {
        flags.reset();

        if (!striker.isAttacker() && isRanged(target, striker)) {
            flags.noStrike = true;
            return MISS;
        }
        flags.blocked = roll(rng, strike.blockChance);
        if (targetCanAct && roll(rng, strike.evadeChance)) {
            flags.evaded = true;
            return MISS;
        }
        if (roll(rng, strike.tiny)) return MISS;
        double blockModifier = flags.blocked ? BLOCK_DMG_MODIFIER : 1;
        boolean critted = roll(rng, critChance);
        if (critted)
            return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defCritModifier()))
                    * strike.critMul() * strike.nonCritMul() * blockModifier);
        if (roll(rng, strike.parryChance)) return MISS;
        return (int) (baseDmgFormula(striker, (int) (target.getCombatStats().getDef() * strike.defNonCritModifier()))
                * strike.nonCritMul() * blockModifier);
    }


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
        boolean bypass = roll(rng, attacker.getSkill(Skill.NULL_DEVOUR));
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
                                  Strike attack, Strike counter, int totalHitsPercent,
                                  double atkDragonScale, double defDragonScale,
                                  int turns, TimeOfDay timeOfDay, double attackerHeal, double defenderHeal, RandomGenerator rng) {
        a0.restore(attacker);
        List<Combatant> enemies = spawnTargets(attacker, pool, rng);
        enemies.forEach(d0::restore);
        Combatant defender = enemies.getFirst();
        HitFlags attackFlags = new HitFlags(), counterFlags = new HitFlags();
        int wildFangProcs = 0, kills = 0, swings = 0;
        double dealtSum = 0, takenSum = 0, critSum = 0, avoidSum = 0;
        boolean dead = false;
        for (int i = 0; i < turns; i++) {
            int left = totalHitsPercent; // 100 per guaranteed swing; a remainder is the chance of one more
            while (left > 0) {
                if (!roll(rng, left)) break;
                left -= 100;
                if (!canAct(attacker, rng)) continue;
                int aCrit = calculateCritChance(attacker.hasSkill(Skill.CRITICAL_BOOST),
                        calculateBaseCritChance(attacker, defender), attack.critChanceModifier);
                int dCrit = calculateCritChance(defender.hasSkill(Skill.CRITICAL_BOOST),
                        calculateBaseCritChance(defender, attacker), counter.critChanceModifier);
                critSum += aCrit / 100.0;
                avoidSum += avoidChance(attack, aCrit, canAct(defender, rng));
                swings++;
                int newWildFangProcs = wildFangProcs;
                for (int j = 0; j < enemies.size(); j++) {
                    Combatant target = enemies.get(j);

                    boolean targetCanAct = canAct(target, rng);
                    int attackHit = hit(attacker, target, attack, aCrit, targetCanAct, rng, attackFlags);
                    int rawDealt = Math.max(0, attackHit);
                    if (j != 0) rawDealt /= 2;

                    boolean counterStrikes = j == 0;
                    int counterHit = MISS;
                    counterFlags.reset();
                    if (counterStrikes) {
                        if (targetCanAct) counterHit = hit(target, attacker, counter, dCrit, true, rng, counterFlags);
                        else counterFlags.noStrike = true;
                    }
                    int rawTaken = Math.max(0, counterHit);

                    boolean dealtNullified = rawDealt < rawTaken * defDragonScale;
                    boolean takenNullified = rawTaken < rawDealt * atkDragonScale;
                    int dealt = dealtNullified ? 0 : rawDealt;
                    int taken = takenNullified ? 0 : rawTaken;

                    boolean attackerAilmentsReach = j == 0 || attacker.hasSkill(Skill.MULTI_AILMENT);
                    // Attack lands first: if it stops the target, the counter never happens.
                    boolean charmSeals = false;
                    if (attackerAilmentsReach && !attackFlags.stopsAilments()
                            && dealt < target.getCombatStats().getHp()) {
                        charmSeals = inflictControl(attacker, target, dealt, rng);
                        if (counterStrikes && targetCanAct && !canAct(target, rng)) {
                            taken = 0;
                            counterFlags.noStrike = true;
                        }
                    }

                    int attackerVamp = 0;
                    if (attackerAilmentsReach)
                        attackerVamp = vamp(dealt, attacker, target);
                    int enemyVamp = vamp(taken, target, attacker);

                    int enemyHealed = applyDamageAndLifesteal(target, dealt, enemyVamp);
                    if (target.getCombatStats().getHp() <= 0) {
                        target.getCombatStats().setHp(target.maxHp);
                        kills++;
                        if (newWildFangProcs < MAX_WILD_FANG_PROCS) {
                            newWildFangProcs++;
                        }
                    } else if (attackerAilmentsReach && !attackFlags.stopsAilments()) {
                        inflictAilments(attacker, target, dealt, rng);
                        if (charmSeals) target.getAilments().seal();
                    }

                    int attackerHealed = applyDamageAndLifesteal(attacker, taken, attackerVamp);
                    dealtSum += dealt - enemyHealed;
                    takenSum += taken - attackerHealed;
                    if (attacker.getCombatStats().getHp() <= 0) {
                        dead = true;
                        break;
                    }
                    if (counterStrikes && !counterFlags.stopsAilments()
                            && target.hasSkill(Skill.COUNTER_AILMENT)) {
                        boolean counterCharmSeals = inflictControl(target, attacker, taken, rng);
                        inflictAilments(target, attacker, taken, rng);
                        if (counterCharmSeals) attacker.getAilments().seal();
                    }
                }
                if (dead) break;
                for (int j = wildFangProcs; j < newWildFangProcs; j++) {
                    gainStatsFromSkill(attacker, Skill.WILD_FANG);
                }
                wildFangProcs = newWildFangProcs;
            }
            if (dead) break;

            // End of round: poison and healing resolve together (see endOfRound).
            takenSum += endOfRound(attacker, defender, timeOfDay, attackerHeal);
            if (attacker.getCombatStats().getHp() <= 0) {
                dead = true;
                break;
            }
            for (Combatant enemy : enemies) {
                dealtSum += endOfRound(enemy, attacker, timeOfDay, defenderHeal);
                if (enemy.getCombatStats().getHp() <= 0) {
                    enemy.getCombatStats().setHp(enemy.maxHp);
                    kills++;
                    if (wildFangProcs < MAX_WILD_FANG_PROCS) {
                        wildFangProcs++;
                        gainStatsFromSkill(attacker, Skill.WILD_FANG);
                    }
                }
                gainStatsFromSkill(enemy, Skill.EVOLVE);
            }
            gainStatsFromSkill(attacker, Skill.EVOLVE);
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

        // Pristine copies, used only to precompute the stats each side has after being dispelled.
        Combatant attackerDispelled = new Combatant(attacker);
        Combatant defenderDispelled = new Combatant(defender);

        // deterministic setup, done once
        buildStats(attacker, defender, timeOfDay, moonCycle, false);
        buildStats(defender, attacker, timeOfDay, moonCycle, false);
        buildStats(attackerDispelled, defender, timeOfDay, moonCycle, true);
        buildStats(defenderDispelled, attacker, timeOfDay, moonCycle, true);
        Strike attack = buildAttackProfile(attacker, defender);
        Strike counter = buildCounterProfile(defender, attacker);
        int totalHitsPercent = 100 + attacker.getSkill(Skill.ADDED_ATTACK)
                + 100 * Math.max(0, attacker.getSkill(Skill.LEGION_ATTACK) - 1);
        double atkDS = dragonScaleFactor(attacker, defender);
        double defDS = dragonScaleFactor(defender, attacker);
        Snapshot a0 = Snapshot.of(attacker, attackerDispelled);
        Snapshot d0 = Snapshot.of(defender, defenderDispelled);
        List<Combatant> pool = createTargetPool(defender);
        RandomGenerator rng = new java.util.SplittableRandom(seed);
        double[] dealt = new double[trials];
        double taken = 0, crit = 0, avoid = 0, kills = 0;
        long swings = 0;
        int deaths = 0;

        for (int t = 0; t < trials; t++) {
            Trial r = runTrial(attacker, pool, a0, d0, attack, counter, totalHitsPercent,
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

    private record Strike(int tiny, int evadeChance, int parryChance, int blockChance,
                          int critChanceModifier, double defNonCritModifier, double defCritModifier,
                          double nonCritMul, double critMul) {
    }

    /**
     * Starting stats of a combatant, plus the stats it falls back to when dispelled.
     */
    private record Snapshot(UnitStats stats, UnitStats dispelledStats) {
        static Snapshot of(Combatant built, Combatant dispelledVersion) {
            return new Snapshot(built.getCombatStats().toUnitStats(),
                    dispelledVersion.getCombatStats().toUnitStats());
        }

        void restore(Combatant c) {
            c.getCombatStats().set(stats);
            c.getAilments().reset(dispelledStats);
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