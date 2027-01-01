package vbsdmgcal.io.dto;

import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.trait.Race;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record UnitSave(
        int version,
        String templateId,
        String name,
        MoonCycle moonCycle1,
        MoonCycle moonCycle2,
        UnitClass unitClass,
        Integer exp,
        Integer valor,
        Integer magnitude,
        Integer cost,
        Set<Race> races,
        StatBonus bonus,
        Boolean leader,
        AssistSave assistSkill,
        SkillEdits baseSkillEdits,
        List<String> equips,
        String prefix,
        String suffix,
        String heroTitle,
        Boolean assisting
) {
    public record SkillEdits(
            Map<String, Integer> skills,
            Map<String, Integer> slay,
            Map<String, Integer> sap,
            Map<String, Integer> dominate,
            Map<String, Integer> boost,
            Map<String, Integer> command) {
    }

    public record AssistSave(String skill, int level) {
    }

}