package vbsdmgcal.controller;

import javafx.application.Platform;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import org.jetbrains.annotations.NotNull;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.model.MoonCycle;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class DmgCalController {
    private static final int MIN_TURNS = 1, MAX_TURNS = 10;

    private final ObservableList<Unit> attackerList = FXCollections.observableArrayList();
    private final ObservableList<Unit> defenderList = FXCollections.observableArrayList();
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
    private Unit selectedUnit() {
        Unit u = defenderView.getSelectionModel().getSelectedItem();
        return u != null ? u : attackerView.getSelectionModel().getSelectedItem();
    }

    private void showNoUnit() {
        DmgCalApplication.showAlert("No unit selected", "Please select a unit to save.");
    }

    public void initialize() {
        attackerView.setItems(attackerList);
        defenderView.setItems(defenderList);
        // --- BINDINGS FOR ATTACKER BUTTONS ---
        BooleanBinding noAttackerSelected = attackerView.getSelectionModel().selectedItemProperty().isNull();
        dupAttackerB.disableProperty().bind(noAttackerSelected);
        editAttackerB.disableProperty().bind(noAttackerSelected);
        removeAttackerB.disableProperty().bind(noAttackerSelected);

        // --- BINDINGS FOR DEFENDER BUTTONS ---
        BooleanBinding noDefenderSelected = defenderView.getSelectionModel().selectedItemProperty().isNull();
        dupDefenderB.disableProperty().bind(noDefenderSelected);
        editDefenderB.disableProperty().bind(noDefenderSelected);
        removeDefenderB.disableProperty().bind(noDefenderSelected);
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
        numberOfTurnsSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(MIN_TURNS, MAX_TURNS, 1));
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
            stage.setWidth(1280);
            stage.setHeight(720);
            stage.centerOnScreen();
        });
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

                Label name = new Label(unit.getName());
                name.getStyleClass().add("unit-name");
                if (unit.isLeader())
                    name.getStyleClass().add(SourceStyle.of(SkillSource.LEADER));
                TextFlow loadout = new TextFlow();
                if (unit.hasTitle())
                    addSegment(loadout, unit.getTitle().getName(), SkillSource.TITLE);
                for (Equipment equipment : unit.getEquips())
                    if (!equipment.isNone())
                        addSegment(loadout, equipment.name(), SkillSource.EQUIPMENT);
                VBox info = new VBox(3, name, getStatsBox(unit), loadout);
                info.prefWidthProperty().bind(widthProperty().subtract(20));
                setGraphic(info);
                setText(null);
            }
        };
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
        UnitStats stats = unit.totalStats();
        return new HBox(
                statLabel("HP " + stats.hp() + " · ", "stat-hp"),
                statLabel("ATK " + stats.atk() + " · ", "stat-atk"),
                statLabel("DEF " + stats.def() + " · ", "stat-def"),
                statLabel("SPD " + stats.spd(), "stat-spd"));
    }

    private static Label statLabel(String text, String colorClass) {
        Label l = new Label(text);
        l.getStyleClass().addAll("stat", colorClass);
        return l;
    }

    // ─── ATTACKER ACTIONS ───────────────────────────────────────────────────
    @FXML
    private void onAddAttackerClick() {
        showDialog(true);
    }

    @FXML
    private void onEditAttackerClick() {
        showDialog(attackerView.getSelectionModel().getSelectedItem(), true);
    }

    @FXML
    private void onDuplicateAttackerClick() {
        Unit selected = attackerView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            attackerList.add(selected.copy());
        }
    }

    @FXML
    private void onRemoveAttackerClick() {
        attackerView.getItems().remove(attackerView.getSelectionModel().getSelectedItem());
    }

    // ─── DEFENDER ACTIONS ────────────────────────────────────────────────────
    @FXML
    private void onAddDefenderClick() {
        showDialog(false);
    }

    @FXML
    private void onEditDefenderClick() {
        showDialog(defenderView.getSelectionModel().getSelectedItem(), false);
    }

    @FXML
    private void onDuplicateDefenderClick() {
        Unit selected = defenderView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            defenderList.add(selected.copy());
        }
    }

    @FXML
    private void onRemoveDefenderClick() {
        defenderView.getItems().remove(defenderView.getSelectionModel().getSelectedItem());
    }

    // ─── SHARED ACTIONS ─────────────────────────────────────────────────────
    @FXML
    private void onCalculateButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Table.fxml"));
            Parent root = loader.load();
            TableController tableController = loader.getController();
            tableController.updateDamagePotential(attackerView.getItems(), defenderView.getItems(), timeOfDay,moonCombo.getValue(),numberOfTurnsSpinner.getValue());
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

    public void onSaveButtonClick() {
        Unit unit = selectedUnit();
        if (unit == null) {
            showNoUnit();
            return;
        }
        UnitRole role = selectedRole();
        saveUnitTo(unit, Path.of(role.dir, fileSafe(unit.getName()) + role.ext));
    }

    public void onSaveAsButtonClick() {
        Unit unit = selectedUnit();
        if (unit == null) {
            showNoUnit();
            return;
        }
        UnitRole role = selectedRole();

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
        return defenderView.getSelectionModel().getSelectedItem() != null
                ? UnitRole.DEFENDER : UnitRole.ATTACKER;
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
        showReport(report);
    }

    @FXML
    public void onLoadButtonClick() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select a unit file to load");
        FileChooser.ExtensionFilter all = new FileChooser.ExtensionFilter(
                "Unit files (*.attacker, *.defender)", "*.attacker", "*.defender");
        fc.getExtensionFilters().addAll(all,
                new FileChooser.ExtensionFilter(UnitRole.ATTACKER.filterLabel, UnitRole.ATTACKER.filterPattern()),
                new FileChooser.ExtensionFilter(UnitRole.DEFENDER.filterLabel, UnitRole.DEFENDER.filterPattern()));
        fc.setSelectedExtensionFilter(all);
        if (defaultDir.exists()) fc.setInitialDirectory(defaultDir);

        File file = fc.showOpenDialog(getStage());
        if (file == null) return;
        LoadReport report = new LoadReport();
        loadUnitFromFile(file, report);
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
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/UnitDialog.fxml"));
            Parent root = loader.load();
            UnitDialogueController udc = loader.getController();
            udc.setup(isAttacker);
            udc.open(oldUnit, oldUnit.copy(), this);
            Stage stage = DmgCalApplication.showDialog(root, oldUnit.getName());
            Image icon = new Image(Objects.requireNonNull(getClass().getResourceAsStream(isAttacker ? "/icons/attacker.png" : "/icons/defender.png")));
            stage.getIcons().add(icon);
            stage.showAndWait();
        } catch (Exception e) {
            handleError(e);
        }
    }

    private void showDialog(boolean isAttacker) {
        if (UnitTemplate.DUMMY.isHero())
            showDialog(new HeroUnit(UnitTemplate.DUMMY), isAttacker);
        else
            showDialog(new GenericUnit(UnitTemplate.DUMMY), isAttacker);
    }

    private void handleError(Exception e) {
        e.printStackTrace();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("An error occurred");
        alert.setContentText(e.getClass().getSimpleName() + ": " + e.getMessage());
        alert.showAndWait();
    }

    public void unitUpdated(Unit oldUnit, Unit newUnit, boolean isAttacker) {
        ObservableList<Unit> list = isAttacker ? attackerList : defenderList;
        int i = list.indexOf(oldUnit);
        if (i >= 0) list.set(i, newUnit);
        else list.add(newUnit);
        (isAttacker ? defenderView : attackerView).getSelectionModel().clearSelection();
    }

    public void setCatalog(@NotNull Catalog catalog) {
        this.catalog = Objects.requireNonNull(catalog);
    }

    private Stage getStage() {
        return (Stage) attackerView.getScene().getWindow();
    }

}
