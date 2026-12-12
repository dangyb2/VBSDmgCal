package vbsdmgcal.ui;

import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillSource;

import java.util.function.Consumer;

public final class NormalSkillLine extends SkillLine {
    private final Skill skill;

    public NormalSkillLine(Skill skill, SkillSource skillSource, int initial,
                           Consumer<SkillLine> onRemove) {
        super(skillSource, skill.toString(), skill.cap, initial, onRemove);
        this.skill = skill;
    }

    public Skill getSkill() {
        return skill;
    }
}
