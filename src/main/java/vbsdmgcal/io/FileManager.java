package vbsdmgcal.io;

import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.model.unit.Unit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

public final class FileManager {
    public static final String JSON_EXT = ".unit.json";

    private FileManager() {}

    public static void saveUnit(Unit unit, Path path, Catalog catalog) throws IOException {
        write(path, UnitSaveIO.toJson(unit, catalog));
    }

    public static Unit loadUnit(Path path, Catalog catalog, LoadReport report) throws IOException {
        return UnitSaveIO.fromJson(read(path), catalog, report);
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