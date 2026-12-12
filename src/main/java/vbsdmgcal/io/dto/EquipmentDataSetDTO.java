package vbsdmgcal.io.dto;


import java.util.List;

public record EquipmentDataSetDTO(
        String name,
        EquipTypeDTO equipType,
        List<StatusDTO> status,
        List<SkillDataDTO> attach) {
    public record EquipTypeDTO(int _id) {
    }
}