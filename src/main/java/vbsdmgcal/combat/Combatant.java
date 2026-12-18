package vbsdmgcal.combat;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.unit.Unit;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class Combatant {
    private final String name;
    private final MoonCycle moonCycle1, moonCycle2;
    private final UnitClass unitClass;
    private final Set<Race> races;
    final int maxHp;
    private final MutableUnitStats combatStats;
    private final SkillLoadOut skills;
    private final boolean isAttacker;

    public Combatant(@NotNull Unit unit, boolean isAttacker) {
        Objects.requireNonNull(unit);
        this.name = unit.getName();
        this.moonCycle1=unit.getMoonCycle1();
        this.moonCycle2=unit.getMoonCycle2();
        this.unitClass=unit.getUnitClass();
        this.races = unit.getRaces();
        combatStats = unit.totalStats().toMutableUnitStats();
        maxHp = combatStats.getHp();
        this.skills = unit.totalLoadOut();
        this.isAttacker = isAttacker;
    }
    public Combatant(@NotNull Combatant combatant) {
        Objects.requireNonNull(combatant);
        this.name = combatant.name;
        this.moonCycle1 = combatant.moonCycle1;
        this.moonCycle2 = combatant.moonCycle2;
        this.unitClass = combatant.unitClass;
        this.races = new HashSet<>(combatant.races);
        this.maxHp = combatant.maxHp;
        this.skills = combatant.skills.copy();
        this.isAttacker = combatant.isAttacker;
        this.combatStats = combatant.combatStats.copy();
    }

     public String getName() {
        return name;
    }
     Set<Race> getRaces() {
        return Collections.unmodifiableSet(races);
    }
     int getSkill(@NotNull Skill skill) {
        Objects.requireNonNull(skill);
        return skills.getEffectiveNormalSkill(skill);
    }
     boolean hasTrait(Trait trait) {
      if (races.contains(trait)) {
          return true;
      }
      return moonCycle1==trait || moonCycle2==trait;
    }
     MutableUnitStats getCombatStats() {
        return combatStats;
    }
     SkillLoadOut getSkills() {
        return skills;
    }
     boolean hasSkill(@NotNull Skill skill) {
        return skills.getNormalSkills().containsKey(Objects.requireNonNull(skill));
    }
    public double getMoonCycleModifier(@NotNull MoonCycle moonCycle) {
        Objects.requireNonNull(moonCycle);
        return moonCycle1.getModifierAgainst(moonCycle)+moonCycle2.getModifierAgainst(moonCycle);
    }

    public UnitClass getUnitClass() {
        return unitClass;
    }

    public boolean isAttacker() {
        return isAttacker;
    }
}