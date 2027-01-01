package vbsdmgcal.combat;

import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.trait.Race;

/** HP changes, end-of-round effects and in-fight stat gains. */
final class Recovery {
    private static final double MAX_WIS_HEALING = 1.5;

    static int vamp(double dealt, Combatant self, Combatant opponent) {
        if (dealt <= 0 || self.getCombatStats().getHp() <= 0
                || !self.getAilments().canHeal()
                || opponent.isImmuneTo(Skill.VAMPIRIC_ATTACK))
            return 0;
        if (!self.isAttacker() && !self.hasSkill(Skill.COUNTER_AILMENT))
            return 0;
        int hp = self.getCombatStats().getHp();
        return (int) (hp * self.getSkill(Skill.VAMPIRIC_ATTACK) / 100.0);
    }

    static int applyDamageAndLifesteal(Combatant c, int damage, int lifesteal) {
        int afterDamage = c.getCombatStats().getHp() - damage;
        int healed = Math.max(0, Math.min(lifesteal, c.maxHp - afterDamage));
        c.getCombatStats().setHp(afterDamage + healed);
        return healed;
    }

    static int endOfRound(Combatant c, Combatant opponent, TimeOfDay time) {
        MutableUnitStats stats = c.getCombatStats();
        int hpBefore = stats.getHp();
        int damage = poisonDamage(c) + freezeDamage(c);
        endTurnHeal(c, opponent, time);
        int healed = stats.getHp() - hpBefore;
        if (damage > 0) {
            stats.setHp(stats.getHp() - damage);
        }
        c.getAilments().endRound();
        return damage - healed;
    }

    static void endTurnHeal(Combatant c, Combatant opponent,
                                    TimeOfDay time) {
        if (!c.getAilments().canHeal()) return; // cursed or sealed
        int ownHp = c.getCombatStats().getHp(); // for the heals this unit gives its division
        if (!opponent.hasSkill(Skill.EVOLVE)) {
            double regression = c.getSkill(Skill.REGRESSION_HEAL) / 100.0;
            heal(c, (int) (regression * c.maxHp), regression * amplification(c));
        }
        heal(c, c.getSkill(Skill.SELF_HEAL) / 100.0);
        if (time == TimeOfDay.DAY) {
            heal(c, c.getSkill(Skill.DAY_REGEN) / 100.0);
        } else if (time == TimeOfDay.NIGHT) {
            heal(c, c.getSkill(Skill.NIGHT_REGEN) / 100.0);
        }
        divisionHeal(c, ownHp);
    }

    /** Each heal skill restores (its owner's HP x level%) to the unit. Teammates are at full HP. */
    private static void divisionHeal(Combatant c, int ownHp) {
        boolean undead = c.hasTrait(Race.UNDEAD);
        boolean demonOrUndead = undead || c.hasTrait(Race.DEMON);
        double total = 0;
        for (Combatant owner : c.division()) {
            int level = owner.getSkill(Skill.EQUITABLE_HEAL) + owner.getSkill(Skill.GOURMAND);
            if (!undead) level += owner.getSkill(Skill.DIVISION_HEAL);
            if (demonOrUndead) level += owner.getSkill(Skill.DEMON_MEDIC);
            total += (owner == c ? ownHp : owner.maxHp) * level / 100.0 * wisFactor(owner);
        }
        for (Combatant owner : c.legion()) {
            total += (owner == c ? ownHp : owner.maxHp) * owner.getSkill(Skill.LEGION_HEAL) / 100.0 * wisFactor(owner);
        }
        if (total <= 0) return;
        int hp = c.getCombatStats().getHp();
        int healed = (int) (total * healingModifier(c) * amplification(c));
        c.getCombatStats().setHp(Math.max(hp, Math.min(c.maxHp, hp + healed)));
    }

    /** Adds up on one unit, multiplies between units. */
    static double amplification(Combatant c) {
        double out = 1;
        for (Combatant member : c.division()) out *= 1 + member.getSkill(Skill.AMPLIFICATION) / 100.0;
        return out;
    }

    /**
     * Brings a dead unit back once, with Revive (multiple owners stack multiplicatively)
     * plus its own Recovery, at most 100% HP.
     */
    static boolean tryRevive(Combatant c) {
        Ailments state = c.getAilments();
        if (state.hasRevived() || state.isCursed()) return false;
        double missing = 1;
        for (Combatant owner : c.division()) {
            if (owner == c && state.isSealed()) continue;
            missing *= 1 - Math.min(100, owner.getSkill(Skill.REVIVE)) / 100.0;
        }
        double percent = (1 - missing) * 100;
        if (!state.isSealed()) percent += c.getSkill(Skill.RECOVERY);
        if (percent <= 0) return false;
        c.getCombatStats().setHp(Math.max(1, (int) Math.round(c.maxHp * Math.min(100, percent) / 100.0)));
        state.markRevived();
        return true;
    }

    /**
     * Damage a dying unit's Self Destruct deals to its killer.
     *
     * @param hpBefore the dying unit's HP just before the fatal hit
     */
    static int selfDestructDamage(Combatant dying, Combatant killer, int hpBefore) {
        int level = dying.getSkill(Skill.SELF_DESTRUCT);
        if (level <= 0) return 0;
        double damage = hpBefore * level / 100.0;
        if (Strikes.isRanged(killer, dying) || killer.hasTrait(Race.FIRE) || killer.hasTrait(Race.SUPREME)) {
            damage /= 2;
        }
        // Ward and Godly Physique add up; each Barrier in the division then multiplies.
        int own = killer.getSkill(Skill.SELF_DESTRUCT_WARD) + killer.getSkill(Skill.GODLY_PHYSIQUE);
        damage *= 1 - Math.min(100, own) / 100.0;
        for (Combatant member : killer.division()) {
            damage *= 1 - Math.min(100, member.getSkill(Skill.SELF_DESTRUCT_BARRIER)) / 100.0;
        }
        return (int) damage;
    }

    static void heal(Combatant c, int maxHP, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        if (hp > maxHP) {
            return;
        }
        c.getCombatStats().setHp(Math.min(maxHP, hp + (int) (c.maxHp * fraction * healingModifier(c) * wisFactor(c))));
    }

    static void heal(Combatant c, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        c.getCombatStats().setHp(Math.min(c.maxHp, hp + (int) (hp * fraction * healingModifier(c) * wisFactor(c) * amplification(c))));
    }

    /** A heal is stronger the more WIS its healer has. */
    static double wisFactor(Combatant healer) {
        return Math.min(MAX_WIS_HEALING, (100 + healer.getCombatStats().getWis()) / 100.0);
    }

    static double healingModifier(Combatant combatant) {
        double physique = 1 - Math.max(combatant.getSkill(Skill.HARDY_PHYSIQUE), combatant.getSkill(Skill.GODLY_PHYSIQUE)) / 100.0;
        return physique;
    }

    static int poisonDamage(Combatant c) {
        int poison = c.getAilments().poison();
        if (poison <= 0) return 0;
        int hp = c.getCombatStats().getHp();
        return Math.min(hp, (int) (hp * poison / 100.0));
    }

    static int freezeDamage(Combatant c) {
        if (!c.getAilments().isFrozen()) return 0;
        return (int) (c.getCombatStats().getHp() * Ailments.FREEZE_HP_DAMAGE);
    }

    /**
     * Evolve and Wild Fang are skill gains, so a dispelled unit no longer gets them.
     */
    static void gainStatsFromSkill(Combatant c, Skill skill) {
        if (c.getAilments().isDispelled()) return;
        c.getCombatStats().ex(c.getSkill(skill) / 100.0);
    }
}
