package vbsdmgcal.model.title;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.Medal;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.NonUnitStats;
import vbsdmgcal.model.trait.MoonCycle;

import java.util.List;
import java.util.Objects;

public final class GenericTitle extends Title {
    private final Medal fromMedal;
    private final MoonCycle moonCycle;
    public static final GenericTitle NONE_PREFIX = new GenericTitle(
            "Prefix",null,new NonUnitStats(),MoonCycle.NONE,new SkillLoadOut(SkillSource.TITLE),TitleSlot.PREFIX);
    public static final GenericTitle NONE_SUFFIX = new GenericTitle(
            "Suffix",null,new NonUnitStats(),MoonCycle.NONE,new SkillLoadOut(SkillSource.TITLE),TitleSlot.SUFFIX);
    public GenericTitle(@NotNull String name, Medal medal, @NotNull NonUnitStats stats,@NotNull MoonCycle moonCycle, @NotNull SkillLoadOut skills, @NotNull TitleSlot slot) {
        super(name, stats, skills, slot);
        this.fromMedal = medal;
        this.moonCycle = Objects.requireNonNull(moonCycle);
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
        return new GenericTitle(combinedName.toString(), null, combinedStats,
                MoonCycle.NONE, combinedSkills, TitleSlot.COMBINED);
    }

    public Medal getMedal() {
        return fromMedal;
    }
    public int getRank(){
        return fromMedal == null ? -1 : fromMedal.rarity();
    }

    public MoonCycle getMoonCycle() {
        return moonCycle;
    }
}