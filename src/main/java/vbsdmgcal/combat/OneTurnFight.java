package vbsdmgcal.combat;


import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.DamageResult;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class OneTurnFight {
    public static final double COUNTER_ATTACK_REDUCTION_MODIFIER = 3;
    public static final double BASE_CRIT_DMG = 1.5;
    public static final double LETHAL_CRIT_DEF_MODIFIER = 0.75;
    public static final double INTANGIBLE_BODY_REDUCTION_CAP = 60.0;
    public static final double DEFENSE_ONLY_MODIFIER = 0.5;
    public static final double MULTI_ATK_DMG_PER_LV = 0.35;
    public static final int MULTI_ATK_REDUCTION_PER_LVL = 5;
    public static final double HEART_PIERCE_REDUCTION = 25.0;
    public static final double BLOCK_DMG_REDUCTION = 0.75;
    public static final double GIANT_SLAY_PHYSIQUE_REDUCE = 10.0;
    // Focus Attack multipliers
    public static final double FOCUSED_ATK_BASE = 1.5;
    public static final double FOCUSED_ATK_PIERCE = 2.0;
    public static final double FOCUSED_ATK_MAX = 2.5;
    public static int EX = 3;

    public static int getEX() {
        return EX;
    }

    public static void setEX(int EX) {
        if (EX < 0 || EX > 6)
            throw new IllegalArgumentException("EX must be between 0 and 6");
        OneTurnFight.EX = EX;
    }

    private static void applyStatDebuff(Combatant debuffer,
                                        Combatant enemy) {
        int deduction;
        for (Map.Entry<Race, Integer> entry : debuffer.getSkills().getSaps().entrySet()) {
            if (enemy.hasRace(entry.getKey())) {
                deduction = -1 * entry.getValue();
                enemy.getCombatStats().add(deduction, deduction, deduction);
            }
        }
        deduction = -1 * debuffer.getSkills().getSap(Race.ALL);
        enemy.getCombatStats().add(deduction, deduction, deduction);
        for (Map.Entry<Race, Integer> entry : debuffer.getSkills().getDominates().entrySet()) {
            if (enemy.hasRace(entry.getKey())) {
                deduction = (int) (-0.5 * entry.getValue());
                enemy.getCombatStats().add(deduction, deduction, deduction);
            }
        }
        deduction = (int) (-0.5 * debuffer.getSkills().getDominate(Race.ALL));
        enemy.getCombatStats().add(deduction, deduction, deduction);
        deduction = (int) (-0.5 * debuffer.getSkill(Skill.HEROIC_AURA));
        enemy.getCombatStats().add(deduction, deduction, deduction);
    }

    private static void buildStats(Combatant self, Combatant opponent) {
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
        if (!self.hasRace(Race.UNDEAD) && !self.hasRace(Race.MECHANICAL)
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


        for (Skill skill : Skill.EX_SKILLS) {
            double val = self.getSkill(skill) / 100.0;
            for (int i = 0; i < EX; i++) {
                self.getCombatStats().add(
                        (int) (self.getCombatStats().getAtk() * val),
                        (int) (self.getCombatStats().getDef() * val),
                        (int) (self.getCombatStats().getSpd() * val));
            }
        }
    }

    private static void buildStats(Combatant self, Combatant opponent, TimeOfDay timeOfDay) {
        buildStats(self, opponent);
        if (timeOfDay == TimeOfDay.NONE) return;
        double sunWorship = self.getSkill(Skill.SUN_WORSHIP) / 100.0;
        double nocturnal = self.getSkill(Skill.NOCTURNAL) / 100.0;
        double nightDebuff = 1;
        double modifier;
        if (timeOfDay == TimeOfDay.DAY) {
            if (self.hasSkill(Skill.SUN_ADAPTED)) {
                nocturnal = 0;
            } else if (self.hasRace(Race.NIGHT))
                nightDebuff = 0.5;
            modifier = (1 + sunWorship - nocturnal);
        } else {
            if (self.hasSkill(Skill.NIGHT_ADAPTED)) {
                sunWorship = 0;
            } else if (!self.hasRace(Race.NIGHT))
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

    private static double calculateCritChance(Combatant attacker, Combatant defender) {
        double critChance = 3.0 * Math.max(0, Math.sqrt(attacker.getCombatStats().getSpd()) - Math.sqrt(defender.getCombatStats().getSpd())) + 5.0;
        final int critBoost = attacker.getSkill(Skill.CRITICAL_BOOST);
        final double cap = critBoost > 0 ? 75.0 : 50.0;
        double ib = defender.getSkill(Skill.INTANGIBLE_BODY);
        if (attacker.getSkill(Skill.HEART_PIERCE) > 0)
            ib = Math.max(0.0, ib - HEART_PIERCE_REDUCTION);
        critChance += critBoost - defender.getSkill(Skill.CRITICAL_RESIST);
        critChance -= ib;
        return Math.clamp(critChance, 5, cap) / 100.0;

    }

    private static double calculateParryChance(Combatant defender, Combatant attacker, double attackerCritChance) {
        if (attacker.getSkill(Skill.DIMENSIONAL_SLASH) > 0) return 0;

        double parryChance = defender.getSkill(Skill.PARRY)
                + defender.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DEFENSE_SPECIALIST);

        parryChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        parryChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        parryChance = Math.clamp(parryChance, 0, 100);
        parryChance *= 1 - attackerCritChance;
        return parryChance / 100.0;
    }

    private static double calculateEvadeChance(Combatant defender, Combatant attacker) {
        if (!isRanged(attacker, defender))
            return 0;
        double evadeChance = defender.getSkill(Skill.EVADE)
                + defender.getSkill(Skill.DEFENSE_SPECIALIST)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER);
        evadeChance -= attacker.getSkill(Skill.FLANK_ATTACK);
        evadeChance -= attacker.getSkill(Skill.RAMPAGE_ATTACK);
        evadeChance -= multiAttackAvoidancePenalty(attacker.getSkills());
        return Math.clamp(evadeChance, 0, 100) / 100.0;
    }

    private static double calculateHitChance(Combatant defender, Combatant attacker, double attackerCritChance) {
        double hitChance = 1;
        hitChance -= defender.getSkill(Skill.TINY_PHYSIQUE) / 100.0;
        hitChance *= (1 - calculateParryChance(defender, attacker, attackerCritChance));
        hitChance *= (1 - calculateEvadeChance(defender, attacker));
        return Math.max(0.0, hitChance);
    }
    private static double calculateSlayMultiplier(Combatant self, Combatant defender) {
        double bonus = 0;
        for (Map.Entry<Race, Integer> entry : self.getSkills().getSlays().entrySet()) {
            if (defender.hasRace(entry.getKey())) bonus += entry.getValue();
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
            double loss = best-res;
            res = Math.min(res+loss*maxPowerAttack,best);
        }
        return res;
    }

    private static double calculateDamageMultiplier(Combatant combatant) {
        double mult = 1.0;
        Set<Skill> mulSkills = combatant.isAttacker() ? Skill.ATTACKER_MUL_SKILLS : Skill.DEFENDER_MUL_SKILLS;
        for (Skill mulSkill : mulSkills)
            mult *= 1.0 + combatant.getSkill(mulSkill) / 100.0;
        int mulAtk = combatant.getSkill(Skill.MULTI_ATTACK);
        if (mulAtk > 0)
            mult *= 1.0 + MULTI_ATK_DMG_PER_LV * mulAtk;
        double fgBonus = combatant.getSkill(Skill.FINAL_GAMBIT) / 100.0;
        if (fgBonus > 0) {
            fgBonus += combatant.getSkill(Skill.ADDED_ATTACK) / 100.0;
            mult *= 1.0 + fgBonus;
        }
        if (combatant.getSkill(Skill.FOCUSED_ATTACK) > 0) {
            double factor = FOCUSED_ATK_BASE;
            if (combatant.getSkill(Skill.PIERCE_ATTACK) > 0 || combatant.getSkill(Skill.WIDE_ATTACK) > 0)
                factor = FOCUSED_ATK_PIERCE;
            if (combatant.getSkill(Skill.CROSS_ATTACK) > 0 || combatant.getSkill(Skill.ALL_ATTACK) > 0 || combatant.getSkill(Skill.LEGION_ATTACK) > 0)
                factor = FOCUSED_ATK_MAX;
            mult *= factor;
        }
        if (!combatant.isAttacker())
            mult *= 1 + combatant.getSkill(Skill.COUNTER_AMP);
        return mult;
    }

    private static double calculateDefenderMitigation(Combatant self, Combatant opponent) {
        double ibMul = 1 - (Math.min(INTANGIBLE_BODY_REDUCTION_CAP, self.getSkill(Skill.INTANGIBLE_BODY))) / 100.0;
        if (opponent.getSkill(Skill.HEART_PIERCE) > 0)
            ibMul = Math.min(1, ibMul + HEART_PIERCE_REDUCTION / 100.0);
        double hardy = self.getSkill(Skill.HARDY_PHYSIQUE);
        if (opponent.getSkill(Skill.GIANT_SLAY) > 0 && self.getSkill(Skill.GODLY_PHYSIQUE) == 0)
            hardy = Math.max(0, hardy - GIANT_SLAY_PHYSIQUE_REDUCE);
        double physMul = (100.0 -
                Math.max(hardy, self.getSkill(Skill.GODLY_PHYSIQUE))) / 100.0;
        double tinyMul = 1 + self.getSkill(Skill.TINY_PHYSIQUE) / 100.0;
        double maxPowerAttackMul = 1;
        double counterResistMul = 1;
        if (self.isAttacker()) {
            maxPowerAttackMul += self.getSkill(Skill.MAX_POWER_ATTACK) / 100.0;
            counterResistMul -= self.getSkill(Skill.COUNTER_RESIST) / 100.0;
        }

        double dOMul = (self.getSkill(Skill.DEFENSE_ONLY) > 0
                && !isTaunted(self,opponent))
                ? DEFENSE_ONLY_MODIFIER : 1.0;
        double blockMult = 1.0;
        if (opponent.getSkill(Skill.FOCUSED_ATTACK) == 0) {
            double block = self.getSkill(Skill.BLOCK)
                    + self.getSkill(Skill.DIMENSIONAL_BARRIER)
                    + self.getSkill(Skill.DEFENSE_SPECIALIST);
            block -= opponent.getSkill(Skill.RAMPAGE_ATTACK);
            block = Math.clamp(block, 0, Skill.BLOCK.cap);
            blockMult = 1.0 - block / 100.0 * BLOCK_DMG_REDUCTION;
        }

        return ibMul * physMul * dOMul * blockMult * tinyMul * maxPowerAttackMul * counterResistMul;
    }

    private static boolean hasResistAilment(Combatant attacker){
        return attacker.hasSkill(Skill.RESIST_AILMENT) || attacker.hasRace(Race.SUPREME) || attacker.hasSkill(Skill.GODLY_PHYSIQUE);
    }
    private static void vamp(double dealt,Combatant self, Combatant opponent) {
        if(dealt<=0||self.getCombatStats().getHp()<=0||opponent.hasRace(Race.UNDEAD)||opponent.hasRace(Race.MECHANICAL)|| hasResistAilment(opponent))
            return;
        if(!self.isAttacker() && !self.hasSkill(Skill.COUNTER_AILMENT))
            return;
        int hp=self.getCombatStats().getHp();
         self.getCombatStats().setHp(Math.min(hp+(int)(hp*self.getSkill(Skill.VAMPIRIC_ATTACK)/100.0), self.maxHp));
    }
    /** The attacker's strike: Helmet Split / Dimensional Slash reduce the defender's defense. */
    private static Strike buildAttackProfile(Combatant attacker, Combatant defender) {
        double modHS = (100.0 - attacker.getSkill(Skill.HELMET_SPLIT)) / 100.0; // HS and DS only work on attacker
        double modDSl = Math.min(100, 100.0 - attacker.getSkill(Skill.DIMENSIONAL_SLASH)
                + defender.getSkill(Skill.DIMENSIONAL_BARRIER)) / 100.0;
        int defNonCrit = (int) (defender.getCombatStats().getDef() * modHS * modDSl);

        double totalMul = calculateDamageMultiplier(attacker)
                * calculateDefenderMitigation(defender, attacker)
                * calculateSlayMultiplier(attacker, defender);

        return toStrike(attacker, defender, defNonCrit, totalMul);
    }

    /** The defender's counterstrike: no defense reduction, and damage is divided by the counter reduction. */
    private static Strike buildCounterProfile(Combatant defender, Combatant attacker) {
        int defNonCrit = attacker.getCombatStats().getDef();

        double totalMul = calculateDamageMultiplier(defender)
                * calculateDefenderMitigation(attacker, defender)
                * calculateSlayMultiplier(defender, attacker) / COUNTER_ATTACK_REDUCTION_MODIFIER;

        return toStrike(defender, attacker, defNonCrit, totalMul);
    }

    private static Strike toStrike(Combatant striker, Combatant target, int defNonCrit, double totalMul) {
        double critChance = calculateCritChance(striker, target);

        int lethal = striker.getSkill(Skill.LETHAL_CRITICAL);
        int defCrit = (int) (lethal > 0 ? defNonCrit * LETHAL_CRIT_DEF_MODIFIER : defNonCrit);
        double effectiveLethal = Math.max(0, lethal - target.getSkill(Skill.LETHAL_RESIST));
        double critMul = BASE_CRIT_DMG * (1.0 + effectiveLethal / 100.0);

        double hitChance = calculateHitChance(target, striker, critChance);
        return new Strike(defNonCrit, defCrit, critChance, critMul, totalMul, hitChance);
    }
    // ── Main Calculation ──────────────────────────────────────────────────────
    /** Expected raw damage to one hit, before the hit-chance multiplier is applied by the caller. */
    private static double hit(Combatant striker, Combatant target, Strike strike) {
        // Ranged attacks don't get countered
        if (!striker.isAttacker() && isRanged(target, striker)) return 0;
        if (strike.hitChance() <= 0) return 0;

        double normalDmg = baseDmgFormula(striker, strike.defNonCrit()) * strike.totalMul();
        double critDmg = (baseDmgFormula(striker, strike.defCrit()) * strike.critMul()) * strike.totalMul();
        return (critDmg * strike.critChance()) + (normalDmg * (1.0 - strike.critChance()));
    }
    public static DamageResult dmgCal(Unit attackerUnit, Unit defenderUnit, TimeOfDay timeOfDay) {
        Objects.requireNonNull(attackerUnit);
        Objects.requireNonNull(defenderUnit);
        Combatant attacker = new Combatant(attackerUnit, true);
        Combatant defender = new Combatant(defenderUnit, false);
        if (attacker.hasSkill(Skill.DEFENSE_ONLY) && !isRanged(attacker, defender) && !isTaunted(attacker,defender))
            return DamageResult.ZERO;

        buildStats(attacker, defender, timeOfDay);
        buildStats(defender, attacker, timeOfDay);

        Strike attack = buildAttackProfile(attacker, defender);
        Strike counter = buildCounterProfile(defender, attacker);

        // 1 base hit + Added Attack (percent of an extra hit) + Legion extra hits
        double totalHits = 1
                + attacker.getSkill(Skill.ADDED_ATTACK) / 100.0
                + Math.max(0, attacker.getSkill(Skill.LEGION_ATTACK) - 1);

        double atkDragonScale = dragonScaleFactor(attacker, defender);
        double defDragonScale = dragonScaleFactor(defender, attacker);

        double avgDmg = 0;
        double avgDmgTaken = 0;
        for (double left = totalHits; left > 1e-9; left--) {
            double weight = Math.min(1.0, left);   // the last hit may be partial
            double rawDealt = hit(attacker, defender, attack) * weight;
            double rawTaken = hit(defender, attacker, counter) * weight;

            double dealt = rawDealt < rawTaken * defDragonScale ? 0 : rawDealt * attack.hitChance();
            double taken = rawTaken < rawDealt * atkDragonScale ? 0 : rawTaken * counter.hitChance();

            defender.getCombatStats().setHp((int) (defender.getCombatStats().getHp() - dealt));
            attacker.getCombatStats().setHp((int) (attacker.getCombatStats().getHp() - taken));
            vamp(dealt, attacker, defender);
            vamp(taken, defender, attacker);
            avgDmg += dealt;
            avgDmgTaken += taken;
        }

        return new DamageResult(attack.hitChance() * 100.0, attack.critChance() * 100.0, avgDmg, avgDmgTaken);
    }

    private record Strike(int defNonCrit, int defCrit, double critChance, double critMul,
                          double totalMul, double hitChance) {
    }
}