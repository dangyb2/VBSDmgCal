package vbsdmgcal.combat;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.unit.Unit;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

public class Combatant {
    private final String name;
    private final Set<Race> races;
    final int maxHp;
    private final MutableUnitStats combatStats;
    private final SkillLoadOut skills;
    private final boolean isAttacker;

    public Combatant(@NotNull Unit unit, boolean isAttacker) {
        Objects.requireNonNull(unit);
        this.name = unit.getName();
        this.races = unit.getRaces();
        combatStats = unit.totalStats().toMutableUnitStats();
        maxHp = combatStats.getHp();
        this.skills = unit.totalLoadOut();
        this.isAttacker = isAttacker;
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
     boolean hasRace(Race race) {
        return races.contains(race);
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
    boolean hasSlay(@NotNull Race race) {
        return skills.getSlay(race)>0;
    }
    MutableUnitStats getStats() {
        return combatStats;
    }

    public boolean isAttacker() {
        return isAttacker;
    }
}