package vbsdmgcal.model.title;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.NonUnitStats;

import java.util.Objects;

public abstract sealed class Title permits GenericTitle, HeroTitle{
    @NotNull protected final String name;
    @NotNull protected final NonUnitStats stats;
    @NotNull protected final SkillLoadOut skills;
    @NotNull protected final TitleSlot slot;

    protected Title(@NotNull String name, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills, @NotNull TitleSlot slot) {
        this.name = Objects.requireNonNull(name);
        this.stats = Objects.requireNonNull(stats);
        this.skills = Objects.requireNonNull(skills);
        this.slot = Objects.requireNonNull(slot);
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull NonUnitStats getStats() {
        return stats;
    }

    public @NotNull SkillLoadOut getSkills() {
        return skills.copy();
    }

    public @NotNull TitleSlot getSlot() {
        return slot;
    }
    @Override
    public boolean equals(Object o) {
        return o instanceof Title t && name.equals(t.name) && slot.equals(t.slot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, slot);
    }

    @Override
    public String toString() {return name;}
}
