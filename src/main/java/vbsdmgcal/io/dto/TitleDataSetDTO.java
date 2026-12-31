package vbsdmgcal.io.dto;


import java.util.List;

public record TitleDataSetDTO(
        String id,
        String name,
        int medal,
        int pos,
        List<StatusDTO> status,
        Integer divine,
        String special,
        SkillDataDTO attach
) {}