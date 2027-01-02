package vbsdmgcal.io.dto;

import java.util.List;

public record TerrainDTO(String id, String name, List<Integer> effect, int wall) {}
