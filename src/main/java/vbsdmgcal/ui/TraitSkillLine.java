package vbsdmgcal.ui;

import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.skill.TraitSkillType;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillSource;

import java.util.function.Consumer;

public final class TraitSkillLine extends SkillLine {
    private final Trait trait;
    private final TraitSkillType type;

    public TraitSkillLine(Trait trait, TraitSkillType type, SkillSource skillSource,
                          int initial, Consumer<SkillLine> onRemove) {
        super(skillSource, trait + " " + type, Skill.DEFAULT_CAP, initial, onRemove);
        this.trait = trait;
        this.type = type;
    }

    public Trait getTrait() { return trait; }

    public TraitSkillType getType() { return type; }
}