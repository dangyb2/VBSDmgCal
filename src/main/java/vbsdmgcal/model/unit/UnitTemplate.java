package vbsdmgcal.model.unit;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.equipment.*;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.UnitStats;

import java.util.*;

public record UnitTemplate(
        @NotNull String id,
        @NotNull String name,
        @NotNull MoonCycle moonCycle1,
        @NotNull MoonCycle moonCycle2,
        @NotNull UnitClass unitClass,
        @NotNull UnitStats baseStats,
        int cost,
        char growth,
        @NotNull Set<Race> races,
        @NotNull SkillLoadOut baseSkills,
        @NotNull SkillLoadOut leaderSkills,
        @NotNull EquipType equipType1,
        @NotNull EquipType equipType2,
        boolean isHero,
        vbsdmgcal.model.skill.AssistSkillInstance assistSkill
) {


    public static final UnitTemplate DUMMY = new UnitTemplate(
            "DUMMY", "dummy",MoonCycle.NONE,MoonCycle.NONE,UnitClass.NONE, new UnitStats(1, 1, 1, 1,1), 1, 'S', EnumSet.noneOf(Race.class), new SkillLoadOut(SkillSource.BASE), new SkillLoadOut(SkillSource.LEADER), EquipType.ANY_EQUIPMENT, EquipType.ANY_EQUIPMENT, false, new vbsdmgcal.model.skill.AssistSkillInstance()
    );

    public UnitTemplate {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        Objects.requireNonNull(moonCycle1);
        Objects.requireNonNull(moonCycle2);
        Objects.requireNonNull(unitClass);
        Objects.requireNonNull(baseStats);
        Objects.requireNonNull(baseSkills);
        Objects.requireNonNull(leaderSkills);
        Objects.requireNonNull(equipType1);
        Objects.requireNonNull(equipType2);
        races = EnumSet.copyOf(Objects.requireNonNull(races));
        if (baseSkills.getSource() != SkillSource.BASE) throw new IllegalArgumentException("baseSkills must use SkillSource.BASE");
        if (leaderSkills.getSource() != SkillSource.LEADER) throw new IllegalArgumentException("leaderSkills must use SkillSource.LEADER");
        if (cost < 1) {
            throw new IllegalArgumentException("Cost must be greater than 0");
        }
        if (races.contains(Race.ALL)) {
            throw new IllegalArgumentException("races cant be ALL");
        }
        if (equipType1 == EquipType.FOOD || equipType2 == EquipType.FOOD) {
            throw new IllegalArgumentException("equipTypes cant be FOOD");
        }
        assistSkill = assistSkill.copy();
        baseSkills = baseSkills.copy();
        leaderSkills = leaderSkills.copy();
    }

    public EquipmentLoadOut convertToEquipmentLoadOut() {
        return new EquipmentLoadOut(
                new NormalEquipSlot(equipType1()),
                new NormalEquipSlot(equipType2()),
                new FoodEquipSlot()
        );
    }

    @Override
    public vbsdmgcal.model.skill.AssistSkillInstance assistSkill() {
        return assistSkill.copy();
    }

    @Override
    public SkillLoadOut baseSkills() {
        return baseSkills.copy();
    }

    @Override
    public SkillLoadOut leaderSkills() {
        return leaderSkills.copy();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof UnitTemplate other && id.equals(other.id));
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return name;
    }
}