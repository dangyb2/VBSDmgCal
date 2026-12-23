package vbsdmgcal.combat;

import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.stats.MutableUnitStats;

/** HP changes, end-of-round effects and in-fight stat gains. */
final class Recovery {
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

    static int endOfRound(Combatant c, Combatant opponent, TimeOfDay time, double manualHeal) {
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

    static void endTurnHeal(Combatant c, Combatant opponent,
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

    static void heal(Combatant c, int maxHP, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        if (hp > maxHP) {
            return;
        }
        c.getCombatStats().setHp(Math.min(maxHP, hp + (int) (c.maxHp * fraction * healingModifier(c))));
    }

    static void heal(Combatant c, double fraction) {
        if (fraction <= 0) return;
        int hp = c.getCombatStats().getHp();
        c.getCombatStats().setHp(Math.min(c.maxHp, hp + (int) (hp * fraction * healingModifier(c))));
    }

    static double healingModifier(Combatant combatant) {
        return 1 - Math.max(combatant.getSkill(Skill.HARDY_PHYSIQUE), combatant.getSkill(Skill.GODLY_PHYSIQUE)) / 100.0;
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
