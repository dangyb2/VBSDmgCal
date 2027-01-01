package vbsdmgcal.io;

import com.google.gson.*;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.model.unit.Unit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FileManager {
    public static final String JSON_EXT = ".unit.json";

    private FileManager() {}

    private static final String TEAM_DIR = "Teammates";
    private static final Gson GSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();

    /** Saves the unit, plus one file per teammate in the Teammates folder that it points to. */
    public static void saveUnit(Unit unit, Path path, Catalog catalog) throws IOException {
        Path folder = path.toAbsolutePath().getParent();
        Path teamDir = teamDirFor(folder);

        JsonArray links = saveMembers(unit.getTeammates(), folder, teamDir, catalog);
        JsonArray legion = new JsonArray();
        for (List<Unit> division : unit.getOtherDivisions())
            legion.add(saveMembers(division, folder, teamDir, catalog));

        JsonObject json = toJson(unit, catalog);
        json.add("teammates", links);
        json.add("legion", legion);
        write(path, GSON.toJson(json));

        // If others use this unit as a teammate, give them the new version too.
        Path ownTeammateFile = teamDir.resolve(unit.getSaveId() + ".json");
        if (Files.exists(ownTeammateFile)) write(ownTeammateFile, GSON.toJson(toJson(unit, catalog)));
    }

    /** Loads the unit and the teammates it points to. A teammate that cannot be read is reported and left out. */
    public static Unit loadUnit(Path path, Catalog catalog, LoadReport report) throws IOException {
        String content = read(path);
        Unit unit = fromJson(content, catalog, report);

        JsonObject json = JsonParser.parseString(content).getAsJsonObject();
        Path folder = path.toAbsolutePath().getParent();
        // Missing keys mean the file was saved before teams or legions existed.
        unit.setTeammates(loadMembers(json.get("teammates"), Unit.MAX_TEAMMATES, folder, catalog, report));

        JsonElement legion = json.get("legion");
        if (legion != null && legion.isJsonArray()) {
            JsonArray saved = legion.getAsJsonArray();
            List<List<Unit>> divisions = new ArrayList<>();
            for (int i = 0; i < 2; i++)
                divisions.add(loadMembers(i < saved.size() ? saved.get(i) : null,
                        Unit.MAX_TEAMMATES + 1, folder, catalog, report));
            unit.setOtherDivisions(divisions);
        }
        return unit;
    }

    /** Writes one file per member and returns the links to them. */
    private static JsonArray saveMembers(List<Unit> members, Path folder, Path teamDir, Catalog catalog)
            throws IOException {
        JsonArray links = new JsonArray();
        for (Unit member : members) {
            Path file = teamDir.resolve(saveIdOf(member) + ".json");
            write(file, GSON.toJson(toJson(member, catalog)));
            // Forward slashes work on every OS.
            links.add(folder.relativize(file).toString().replace('\\', '/'));
        }
        return links;
    }

    private static List<Unit> loadMembers(JsonElement links, int max, Path folder, Catalog catalog, LoadReport report) {
        List<Unit> members = new ArrayList<>();
        if (links == null || !links.isJsonArray()) return members;
        for (JsonElement link : links.getAsJsonArray()) {
            if (members.size() == max) break;
            try {
                // A member's own team is not followed, so files cannot loop.
                members.add(fromJson(read(folder.resolve(link.getAsString())), catalog, report));
            } catch (IOException | RuntimeException e) {
                report.error("teammate", link.toString(), e);
            }
        }
        return members;
    }

    private static JsonObject toJson(Unit unit, Catalog catalog) {
        saveIdOf(unit);
        JsonObject json = JsonParser.parseString(UnitSaveIO.toJson(unit, catalog)).getAsJsonObject();
        json.addProperty("saveId", unit.getSaveId());
        return json;
    }

    private static Unit fromJson(String content, Catalog catalog, LoadReport report) {
        Unit unit = UnitSaveIO.fromJson(content, catalog, report);
        JsonElement id = JsonParser.parseString(content).getAsJsonObject().get("saveId");
        if (id != null && !id.isJsonNull()) unit.setSaveId(fileSafe(id.getAsString()));
        return unit;
    }

    /** Gives the unit a file name the first time, and keeps it even if the unit is renamed. */
    private static String saveIdOf(Unit unit) {
        if (unit.getSaveId() == null)
            unit.setSaveId(fileSafe(unit.getName()) + "_" + UUID.randomUUID().toString().substring(0, 8));
        return unit.getSaveId();
    }

    private static String fileSafe(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /** Attackers and Defenders share the Teammates folder beside them. Other folders get their own. */
    private static Path teamDirFor(Path folder) {
        String name = folder.getFileName() == null ? "" : folder.getFileName().toString();
        for (UnitRole role : UnitRole.values())
            if (name.equals(role.dir)) return folder.resolveSibling(TEAM_DIR);
        return folder.resolve(TEAM_DIR);
    }

    public static void saveUnits(List<Unit> units, Path path, Catalog catalog) throws IOException {
        write(path, UnitSaveIO.toJson(units, catalog));
    }

    public static List<Unit> loadUnits(Path path, Catalog catalog, LoadReport report) throws IOException {
        return UnitSaveIO.fromJsonList(read(path), catalog, report);
    }


    // ── Helpers ──────────────────────────────────────────────

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /** Writes to a temp file first, then moves it over the target, so a crash can't leave a half-written save. */
    private static void write(Path path, String content) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tmp = Files.createTempFile(parent, "save", ".tmp");
        try {
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);   // no-op after a successful move
        }
    }
}