package vbsdmgcal.model.unit;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.equipment.EquipmentLoadOut;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.stats.UnitStats;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public class HeroUnit extends Unit {
    private @NotNull HeroTitle title;
    public HeroUnit(UnitTemplate template) {
        super(template);
        setTitle(HeroTitle.getNone(template.id()));
    }
    public HeroUnit(UnitTemplate template, @NotNull HeroTitle heroTitle) {
        super(template);
        Objects.requireNonNull(heroTitle);
        setTitle(heroTitle);
    }

    public HeroUnit(String templateId, String name, UnitStats baseStats, int cost, char growth, Set<Race> races, SkillLoadOut skills, SkillLoadOut leaderSkills, EquipmentLoadOut equipSlots, HeroTitle heroTitle) {
        super(templateId, name, baseStats, cost, growth, races, skills, leaderSkills, equipSlots);
        setTitle(heroTitle);
    }

    @Override
    public HeroUnit copy() {
        Set<Race> racesCopy = EnumSet.copyOf(this.races);
        HeroUnit res = new HeroUnit(templateId, name, baseStats,
                cost, growth, racesCopy, baseSkills.copy(), leaderSkills.copy(), equipSlots.copy(),title);
        copyStateTo(res);
        if(assistSkill!=null)
            res.setAssistSkill(assistSkill.copy());
        return res;
    }

    @Override
    public boolean isHero() {
        return true;
    }

    @Override
    public @NotNull HeroTitle getTitle() {
        return title;
    }
    @Override public boolean hasTitle(){
        return !this.getTitle().getName().equals(HeroTitle.NONE_NAME);
    }
    public void setTitle(@NotNull HeroTitle heroTitle) {
        Objects.requireNonNull(heroTitle);
        if(!heroTitle.getHeroId().equals(this.templateId))
            throw new IllegalArgumentException("Not this hero title");
        this.title = heroTitle;
    }

}
