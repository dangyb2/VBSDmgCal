package vbsdmgcal.combat;

import java.util.random.RandomGenerator;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.trait.Race;
import static vbsdmgcal.combat.Combatant.total;
import static vbsdmgcal.combat.Dice.roll;

/** Inflicting ailments and checking whether a unit can act. */
final class AilmentEffects {
    private static final double FORCED_SUPREME_PENALTY = 15.0;
    private static final double FORCED_ABSOLUTE_CURE_PENALTY_PER_LEVEL = 10.0;
    private static final double FORCED_RESIST_AILMENT_PENALTY = 10.0;
    private static final int FORCED_LEVEL_DIFF_CAP = 30;

    static boolean canAct(Combatant c, RandomGenerator rng) {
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

    static boolean inflictControl(Combatant source, Combatant target, int damageDealt,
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

    static void inflictAilments(Combatant source, Combatant target, int damageDealt,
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

    static boolean breaksThrough(Combatant source, Combatant target, Skill ailment, RandomGenerator rng) {
        if (!target.isImmuneTo(ailment)) return true;
        return roll(rng, forcedAilmentChance(source, target));
    }

    static int forcedAilmentChance(Combatant source, Combatant target) {
        int value = source.getSkill(Skill.FORCED_AILMENT);
        if (value <= 0) return 0;

        double chance = value;
        chance += Math.sqrt(Math.max(0, source.getCombatStats().getSpd() - target.getCombatStats().getSpd()));
        if (target.hasTrait(Race.SUPREME)) chance -= FORCED_SUPREME_PENALTY;
        chance -= FORCED_ABSOLUTE_CURE_PENALTY_PER_LEVEL * total(target.division(), Skill.ABSOLUTE_CURE); // every owner counts
        chance -= FORCED_RESIST_AILMENT_PENALTY * target.getSkills().getRawNormalSkill(Skill.RESIST_AILMENT);
        chance += Math.clamp(source.getLevel() - target.getLevel(), -FORCED_LEVEL_DIFF_CAP, FORCED_LEVEL_DIFF_CAP);
        chance *= source.forcedAilmentMoonCorrection(target);
        return (int) Math.clamp(chance, 0, 100);
    }

    static void applyCurse(Combatant target) {
        if (!target.getAilments().curse()) return;
        scaleStats(target.getCombatStats());
    }

    static void scaleStats(MutableUnitStats stats) {
        stats.set((int) (stats.getAtk() * Ailments.CURSE_STAT_MULTIPLIER),
                (int) (stats.getDef() * Ailments.CURSE_STAT_MULTIPLIER),
                (int) (stats.getSpd() * Ailments.CURSE_STAT_MULTIPLIER));
    }

    static void applyDebuff(Combatant target, int atk, int def, int spd) {
        if (atk <= 0 && def <= 0 && spd <= 0) return;
        target.getAilments().addDebuff(Math.max(0, atk), Math.max(0, def), Math.max(0, spd));
        target.getCombatStats().add(-Math.max(0, atk), -Math.max(0, def), -Math.max(0, spd));
    }

    /**
     * Strips skill-gained stats: resets atk/def/spd to the precomputed dispelled baseline,
     * then re-applies the curse and debuffs already on the unit. HP is untouched.
     */
    static void applyDispel(Combatant target) {
        Ailments state = target.getAilments();
        if (!state.dispel()) return;
        UnitStats base = state.dispelledStats();
        MutableUnitStats stats = target.getCombatStats();
        stats.set(base.atk(), base.def(), base.spd());
        stats.setWis(base.wis());
        if (state.isCursed()) scaleStats(stats);
        stats.add(-state.atkDebuff(), -state.defDebuff(), -state.spdDebuff());
    }
}
