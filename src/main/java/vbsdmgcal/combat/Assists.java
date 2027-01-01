package vbsdmgcal.combat;

import vbsdmgcal.model.skill.AssistSkill;
import vbsdmgcal.model.skill.AssistSkillInstance;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.unit.Unit;

import java.util.ArrayList;
import java.util.List;

/** Hands out the assist skills of a legion before a calculation. */
public final class Assists {

    private Assists() {}

    /**
     * @param divisions the legion's divisions
     * @return copies of the units, with the assist skills they receive
     */
    static List<List<Unit>> apply(List<List<Unit>> divisions) {
        List<List<Unit>> out = divisions.stream()
                .map(d -> d.stream().map(Unit::copy).toList())
                .toList();

        for (List<Unit> division : divisions) {
            Unit assisting = division.stream()
                    .filter(u -> u.isAssisting() && !u.getAssistSkill().isNone())
                    .findFirst().orElse(null);
            if (assisting == null) continue;

            AssistSkillInstance assist = assisting.getAssistSkill();
            Skill skill = assist.getSkill();
            int value = value(assist, totalWis(division));

            for (List<Unit> receiving : out) {
                if (skill.scope() == Skill.Scope.SELF) {
                    receiving.forEach(u -> u.grant(skill, value));
                } else {
                    receiving.stream().filter(Unit::isLeader).findFirst()
                            .ifPresent(u -> u.grant(skill, value));
                }
            }
        }
        return out;
    }

    /** WIS from gear and titles counts; skills and Equipment Boost do not. */
    public static int totalWis(List<Unit> division) {
        return division.stream().mapToInt(u -> u.totalStats().wis()).sum();
    }

    /** What an assist skill is worth when the division has this much WIS. */
    public static int value(AssistSkillInstance assist, int divisionWis) {
        Skill skill = assist.getSkill();
        if (skill.cap <= 1) return 1; // on/off
        return Math.min(Math.min(AssistSkill.ASSIST_SKILL_CAP, skill.cap), assist.getLevel() + (int) Math.sqrt(divisionWis));
    }

    static List<Unit> division(Unit first, List<Unit> rest) {
        List<Unit> out = new ArrayList<>();
        out.add(first);
        out.addAll(rest);
        return out;
    }
}
