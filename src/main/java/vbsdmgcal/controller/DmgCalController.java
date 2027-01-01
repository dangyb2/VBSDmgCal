package vbsdmgcal.controller;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.converter.IntegerStringConverter;
import org.jetbrains.annotations.NotNull;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.combat.AllyBuffs;
import vbsdmgcal.combat.Assists;
import vbsdmgcal.model.skill.AssistSkillInstance;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.controller.unitdialouge.UnitDialogueController;
import vbsdmgcal.io.FileManager;
import vbsdmgcal.io.UnitRole;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.unit.*;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.io.Catalog;
import vbsdmgcal.io.LoadReport;
import vbsdmgcal.ui.IconCombo;
import vbsdmgcal.ui.SourceStyle;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class DmgCalController {
    private static final int MIN_TURNS = 1, MAX_TURNS = 10;

    private final ObservableList<Unit> attackerList = FXCollections.observableArrayList();
    private final ObservableList<Unit> defenderList = FXCollections.observableArrayList();
    @FXML
    private MenuItem divisionMenuItem;
    @FXML
    private ListView<Unit> attackerView;
    @FXML
    private ListView<Unit> defenderView;
    @FXML
    private Button editAttackerB, dupAttackerB, removeAttackerB;
    @FXML
    private Button editDefenderB, dupDefenderB, removeDefenderB;
    @FXML
    private Button calB;
    @FXML
    private MenuItem saveMenuItem, saveAsMenuItem, saveAllMenuItem;
    @FXML private Spinner<Integer> numberOfTurnsSpinner;
    @FXML
    private Button timeOfDayBtn;
    @FXML
    private ComboBox<MoonCycle> moonCombo;
    private TimeOfDay timeOfDay = TimeOfDay.NONE;
    private static final Map<String, Image> ICON_CACHE = new ConcurrentHashMap<>();
    private final File defaultDir = new File(System.getProperty("user.dir"));
    private Catalog catalog;
    /** Snapshot of the selected units. Only one of the two lists can have a selection at a time. */
    private List<Unit> selectedUnits() {
        List<Unit> defenders = defenderView.getSelectionModel().getSelectedItems();
        return List.copyOf(defenders.isEmpty()
                ? attackerView.getSelectionModel().getSelectedItems()
                : defenders);
    }

    private void showNoUnit() {
        DmgCalApplication.showAlert("No unit selected", "Please select one or more units to save.");
    }
    private static void setupIntSpinner(Spinner<Integer> spinner) {
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(DmgCalController.MIN_TURNS, DmgCalController.MAX_TURNS, 1));
        spinner.setEditable(true);
        spinner.getEditor().setTextFormatter(new TextFormatter<>(
                new IntegerStringConverter(), 1,
                c -> {
                    String next = c.getControlNewText();
                    if (next.isEmpty()) return c;                       // allow clearing mid-edit
                    if (!next.matches("\\d{1,9}")) return null;         // digits only, no overflow
                    int v = Math.clamp(Long.parseLong(next), DmgCalController.MIN_TURNS, DmgCalController.MAX_TURNS);
                    String fixed = String.valueOf(v);
                    if (fixed.equals(next)) return c;
                    c.setRange(0, c.getControlText().length());         // replace the whole text
                    c.setText(fixed);
                    c.selectRange(fixed.length(), fixed.length());      // caret at the end
                    return c;
                }));
    }
    public void initialize() {
        attackerView.setItems(attackerList);
        defenderView.setItems(defenderList);
        // Ctrl/Shift-click to select several units (for Save, Duplicate, Remove).
        attackerView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        defenderView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        ObservableList<Unit> a = attackerView.getSelectionModel().getSelectedItems();
        ObservableList<Unit> d = defenderView.getSelectionModel().getSelectedItems();
        divisionMenuItem.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !fitsDivision(a.size()) && !fitsDivision(d.size()),
                a, d));
        // --- BINDINGS FOR ATTACKER BUTTONS ---
        BooleanBinding noAttackerSelected = bindPanelButtons(attackerView, dupAttackerB, editAttackerB, removeAttackerB);
        BooleanBinding noDefenderSelected = bindPanelButtons(defenderView, dupDefenderB, editDefenderB, removeDefenderB);
        calB.disableProperty().bind(
                new BooleanBinding() {
                    {
                        super.bind(attackerView.getItems(), defenderView.getItems());
                    }

                    @Override
                    protected boolean computeValue() {
                        return attackerView.getItems().isEmpty() || defenderView.getItems().isEmpty();
                    }
                }
        );

        saveMenuItem.disableProperty().bind(noAttackerSelected.and(noDefenderSelected));
        saveAsMenuItem.disableProperty().bind(noAttackerSelected.and(noDefenderSelected));

        saveAllMenuItem.disableProperty().bind(
                new BooleanBinding() {
                    {
                        super.bind(attackerView.getItems(), defenderView.getItems());
                    }

                    @Override
                    protected boolean computeValue() {
                        return attackerView.getItems().isEmpty() && defenderView.getItems().isEmpty();
                    }
                }
        );

        // --- SELECTION LOGIC (Keep it unambiguous for Saving) ---
        attackerView.getSelectionModel().selectedItemProperty().addListener((_, _, newVal) -> {
            if (newVal != null) defenderView.getSelectionModel().clearSelection();
        });

        defenderView.getSelectionModel().selectedItemProperty().addListener((_, _, newVal) -> {
            if (newVal != null) attackerView.getSelectionModel().clearSelection();
        });

        // --- DOUBLE CLICK TO EDIT ---
        attackerView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && !attackerView.getSelectionModel().isEmpty()) onEditAttackerClick();
        });
        defenderView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && !defenderView.getSelectionModel().isEmpty()) onEditDefenderClick();
        });
        attackerView.setCellFactory(_ -> createUnitCell());
        defenderView.setCellFactory(_ -> createUnitCell());
        IconCombo.setup(moonCombo, MoonCycle.NONE, MoonCycle.values(), MoonCycle::getIconPath);
        setupIntSpinner(numberOfTurnsSpinner);
        numberOfTurnsSpinner.setEditable(true);
        numberOfTurnsSpinner.getEditor().setTextFormatter(new TextFormatter<>(
                new IntegerStringConverter(), MIN_TURNS,
                c -> {
                    String next = c.getControlNewText();
                    if (next.isEmpty()) return c;                       // allow clearing mid-edit
                    if (!next.matches("\\d{1,9}")) return null;         // digits only, no overflow
                    int v = Math.clamp(Long.parseLong(next), MIN_TURNS, MAX_TURNS);
                    String fixed = String.valueOf(v);
                    if (fixed.equals(next)) return c;
                    c.setRange(0, c.getControlText().length());         // replace the whole text
                    c.setText(fixed);
                    c.selectRange(fixed.length(), fixed.length());      // caret at the end
                    return c;
                }));
        moonCombo.setValue(MoonCycle.NONE);
        setupTimeOfDayButton();
        Platform.runLater(() -> {
            Stage stage = (Stage) attackerView.getScene().getWindow();
            stage.setWidth(1366);
            stage.setHeight(768);
            stage.centerOnScreen();
        });
    }
    private static Unit findAssistingUnit(Unit unit) {
        if (unit.isAssisting()) return unit;
        for (Unit mate : unit.getTeammates()) {
            if (mate.isAssisting()) return mate;
        }
        for (Unit member : unit.getLegionMembers()) {
            if (member.isAssisting()) return member;
        }
        return null;
    }
    private ListCell<Unit> createUnitCell() {
        return new ListCell<>() {
            { getStyleClass().add("unit-cell"); }

            @Override
            protected void updateItem(Unit unit, boolean empty) {
                super.updateItem(unit, empty);
                if (empty || unit == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                HBox header = new HBox(4);
                header.setAlignment(Pos.CENTER_LEFT);

                if (unit.isLeader()) {
                    Label star = new Label("★");
                    star.getStyleClass().add("leader-star");
                    header.getChildren().add(star);
                }

                Label name = new Label(unit.getName());
                name.getStyleClass().add("unit-name");
                if (unit.isAssisting()) {
                    name.getStyleClass().add("source-assist");
                }
                header.getChildren().add(name);

                TextFlow loadout = new TextFlow();
                int teammates = unit.getTeammates().size();
                int legion = unit.getLegionMembers().size();
                if (legion > 0) {
                    Text others = new Text(" +" + legion + " in other divisions ");
                    others.getStyleClass().add("loadout-text");
                    others.setStyle("-fx-fill: #8fc7ff;");
                    loadout.getChildren().add(others);
                }
                if (teammates > 0) {
                    Text team = new Text("+" + teammates + (teammates == 1 ? " teammate" : " teammates"));
                    team.getStyleClass().add("loadout-text");
                    team.setStyle("-fx-fill: #8fc7ff;");
                    loadout.getChildren().add(team);
                }
                if (unit.hasTitle())
                    addSegment(loadout, unit.getTitle().getName(), SkillSource.TITLE);
                for (Equipment equipment : unit.getEquips())
                    if (!equipment.isNone())
                        addSegment(loadout, equipment.name(), SkillSource.EQUIPMENT);

                Unit assistingUnit = findAssistingUnit(unit);
                if (assistingUnit != null) {
                    AssistSkillInstance assist = assistingUnit.getAssistSkill();
                    if (!assist.isNone()) {
                        int value = assist.getCap() <= 1
                                ? assist.getLevel()
                                : Assists.value(assist, divisionWis(unit, assistingUnit));
                        addAssistSegment(loadout, assist.getSkill() + " " + value);
                    }
                }

                VBox info = new VBox(3, header, getStatsBox(unit), loadout);
                info.prefWidthProperty().bind(widthProperty().subtract(20));
                setGraphic(info);
                setText(null);
            }
        };
    }
    private static int divisionWis(Unit main, Unit assistingUnit) {
        if (assistingUnit == main || main.getTeammates().contains(assistingUnit)) {
            return main.totalStats().wis() + Assists.totalWis(main.getTeammates());
        }
        for (List<Unit> div : main.getOtherDivisions()) {
            if (div.contains(assistingUnit)) {
                return Assists.totalWis(div);
            }
        }
        return 0;
    }

    public static void addAssistSegment(TextFlow flow, String text) {
        if (!flow.getChildren().isEmpty()) {
            Text sep = new Text(" · ");
            sep.getStyleClass().add("loadout-sep");
            flow.getChildren().add(sep);
        }
        Text t = new Text(text);
        t.getStyleClass().addAll("loadout-text", "source-assist");
        flow.getChildren().add(t);
    }
    private void setupTimeOfDayButton() {
        ImageView iconView = new ImageView();
        iconView.setFitWidth(18);
        iconView.setFitHeight(18);
        iconView.setPreserveRatio(true);
        iconView.setSmooth(true);

        Runnable refresh = () -> {
            boolean isNone = (timeOfDay == null || timeOfDay == TimeOfDay.NONE);
            if (isNone) {
                if (!timeOfDayBtn.getStyleClass().contains("empty-slot")) {
                    timeOfDayBtn.getStyleClass().add("empty-slot");
                }
                timeOfDayBtn.setGraphic(null);
                timeOfDayBtn.setText("—");
                timeOfDayBtn.setTooltip(new Tooltip("Time of Day: None (Left-click: cycle, Right-click: clear)"));
            } else {
                timeOfDayBtn.getStyleClass().remove("empty-slot");
                Image img = loadIcon(timeOfDay.getIconPath());
                if (img != null) {
                    iconView.setImage(img);
                    timeOfDayBtn.setGraphic(iconView);
                    timeOfDayBtn.setText(null);
                } else {
                    timeOfDayBtn.setGraphic(null);
                    timeOfDayBtn.setText(timeOfDay.name().substring(0, 1));
                }
                timeOfDayBtn.setTooltip(new Tooltip(timeOfDay + " (Left-click: next, Right-click: clear)"));
            }
        };

        refresh.run();

        timeOfDayBtn.setOnAction(_ -> {
            List<TimeOfDay> valid = List.of(TimeOfDay.DAY, TimeOfDay.NIGHT);
            int idx = valid.indexOf(timeOfDay);
            timeOfDay = valid.get((idx + 1) % valid.size());
            refresh.run();
        });

        // Right-click: reset straight to NONE
        timeOfDayBtn.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.SECONDARY) {
                timeOfDay = TimeOfDay.NONE;
                refresh.run();
                e.consume();
            }
        });
    }

    private static Image loadIcon(String path) {
        if (path == null) return null;
        return ICON_CACHE.computeIfAbsent(path, p -> {
            var stream = DmgCalController.class.getResourceAsStream(p);
            return stream != null ? new Image(stream, 0, 0, true, true) : null;
        });
    }
    private static void addSegment(TextFlow flow, String text, SkillSource source) {
        if (!flow.getChildren().isEmpty()) {
            Text sep = new Text(" · ");
            sep.getStyleClass().add("loadout-sep");
            flow.getChildren().add(sep);
        }
        Text t = new Text(text);
        t.getStyleClass().addAll("loadout-text", SourceStyle.of(source));
        flow.getChildren().add(t);
    }
    private static @NotNull HBox getStatsBox(Unit unit) {
        UnitStats stats = AllyBuffs.stats(unit);
        return new HBox(
                statLabel("HP " + stats.hp() + " · ", "stat-hp"),
                statLabel("ATK " + stats.atk() + " · ", "stat-atk"),
                statLabel("DEF " + stats.def() + " · ", "stat-def"),
                statLabel("SPD " + stats.spd() + " · ", "stat-spd"),
                statLabel("WIS " + stats.wis(), "stat-wis"));
    }

    private static Label statLabel(String text, String colorClass) {
        Label l = new Label(text);
        l.getStyleClass().addAll("stat", colorClass);
        return l;
    }

    // ─── ATTACKER / DEFENDER ACTIONS ─────────────────────────────────────────
    @FXML private void onAddAttackerClick()       { showDialog(true); }
    @FXML private void onEditAttackerClick()      { editSelected(true); }
    @FXML private void onDuplicateAttackerClick() { duplicateSelected(true); }
    @FXML private void onRemoveAttackerClick()    { removeSelected(true); }

    @FXML private void onAddDefenderClick()       { showDialog(false); }
    @FXML private void onEditDefenderClick()      { editSelected(false); }
    @FXML private void onDuplicateDefenderClick() { duplicateSelected(false); }
    @FXML private void onRemoveDefenderClick()    { removeSelected(false); }

    private ListView<Unit> viewFor(boolean isAttacker) {
        return isAttacker ? attackerView : defenderView;
    }

    private ObservableList<Unit> listFor(boolean isAttacker) {
        return isAttacker ? attackerList : defenderList;
    }

    /** Enables the panel's buttons from its selection; returns the "nothing selected" binding. */
    private static BooleanBinding bindPanelButtons(ListView<Unit> view, Button dup, Button edit, Button remove) {
        ObservableList<Unit> selected = view.getSelectionModel().getSelectedItems();
        BooleanBinding none = Bindings.isEmpty(selected);
        dup.disableProperty().bind(none);
        edit.disableProperty().bind(Bindings.size(selected).isNotEqualTo(1));   // editing is one unit at a time
        remove.disableProperty().bind(none);
        return none;
    }

    private void editSelected(boolean isAttacker) {
        List<Unit> selected = viewFor(isAttacker).getSelectionModel().getSelectedItems();
        if (selected.size() == 1) showDialog(selected.getFirst(), isAttacker);
    }

    private void duplicateSelected(boolean isAttacker) {
        for (Unit u : List.copyOf(viewFor(isAttacker).getSelectionModel().getSelectedItems())) {
            Unit copy = u.copy();       // same teammates
            copy.setSaveId(null);       // but its own identity
            listFor(isAttacker).add(copy);
        }
    }

    private void removeSelected(boolean isAttacker) {
        listFor(isAttacker).removeAll(List.copyOf(viewFor(isAttacker).getSelectionModel().getSelectedItems()));
    }

    private static boolean fitsDivision(int size) {
        return size >= 2 && size <= Unit.MAX_TEAMMATES + 1;
    }

    @FXML
    private void onMakeDivisionClick() {
        List<Unit> selected = selectedUnits();
        if (!fitsDivision(selected.size())) return;
        makeDivision(selected);
        attackerView.refresh();
        defenderView.refresh();
    }

    public List<Unit> unitsOn(boolean isAttacker) {
        return List.copyOf(listFor(isAttacker));
    }

    /**
     * Opens the unit dialog for a teammate.
     *
     * @param teammate the teammate to edit, or null to create one
     * @param done     receives the result if the user confirms
     */
    public void editTeammate(Window owner, Unit teammate, boolean isAttacker, Consumer<Unit> done) {
        try {
            Unit old = teammate != null ? teammate : newBlankUnit();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/UnitDialog.fxml"));
            Region root = loader.load();
            root.setPrefWidth(800);                       // no teammates column
            UnitDialogueController udc = loader.getController();
            udc.setup(isAttacker);
            udc.openTeammate(old.copy(), this, done);
            Stage stage = DmgCalApplication.showDialog(root, "Teammate: " + old.getName());
            stage.initOwner(owner);
            stage.showAndWait();
        } catch (Exception e) {
            handleError(e);
        }
    }

    /** Puts {@code newUnit} wherever {@code oldUnit} is, in both lists and in every team. */
    public void replaceUnit(Unit oldUnit, Unit newUnit) {
        for (ObservableList<Unit> list : List.of(attackerList, defenderList)) {
            int i = list.indexOf(oldUnit);
            if (i >= 0) list.set(i, newUnit);
        }
        for (ObservableList<Unit> list : List.of(attackerList, defenderList))
            for (Unit u : list)
            {
                u.setTeammates(u.getTeammates().stream().map(t -> t == oldUnit ? newUnit : t).toList());
                u.setOtherDivisions(u.getOtherDivisions().stream()
                        .map(d -> d.stream().map(t -> t == oldUnit ? newUnit : t).toList())
                        .toList());
            }
        attackerView.refresh();
        defenderView.refresh();
    }

    /**
     * After loading, a teammate that is also in the list becomes that same unit again, and units
     * pointing to the same file share one object, so that an edit reaches every team.
     */
    private static void linkTeammates(List<Unit> list) {
        Map<String, Unit> bySaveId = new HashMap<>();
        for (Unit u : list)
            if (u.getSaveId() != null) bySaveId.putIfAbsent(u.getSaveId(), u);
        for (Unit u : list) {
            u.setTeammates(linked(u, u.getTeammates(), bySaveId));
            u.setOtherDivisions(u.getOtherDivisions().stream().map(d -> linked(u, d, bySaveId)).toList());
        }
    }

    private static List<Unit> linked(Unit owner, List<Unit> members, Map<String, Unit> bySaveId) {
        return members.stream()
                .map(t -> t.getSaveId() == null ? t : bySaveId.computeIfAbsent(t.getSaveId(), _ -> t))
                .filter(t -> t != owner)
                .distinct()
                .toList();
    }

    /** Gives each unit all the others as teammates. */
    private void makeDivision(List<Unit> members) {
        if (members.stream().anyMatch(u -> !u.getTeammates().isEmpty())) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "This replaces the teammates these units already have.");
            confirm.initOwner(getStage());
            DmgCalApplication.theme(confirm);
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        for (Unit member : members)
            member.setTeammates(members.stream().filter(u -> u != member).toList());
    }

    public List<Unit> loadTeammates(Window owner) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select teammate files");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Unit and teammate files", "*.attacker", "*.defender", "*.json"));
        if (defaultDir.exists()) fc.setInitialDirectory(defaultDir);

        List<File> files = fc.showOpenMultipleDialog(owner);
        List<Unit> units = new ArrayList<>();
        if (files == null) return units;
        LoadReport report = new LoadReport();
        for (File f : files) {
            try {
                Unit teammate = FileManager.loadUnit(f.toPath(), catalog, report);
                teammate.setTeammates(List.of());
                teammate.setOtherDivisions(List.of(List.of(), List.of()));
                units.add(teammate);
            } catch (IOException | RuntimeException e) {
                report.error("file", f.getName(), e);
            }
        }
        showReport(report);
        return units;
    }

    // ─── SHARED ACTIONS ─────────────────────────────────────────────────────
    @FXML
    private void onCalculateButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Table.fxml"));
            Parent root = loader.load();
            TableController tableController = loader.getController();
            tableController.updateDamagePotential(attackerView.getItems(), defenderView.getItems(), timeOfDay,
                    moonCombo.getValue(), numberOfTurnsSpinner.getValue());
            Stage stage = new Stage();
            stage.setTitle("Damage Potential Table");
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (Exception e) {
            handleError(e);
        }
    }

    private void saveUnitTo(Unit unit, Path path) {
        try {
            FileManager.saveUnit(unit, path, catalog);
        } catch (IOException | RuntimeException e) {
            DmgCalApplication.showAlert("Save failed", e.getMessage());
        }
    }

    /** Saves every selected unit into the default Attackers/Defenders folder. */
    public void onSaveButtonClick() {
        List<Unit> units = selectedUnits();
        if (units.isEmpty()) {
            showNoUnit();
            return;
        }
        UnitRole role = selectedRole();
        saveUnitsToDir(units, role, defaultDir.toPath().resolve(role.dir));
    }

    /** One unit: pick a file name. Several units: pick a folder, files are named after the units. */
    public void onSaveAsButtonClick() {
        List<Unit> units = selectedUnits();
        if (units.isEmpty()) {
            showNoUnit();
            return;
        }
        UnitRole role = selectedRole();

        if (units.size() > 1) {
            DirectoryChooser dc = new DirectoryChooser();
            dc.setTitle("Save " + units.size() + " Units To Folder");
            if (defaultDir.exists()) dc.setInitialDirectory(defaultDir);
            File dir = dc.showDialog(getStage());
            if (dir != null) saveUnitsToDir(units, role, dir.toPath());
            return;
        }
        Unit unit = units.getFirst();

        FileChooser fc = new FileChooser();
        fc.setTitle("Save Unit As");
        fc.setInitialFileName(fileSafe(unit.getName()) + role.ext);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(role.filterLabel, role.filterPattern()));

        File file = fc.showSaveDialog(getStage());
        if (file == null) return;
        String p = file.getAbsolutePath();
        if (!p.endsWith(role.ext)) p += role.ext;
        saveUnitTo(unit, Path.of(p));
    }

    private UnitRole selectedRole() {
        return defenderView.getSelectionModel().getSelectedItems().isEmpty()
                ? UnitRole.ATTACKER : UnitRole.DEFENDER;
    }

    private void saveUnitsToDir(List<Unit> units, UnitRole role, Path dir) {
        Set<Path> used = new HashSet<>();
        List<String> failed = new ArrayList<>();
        for (Unit u : units) {
            Path p = uniquePath(dir, fileSafe(u.getName()), role.ext, used);
            try {
                FileManager.saveUnit(u, p, catalog);
            } catch (IOException | RuntimeException e) {
                failed.add(u.getName() + ": " + e);
            }
        }
        if (!failed.isEmpty()) DmgCalApplication.showAlert("Some units failed to save", String.join("\n", failed));
    }

    /** Units can share a name; "Goblin", "Goblin_2", ... so they don't overwrite each other in one batch. */
    private static Path uniquePath(Path dir, String base, String ext, Set<Path> used) {
        Path p = dir.resolve(base + ext);
        for (int n = 2; !used.add(p); n++)
            p = dir.resolve(base + "_" + n + ext);
        return p;
    }

    public void onSaveAllButtonClick() {
        saveAll(attackerList, UnitRole.ATTACKER);
        saveAll(defenderList, UnitRole.DEFENDER);
    }

    private void saveAll(List<Unit> units, UnitRole role) {

        List<String> failed = new ArrayList<>();
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            Path p = defaultDir.toPath().resolve(role.dir)
                    .resolve(String.format("%02d_%s%s", i + 1, fileSafe(u.getName()), role.ext));
            try {
                FileManager.saveUnit(u, p, catalog);
            } catch (IOException | RuntimeException e) {
                failed.add(u.getName() + ": " + e);
            }
        }
        if (!failed.isEmpty()) DmgCalApplication.showAlert("Some units failed to save", String.join("\n", failed));
    }

    @FXML
    private void onLoadFolderClick() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select Folder to Load Units");
        if (defaultDir.exists()) chooser.setInitialDirectory(defaultDir);

        File dir = chooser.showDialog(getStage());
        if (dir == null || !dir.isDirectory()) return;

        File[] files = dir.listFiles((_, name) -> UnitRole.fromFileName(name) != null);
        if (files == null) return;

        LoadReport report = new LoadReport();          // one report for the whole folder
        for (File f : files) loadUnitFromFile(f, report);
        linkTeammates(attackerList);
        linkTeammates(defenderList);
        attackerView.refresh();
        defenderView.refresh();
        showReport(report);
    }

    @FXML
    public void onLoadButtonClick() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select unit files to load");
        FileChooser.ExtensionFilter all = new FileChooser.ExtensionFilter(
                "Unit files (*.attacker, *.defender)", "*.attacker", "*.defender");
        fc.getExtensionFilters().addAll(all,
                new FileChooser.ExtensionFilter(UnitRole.ATTACKER.filterLabel, UnitRole.ATTACKER.filterPattern()),
                new FileChooser.ExtensionFilter(UnitRole.DEFENDER.filterLabel, UnitRole.DEFENDER.filterPattern()));
        fc.setSelectedExtensionFilter(all);
        if (defaultDir.exists()) fc.setInitialDirectory(defaultDir);

        List<File> files = fc.showOpenMultipleDialog(getStage());
        if (files == null || files.isEmpty()) return;
        LoadReport report = new LoadReport();           // one report for the whole selection
        for (File f : files) loadUnitFromFile(f, report);
        linkTeammates(attackerList);
        linkTeammates(defenderList);
        attackerView.refresh();
        defenderView.refresh();
        showReport(report);
    }


    private void loadUnitFromFile(File file, LoadReport report) {
        UnitRole role = UnitRole.fromFileName(file.getName());
        if (role == null) return;
        try {
            Unit unit = FileManager.loadUnit(file.toPath(), catalog, report);
            (role == UnitRole.ATTACKER ? attackerView : defenderView).getItems().add(unit);
        } catch (IOException | RuntimeException e) {
            report.error("file", file.getName(), e);   // one bad file doesn't stop a folder load
        }
    }

    private void showReport(LoadReport report) {
        if (report.hasProblems())
            DmgCalApplication.showAlert("Loaded with problems", report.summary());
    }

    private static String fileSafe(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");   // unit names can contain characters Windows rejects
    }

    private void showDialog(Unit oldUnit, boolean isAttacker) {
        showDialog(oldUnit, null, null, isAttacker);
    }

    /** Opens a teammate as a unit of its own. It joins the list if the dialog is confirmed. */
    public void openAsMain(Unit unit, List<Unit> team, List<List<Unit>> others, boolean isAttacker) {
        showDialog(unit, team, others, isAttacker);
    }

    /** @param team the team to start with, or null for the unit's current one */
    private void showDialog(Unit oldUnit, List<Unit> team, List<List<Unit>> others, boolean isAttacker) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/UnitDialog.fxml"));
            Parent root = loader.load();
            UnitDialogueController udc = loader.getController();
            udc.setup(isAttacker);
            udc.open(oldUnit, oldUnit.copy(), this, listFor(isAttacker).contains(oldUnit));
            if (team != null) udc.showTeam(team, others);

            Stage stage = DmgCalApplication.showDialog(root, oldUnit.getName());
            Image icon = new Image(Objects.requireNonNull(getClass().getResourceAsStream(isAttacker ? "/icons/attacker.png" : "/icons/defender.png")));
            stage.getIcons().add(icon);
            stage.showAndWait();
        } catch (Exception e) {
            handleError(e);
        }
    }

    private void showDialog(boolean isAttacker) {
        showDialog(newBlankUnit(), isAttacker);
    }

    private static Unit newBlankUnit() {
        return UnitTemplate.DUMMY.isHero()
                ? new HeroUnit(UnitTemplate.DUMMY) : new GenericUnit(UnitTemplate.DUMMY);
    }

    private void handleError(Exception e) {
        e.printStackTrace();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("An error occurred");
        alert.setContentText(e.getClass().getSimpleName() + ": " + e.getMessage());
        DmgCalApplication.theme(alert);
        alert.showAndWait();
    }

    public void unitUpdated(Unit oldUnit, Unit newUnit, boolean isAttacker) {
        ObservableList<Unit> list = isAttacker ? attackerList : defenderList;
        int i = list.indexOf(oldUnit);
        newUnit.setSaveId(oldUnit.getSaveId());
        replaceUnit(oldUnit, newUnit);          // also updates the teams that contain it
        if (i < 0) list.add(newUnit);
        (isAttacker ? defenderView : attackerView).getSelectionModel().clearSelection();
    }
    public void unitAddedAsCopy(Unit copy, boolean isAttacker) {
        ObservableList<Unit> list = listFor(isAttacker);
        copy.setSaveId(null);
        list.add(copy);
        (isAttacker ? defenderView : attackerView).getSelectionModel().clearSelection();
        viewFor(isAttacker).getSelectionModel().clearAndSelect(list.size() - 1);
    }
    public void setCatalog(@NotNull Catalog catalog) {
        this.catalog = Objects.requireNonNull(catalog);
    }

    private Stage getStage() {
        return (Stage) attackerView.getScene().getWindow();
    }

}
