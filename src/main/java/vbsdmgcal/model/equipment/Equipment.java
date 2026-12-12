package vbsdmgcal.model.equipment;

import org.jetbrains.annotations.NotNull;

import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.NonUnitStats;
import java.util.Objects;
public record Equipment(
        @NotNull String name,
        @NotNull EquipType type,
        @NotNull NonUnitStats stats,
        @NotNull SkillLoadOut skills
) {
    public static final Equipment NONE = new Equipment(
            "Equipment",EquipType.ANY_EQUIPMENT,new NonUnitStats(),new SkillLoadOut(SkillSource.EQUIPMENT)
    );
    public static final Equipment NONE_FOOD = new Equipment(
            "Food",EquipType.FOOD,new NonUnitStats(),new SkillLoadOut(SkillSource.EQUIPMENT)
    );
    public boolean isNone() {
        return this.equals(NONE) || this.equals(NONE_FOOD);
    }
    public Equipment {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(skills, "skills");
        if (name.isBlank()) throw new IllegalArgumentException("label must not be blank");
    }
    public Equipment copy() {
        return new Equipment(name,type,stats,skills.copy());
    }
    public static String key(String name, EquipType type) {
        return type.name() + ":" + name;
    }
    public String key() {
        return key(name, type);
    }
    @Override
    public @NotNull SkillLoadOut skills() {
        return skills.copy();
    }
    @Override
    public @NotNull String toString() {
        return name;
    }
}