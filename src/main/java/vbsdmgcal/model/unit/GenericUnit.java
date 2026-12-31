package vbsdmgcal.model.unit;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.Medal;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.equipment.EquipmentLoadOut;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.TitleSlot;
import vbsdmgcal.model.stats.UnitStats;

public class GenericUnit extends Unit {
    private @NotNull GenericTitle prefix, suffix, title;

    public GenericUnit(@NotNull UnitTemplate template) {
        super(template);
        init(GenericTitle.NONE_PREFIX, GenericTitle.NONE_SUFFIX);
    }

    public GenericUnit(@NotNull UnitTemplate template, @NotNull GenericTitle prefix, @NotNull GenericTitle suffix) {
        super(template);
        init(prefix, suffix);
    }

    public GenericUnit(@NotNull String templateId, @NotNull String name, @NotNull MoonCycle moonCycle1, @NotNull MoonCycle moonCycle2, @NotNull UnitClass unitClass, @NotNull UnitStats baseStats, int cost, char growth,
                       @NotNull Set<Race> races, @NotNull SkillLoadOut skills, @NotNull SkillLoadOut leaderSkills,
                       @NotNull EquipmentLoadOut equipSlots, @NotNull GenericTitle prefix, @NotNull GenericTitle suffix) {
        super(templateId, name, moonCycle1, moonCycle2, unitClass, baseStats, cost, growth, races, skills, leaderSkills, equipSlots);
        init(prefix, suffix);
    }

    @Override
    public GenericUnit copy() {

        Set<Race> racesCopy = EnumSet.copyOf(this.races);
        GenericUnit res = new GenericUnit(templateId, name, moonCycle1, moonCycle2,unitClass, baseStats, cost, growth, racesCopy, baseSkills.copy(), leaderSkills.copy(), equipSlots.copy(), prefix, suffix);
        copyStateTo(res);
        if(assistSkill!=null)
            res.setAssistSkill(assistSkill.copy());
        return res;
    }

    @Override
    public boolean isHero() {
        return false;
    }

    private void init(GenericTitle prefix, GenericTitle suffix) {
        validateTitle(prefix, TitleSlot.PREFIX);
        validateTitle(suffix, TitleSlot.SUFFIX);
        this.prefix = prefix;
        this.suffix = suffix;
        this.title = GenericTitle.combine(prefix, suffix);
    }

    public @NotNull GenericTitle getPrefix() {
        return prefix;
    }

    public void setPrefix(@NotNull GenericTitle prefix) {
        validateTitle(prefix, TitleSlot.PREFIX);
        this.prefix = prefix;
        this.title = GenericTitle.combine(prefix, suffix);
    }

    public @NotNull GenericTitle getSuffix() {
        return suffix;
    }


    public void setSuffix(@NotNull GenericTitle suffix) {
        validateTitle(suffix, TitleSlot.SUFFIX);
        this.suffix = suffix;
        this.title = GenericTitle.combine(prefix, suffix);
    }

    private void validateTitle(@NotNull GenericTitle t, TitleSlot expected) {
        Objects.requireNonNull(t);
        boolean fits = expected == TitleSlot.PREFIX ? t.getSlot().isPrefix()
                : t.getSlot().isSuffix();
        if (!fits) {
            throw new IllegalArgumentException(
                    t + " cannot be used as a " + (expected == TitleSlot.PREFIX ? "prefix" : "suffix"));
        }
        if (t.getRank() > Medal.getMaxTitleRank(growth)) {
            throw new IllegalArgumentException(
                    t + " rank " + t.getRank() + " exceeds max rank for growth " + growth);
        }
    }

    @Override
    public @NotNull GenericTitle getTitle() {
        return title;
    }
    @Override
    public @NotNull MoonCycle getMoonCycle1() {
        MoonCycle m = prefix.getMoonCycle();
        return m != MoonCycle.NONE ? m : super.getMoonCycle1();
    }
    @Override
    public @NotNull MoonCycle getMoonCycle2() {
        MoonCycle m = suffix.getMoonCycle();
        return m != MoonCycle.NONE ? m : super.getMoonCycle2();
    }
    @Override
    public boolean hasTitle() {
        return suffix != GenericTitle.NONE_SUFFIX || prefix != GenericTitle.NONE_PREFIX;
    }
}
