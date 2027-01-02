package vbsdmgcal.combat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vbsdmgcal.model.Terrain;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.TraitSkillType;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;

import static vbsdmgcal.combat.Combatant.total;

/** Stats each side brings into the fight. */
final class StatBuilder {
    /** Trait Dominate, Sap and Dominate debuffs from the enemy and the rest of its division. */
    static void applyStatDebuff(Combatant debuffer,
                                        Combatant enemy) {
        List<Combatant> division = debuffer.division();

        int deduction;
        int wisSap = 0;
        for (Combatant member : division) {
            for (Map.Entry<Trait, Integer> entry : member.getSkills().getSaps().entrySet()) {
                if (entry.getKey() == Race.ALL || enemy.hasTrait(entry.getKey())) {
                    deduction = -1 * entry.getValue();
                    enemy.getCombatStats().add(deduction, deduction, deduction);
                    wisSap += entry.getValue();
                }
            }
        }
        List<Combatant> legion = debuffer.legion();
        deduction = -1 * (total(division, Skill.DIVISION_SAP) + total(legion, Skill.LEGION_SAP));
        enemy.getCombatStats().add(deduction, deduction, deduction);
        wisSap += total(division, Skill.DIVISION_SAP) + total(legion, Skill.LEGION_SAP);
        enemy.getCombatStats().addWis(-(wisSap / 4) - total(division, Skill.WISDOM_SAP));
        enemy.getCombatStats().add(
                -1 * total(division, Skill.ATTACK_SAP),
                -1 * total(division, Skill.DEFENSE_SAP),
                -1 * total(division, Skill.SPEED_SAP));

        // Levels add up across the division first, and are halved once.
        Map<Trait, Integer> dominates = totalDominates(division);
        dominates.merge(Race.ALL,
                total(division, Skill.DIVISION_DOMINATE) + total(legion, Skill.LEGION_DOMINATE)
                        + total(division, Skill.HEROIC_AURA), Integer::sum);
        int wisDominate = 0;
        for (Map.Entry<Trait, Integer> entry : dominates.entrySet()) {
            if (entry.getKey() == Race.ALL || enemy.hasTrait(entry.getKey())) {
                deduction = (int) (-0.5 * entry.getValue());
                enemy.getCombatStats().add(deduction, deduction, deduction);
                wisDominate += entry.getValue();
            }
        }
        enemy.getCombatStats().addWis((int) (-0.5 * (wisDominate / 4.0))
                + (int) (-0.5 * total(division, Skill.WISDOM_DOMINATE)));
        enemy.getCombatStats().add(
                (int) (-0.5 * total(division, Skill.ATTACK_DOMINATE)),
                (int) (-0.5 * total(division, Skill.DEFENSE_DOMINATE)),
                (int) (-0.5 * total(division, Skill.SPEED_DOMINATE)));
    }

    /** The level of a stat buff that reaches {@code self}, according to the skill's scope. */
    private static int received(Combatant self, Skill skill) {
        return switch (skill.scope) {
            case SELF -> self.getSkill(skill);
            case DIVISION_OTHERS -> total(self.getAllies(), skill);
            case DIVISION_ALL -> self.getSkill(skill) + total(self.getAllies(), skill);
            case LEGION_OTHERS -> total(self.legionAllies(), skill);
            case LEGION_ALL -> self.getSkill(skill) + total(self.legionAllies(), skill);
        };
    }

    /** Pure Blood receives Boost, Command and Dominate as if it had every race. */
    private static boolean receives(Combatant self, Trait trait) {
        return trait == Race.ALL || self.hasTrait(trait) || self.hasSkill(Skill.PURE_BLOOD);
    }

    /** Trait Dominate reaches allies with that trait, but not its owner. */
    private static int applyTraitDominateBuffs(Combatant self) {
        int total = 0;
        for (Map.Entry<Trait, Integer> entry : totalDominates(self.getAllies()).entrySet()) {
            if (receives(self, entry.getKey())) {
                int bonus = entry.getValue();
                self.getCombatStats().add(bonus, bonus, bonus);
                total += bonus;
            }
        }
        return total;
    }

