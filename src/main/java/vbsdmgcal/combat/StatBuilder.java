package vbsdmgcal.combat;

import java.util.Map;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;

/** Stats each side brings into the fight. */
final class StatBuilder {
    static void applyStatDebuff(Combatant debuffer,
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
    static void buildStats(Combatant self, Combatant opponent, TimeOfDay timeOfDay, MoonCycle moonCycle,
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
        double multiplier = self.getSkill(Skill.BERSERK) / 100.0;
        self.getCombatStats().add(
                (int) (self.getCombatStats().getAtk() * multiplier),
                (int) (self.getCombatStats().getDef() * multiplier),
                (int) (self.getCombatStats().getSpd() * multiplier));
        if (!dispelled) {
            self.getCombatStats().add(
                    (int) (self.getCombatStats().getAtk() * self.getSkill(Skill.ATTACK_COMMAND) / 100.0),
                    (int) (self.getCombatStats().getDef() * self.getSkill(Skill.DEFENSE_COMMAND) / 100.0),
                    (int) (self.getCombatStats().getSpd() * self.getSkill(Skill.SPEED_COMMAND) / 100.0));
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
}
