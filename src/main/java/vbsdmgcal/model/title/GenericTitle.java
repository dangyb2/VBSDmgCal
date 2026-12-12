package vbsdmgcal.model.title;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.NonUnitStats;

import java.util.List;
import java.util.Objects;

public final class GenericTitle extends Title {
    private final int rank;
    public static final GenericTitle NONE_PREFIX = new GenericTitle(
            "Prefix",0,new NonUnitStats(),new SkillLoadOut(SkillSource.TITLE),TitleSlot.PREFIX);
    public static final GenericTitle NONE_SUFFIX = new GenericTitle(
            "Suffix",0,new NonUnitStats(),new SkillLoadOut(SkillSource.TITLE),TitleSlot.SUFFIX);
    public GenericTitle(@NotNull String name, int rank, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills, @NotNull TitleSlot slot) {
        super(name, stats, skills, slot);
        this.rank = rank;
    }
    public static int getMaxTitleRank(char growth) {
        return switch (Character.toUpperCase(growth)) {
            case 'F' -> 1;
            case 'E' -> 2;
            case 'D' -> 3;
            case 'C' -> 4;
            case 'B'-> 5;
            default -> 99;
        };
    }
    public static GenericTitle combine(@NotNull GenericTitle prefix, @NotNull GenericTitle suffix) {
        Objects.requireNonNull(prefix);
        Objects.requireNonNull(suffix);
        if (!prefix.getSlot().isPrefix()) {
            throw new IllegalArgumentException("Prefix must start with a prefix");
        }
        if (!suffix.getSlot().isSuffix()) {
            throw new IllegalArgumentException("Suffix must start with a suffix");
        }
        StringBuilder combinedName = new StringBuilder();
        if(!prefix.getName().equals("Prefix"))
            combinedName.append(prefix.getName()).append(" ");
        if(!suffix.getName().equals("Suffix"))
            combinedName.append(suffix.getName());
        if(combinedName.isEmpty())
            combinedName.append("None");
        NonUnitStats combinedStats = prefix.getStats().plus(suffix.getStats());
        SkillLoadOut combinedSkills = SkillLoadOut.combine(List.of(prefix.skills, suffix.skills));
            return new GenericTitle(combinedName.toString(),Math.max(prefix.getRank(),suffix.getRank()),combinedStats,combinedSkills,TitleSlot.COMBINED);
    }
    public int getRank() {
        return rank;
    }
}