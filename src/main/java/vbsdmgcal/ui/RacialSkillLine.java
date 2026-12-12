package vbsdmgcal.ui;

import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.race.RacialSkillType;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillSource;

import java.util.function.Consumer;

public final class RacialSkillLine extends SkillLine {
    private final Race race;
    private final RacialSkillType type;

    public RacialSkillLine(Race race, RacialSkillType type, SkillSource skillSource,
                           int initial, Consumer<SkillLine> onRemove) {
        super(skillSource, race + " " + type, Skill.DEFAULT_CAP, initial, onRemove);
        this.race = race;
        this.type = type;
    }

    public Race getRace() { return race; }

    public RacialSkillType getType() { return type; }
}