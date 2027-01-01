package vbsdmgcal.io.dto;


import java.util.List;

public record UnitDataSetDTO(
        String id,
        String name,
        List<Integer> divine,
        int job,
        int cost,
        char growth,
        String tribe,
        String special,
        StatBaseDTO basic,
        List<SkillDataDTO> skillBase,
        List<SkillDataDTO> leader,
        List<SkillDataDTO> assist,
        List<Integer> equipID
) {}