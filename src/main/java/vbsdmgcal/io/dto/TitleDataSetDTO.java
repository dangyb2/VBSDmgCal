package vbsdmgcal.io.dto;

import java.util.List;

public record TitleDataSetDTO(
        String id,
        String name,
        int rank,
        int pos,
        List<StatusDTO> status,
        String special,
        SkillDataDTO attach        // single object, not an array
) {}