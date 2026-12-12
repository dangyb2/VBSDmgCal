package vbsdmgcal.io.dto;
import java.util.List;

public record HeroDataSetDTO(
        String unitId,
        String name,
        TitleListsDTO titleLists
) {
    public record TitleListsDTO(List<String> prefix, List<String> suffix) {}
}