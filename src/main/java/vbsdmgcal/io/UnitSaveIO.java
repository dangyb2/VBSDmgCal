package vbsdmgcal.io;

import com.google.gson.*;
import vbsdmgcal.io.dto.UnitSave;
import vbsdmgcal.io.mapper.UnitSaveMapper;
import vbsdmgcal.model.unit.Unit;

import java.util.ArrayList;
import java.util.List;

public final class UnitSaveIO {
    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()          // keeps null equip slots in place
            .setPrettyPrinting()
            .create();

    private UnitSaveIO() {}

    // ── Serialize ─────────────────────────────────────────────

    public static String toJson(Unit u, Catalog catalog) {
        UnitSave save = UnitSaveMapper.toSave(u, catalog.newUnit(u.getTemplateId()));
        return GSON.toJson(save);
    }

    public static String toJson(List<Unit> units, Catalog catalog) {
        List<UnitSave> saves = units.stream()
                .map(u -> UnitSaveMapper.toSave(u, catalog.newUnit(u.getTemplateId())))
                .toList();
        return GSON.toJson(saves);
    }
    // ── Deserialize ───────────────────────────────────────────

    public static Unit fromJson(String json, Catalog catalog, LoadReport report) {
        UnitSave save = parse(json, UnitSave.class);
        return UnitSaveMapper.fromSave(save, catalog, report);
    }

    public static List<Unit> fromJsonList(String json, Catalog catalog, LoadReport report) {
        UnitSave[] saves = parse(json, UnitSave[].class);
        List<Unit> out = new ArrayList<>();
        for (UnitSave s : saves) {
            try {
                out.add(UnitSaveMapper.fromSave(s, catalog, report));
            } catch (RuntimeException e) {          // unknown templateId, newer version, etc.
                report.error("unit save", s == null ? "?" : s.templateId(), e);
            }
        }
        return out;
    }

    private static <T> T parse(String json, Class<T> type) {
        try {
            T result = GSON.fromJson(json, type);
            if (result == null) throw new IllegalArgumentException("Empty save data");
            return result;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Corrupt save data: " + e.getMessage(), e);
        }
    }

}