    /** Total level of a trait skill that reaches {@code self} from the other division members. */
    private static int fromAllies(Combatant self, TraitSkillType type) {
        int sum = 0;
        for (Combatant ally : self.getAllies())
            for (Map.Entry<Trait, Integer> entry : ally.getSkills().getTraits(type).entrySet())
                if (receives(self, entry.getKey())) sum += entry.getValue();
        return sum;
    }

    private static Map<Trait, Integer> totalDominates(List<Combatant> members) {
        Map<Trait, Integer> out = new HashMap<>();
        for (Combatant c : members)
            c.getSkills().getDominates().forEach((trait, level) -> out.merge(trait, level, Integer::sum));
        return out;
    }

    /** Formation, Dominate and Boost: the flat buffs a division and legion hand out. */
    static void addFlatAllyBuffs(Combatant self) {
        self.getCombatStats().add(
                received(self, Skill.ATTACK_FORMATION),
                received(self, Skill.DEFENSE_FORMATION),
                received(self, Skill.SPEED_FORMATION));
        self.getCombatStats().add(
                received(self, Skill.ATTACK_DOMINATE),
                received(self, Skill.DEFENSE_DOMINATE),
                received(self, Skill.SPEED_DOMINATE));
        int wisDominate = applyTraitDominateBuffs(self)
                + received(self, Skill.DIVISION_DOMINATE) + received(self, Skill.LEGION_DOMINATE)
                + total(self.getAllies(), Skill.HEROIC_AURA);
        int wisBoost = fromAllies(self, TraitSkillType.BOOST)
                + received(self, Skill.DIVISION_BOOST) + received(self, Skill.LEGION_BOOST);
        self.getCombatStats().addWis(wisDominate / 4 + wisBoost / 4
                + received(self, Skill.WISDOM_FORMATION) + received(self, Skill.WISDOM_DOMINATE));
        int bonus = received(self, Skill.DIVISION_DOMINATE) + received(self, Skill.LEGION_DOMINATE)
                + total(self.getAllies(), Skill.HEROIC_AURA);
        self.getCombatStats().add(bonus, bonus, bonus);
        bonus = fromAllies(self, TraitSkillType.BOOST)
                + received(self, Skill.DIVISION_BOOST) + received(self, Skill.LEGION_BOOST)
                + total(self.getAllies(), Skill.PURE_BLOOD);
        // Cursed Ones boosts the Undead of its own side.
        if (self.hasTrait(Race.UNDEAD) || self.hasSkill(Skill.PURE_BLOOD))
            bonus += total(self.legionAllies(), Skill.CURSED_ONES);
        self.getCombatStats().add(bonus, bonus, bonus);
    }

    /** Dragon Song and the flat part of Dragon Resonance. */
    static void addDragonBuffs(Combatant self) {
        int bonus = received(self, Skill.DRAGON_SONG);
        self.getCombatStats().add(bonus, bonus, bonus);
        self.getCombatStats().addWis(bonus / 4);
        bonus = received(self, Skill.DRAGON_RESONANCE);
        self.getCombatStats().add(bonus, bonus, bonus);
        self.getCombatStats().addWis(bonus / 4);
    }

    /**
     * Berserk, Command and Dragon Resonance percentages, added together and applied once.
     * Berserk's WIS penalty is set by the caller, after all other changes.
     *
     * @param dispelled when true, only Berserk applies
     */
    static void applyPercentBuffs(Combatant self, boolean dispelled) {
        int berserk = self.getSkill(Skill.BERSERK);
        int command = 0, atk = 0, def = 0, spd = 0, wisCommand = 0, resonance = 0;
        if (!dispelled) {
            command = fromAllies(self, TraitSkillType.COMMAND)
                    + received(self, Skill.DIVISION_COMMAND) + received(self, Skill.LEGION_COMMAND)
                    + total(self.getAllies(), Skill.HEROIC_AURA);
            atk = received(self, Skill.ATTACK_COMMAND);
            def = received(self, Skill.DEFENSE_COMMAND);
            spd = received(self, Skill.SPEED_COMMAND);
            wisCommand = received(self, Skill.WISDOM_COMMAND);
            resonance = received(self, Skill.DRAGON_RESONANCE);
        }
        int shared = berserk + command + resonance;
        MutableUnitStats stats = self.getCombatStats();
        stats.add(
                (int) (stats.getAtk() * (shared + atk) / 100.0),
                (int) (stats.getDef() * (shared + def) / 100.0),
                (int) (stats.getSpd() * (shared + spd) / 100.0));
        double wisPercent = command / 4.0 + wisCommand + resonance / 4.0;
        stats.addWis((int) (stats.getWis() * wisPercent / 100.0));
    }

