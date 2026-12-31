package vbsdmgcal.model.title;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.Medal;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.NonUnitStats;

import java.util.List;
import java.util.Objects;

public final class GenericTitle extends Title {
    private final Medal fromMedal;
    public static final GenericTitle NONE_PREFIX = new GenericTitle(
            "Prefix",null,new NonUnitStats(),new SkillLoadOut(SkillSource.TITLE),TitleSlot.PREFIX);
    public static final GenericTitle NONE_SUFFIX = new GenericTitle(
            "Suffix",null,new NonUnitStats(),new SkillLoadOut(SkillSource.TITLE),TitleSlot.SUFFIX);
    public GenericTitle(@NotNull String name, Medal medal, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills, @NotNull TitleSlot slot) {
        super(name, stats, skills, slot);
        this.fromMedal = medal;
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
            return new GenericTitle(combinedName.toString(),null,combinedStats,combinedSkills,TitleSlot.COMBINED);
    }
    public Medal getMedal() {
        return fromMedal;
    }
    public int getRank(){
        return fromMedal == null ? 0 : fromMedal.rarity();
    }
}