package vbsdmgcal.io.dto;

import java.util.Map;

public record SkillEdits(Map<String, Integer> skills,
                         Map<String, Integer> slay,
                         Map<String, Integer> sap,
                         Map<String, Integer> dominate) {}