    /**
     * Adds up the terrain's values for all of the unit's races. Terrain Null in the legion cancels them all;
     * Troop Carrier in the division cancels only the penalties, and so does the unit's own Sun Adapted by day
     * or Night Adapted by night.
     */
    private static void applyTerrain(Combatant self, Terrain terrain, TimeOfDay timeOfDay) {
        if (total(self.legion(), Skill.TERRAIN_NULL) > 0) return;
        boolean noPenalty = total(self.division(), Skill.TROOP_CARRIER) > 0
                || (timeOfDay == TimeOfDay.DAY && self.hasSkill(Skill.SUN_ADAPTED))
                || (timeOfDay == TimeOfDay.NIGHT && self.hasSkill(Skill.NIGHT_ADAPTED));
        int percent = 0;
        for (Race race : Race.VALID_OWNED_RACE)
            if (self.hasTrait(race))
                percent += noPenalty ? Math.max(0, terrain.effectOn(race)) : terrain.effectOn(race);
        double modifier = Math.max(0, 100 + percent) / 100.0;
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier),
                (int) (self.getCombatStats().getSpd() * modifier));
    }

    /**
     * @param dispelled when true, builds the stats the unit has once Dispel Attack has stripped everything
     *                  it gained from its division. Berserk, Sun Worship and Nocturnal stay. Penalties from the opponent, moon cycle and the
     *                  night penalty still apply.
     */
    static void buildStats(Combatant self, Combatant opponent, TimeOfDay timeOfDay, MoonCycle moonCycle,
                           Terrain terrain, boolean dispelled) {
        self.setWall(terrain.wall() + total(self.legion(), Skill.WALL_BUILDER)
                - total(opponent.legion(), Skill.WALL_BREAKER));
        self.getCombatStats().defer();
        if (!dispelled) {
            addFlatAllyBuffs(self);
            addDragonBuffs(self);
        }
        applyStatDebuff(opponent, self);
        if (!self.hasTrait(Race.UNDEAD) && !self.hasTrait(Race.MECHANICAL)
                && total(self.division(), Skill.PURE_BLOOD) == 0 && !self.hasSkill(Skill.BRAVEHEART) && !self.hasSkill(Skill.MENTAL_BLOCK)) {
            int bonus = (int) (total(opponent.legion(), Skill.CURSED_ONES) / -2.0);
            self.getCombatStats().add(bonus, bonus, bonus);
        }
        self.getCombatStats().settle();
        applyPercentBuffs(self, dispelled);

        double modifier = 1 + self.getMoonCycleModifier(moonCycle);
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier),
                (int) (self.getCombatStats().getSpd() * modifier));
        applyTerrain(self, terrain, timeOfDay);
        if (self.hasSkill(Skill.BERSERK))
            self.getCombatStats().setWis(1);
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
        long percent = Math.round((modifier - 1) * 100); // Sun Worship / Nocturnal change
        self.getCombatStats().set(
                (int) (self.getCombatStats().getAtk() * modifier),
                (int) (self.getCombatStats().getDef() * modifier * nightDebuff),
                (int) (self.getCombatStats().getSpd() * modifier));
        self.getCombatStats().addWis((int) (self.getCombatStats().getWis() * percent / 400));
        if (self.hasSkill(Skill.BERSERK))
            self.getCombatStats().setWis(1);
    }

}
