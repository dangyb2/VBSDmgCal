package vbsdmgcal.io.dto;


import java.util.List;

public record UnitDataSetDTO(
        String id,
        String name,
        int cost,
        char growth,
        String tribe,
        String special,
        StatBaseDTO basic,
        List<SkillDataDTO> skillBase,
        List<SkillDataDTO> leader,
        int equipSlot1Id,
        int equipSlot2Id
) {}
