package vbsdmgcal.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.jetbrains.annotations.NotNull;
import vbsdmgcal.combat.Fight;
import vbsdmgcal.model.Terrain;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.DamagePotential;
import vbsdmgcal.util.DamageResult;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class TableController {

    @FXML
    private TextField searchField;
    @FXML
    private TableView<DamagePotential> damagePotentialView;
    @FXML
    private TableColumn<DamagePotential, String> attackerColumn;
    @FXML
    private TableColumn<DamagePotential, String> defenderColumn;
    @FXML
    private TableColumn<DamagePotential, Double> hitChanceColumn;
    @FXML
    private TableColumn<DamagePotential, Double> avgDamageColumn;
    @FXML
    private TableColumn<DamagePotential, Double> avgDamageTakenColumn;
    @FXML
    private TableColumn<DamagePotential, Double> critChanceColumn;

    // This is the master list that holds all calculated data
    private final ObservableList<DamagePotential> masterData = FXCollections.observableArrayList();

    public void initialize() {
        attackerColumn.setCellValueFactory(cell -> cell.getValue().attackerNameProperty());
        defenderColumn.setCellValueFactory(cell -> cell.getValue().defenderNameProperty());
        hitChanceColumn.setCellValueFactory(cell -> cell.getValue().hitChanceProperty().asObject());
        avgDamageColumn.setCellValueFactory(cell -> cell.getValue().avgDamageProperty().asObject());
        avgDamageTakenColumn.setCellValueFactory(cell -> cell.getValue().avgDamageTakenProperty().asObject());
        critChanceColumn.setCellValueFactory(cell -> cell.getValue().critChanceProperty().asObject());
        damagePotentialView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        damagePotentialView.setOnKeyPressed(this::handleTableKeyPress);
        setupSearchFilter();
        attackerColumn.setStyle("-fx-alignment: CENTER;");
        defenderColumn.setStyle("-fx-alignment: CENTER;");
        formatted(hitChanceColumn);
        formatted(critChanceColumn);
        formatted(avgDamageColumn);
        formatted(avgDamageTakenColumn);
    }

    private void setupSearchFilter() {
        FilteredList<DamagePotential> filteredData = new FilteredList<>(masterData, _ -> true);

        // Listen for changes in the text box
        searchField.textProperty().addListener((_, _, newValue) -> filteredData.setPredicate(row -> {
            if (newValue == null || newValue.isEmpty()) return true;

            String lowerCaseFilter = newValue.toLowerCase();

            // Safely extract the text from your JavaFX Properties
            String attacker = row.attackerNameProperty().get();
            String defender = row.defenderNameProperty().get();

            if (attacker != null && attacker.toLowerCase().contains(lowerCaseFilter)) return true;
            return defender != null && defender.toLowerCase().contains(lowerCaseFilter);
        }));

        SortedList<DamagePotential> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(damagePotentialView.comparatorProperty());

        // Put the sorted, filtered data into the table!
        damagePotentialView.setItems(sortedData);
    }


    public void updateDamagePotential(List<Unit> attackers, List<Unit> defenders, @NotNull TimeOfDay timeOfDay, @NotNull MoonCycle moonCycle,
                                      @NotNull Terrain terrain, int numberOfTurns) {
        Objects.requireNonNull(timeOfDay);
        List<Unit> atk = attackers.stream().map(Unit::copy).toList();   // snapshot: the user may edit while this runs
        List<Unit> def = defenders.stream().map(Unit::copy).toList();

        Task<List<DamagePotential>> task = new Task<>() {
            @Override
            protected List<DamagePotential> call() {
                return def.parallelStream()
                        .flatMap(d -> atk.stream().map(a -> {
                            DamageResult r = Fight.dmgCal(a, a.getTeammates(), a.getOtherDivisions(),
                                    d, d.getTeammates(), d.getOtherDivisions(), timeOfDay, moonCycle,
                                    terrain, numberOfTurns);
                            return new DamagePotential(a.getName(), d.getName(),
                                    r.hitChance(), r.critChance(), r.avgDmg(), r.avgDmgTaken());
                        }))
                        .toList();
            }
        };
        task.setOnSucceeded(_ -> masterData.setAll(task.getValue()));
        task.setOnFailed(_ -> { /* show an alert with task.getException() */ });
        new Thread(task, "damage-calc").start();
    }

    // ─── COPY TO CLIPBOARD LOGIC ────────────────────────────────────────────

    private void handleTableKeyPress(KeyEvent event) {
        if (event.isShortcutDown() && event.getCode() == KeyCode.C) {
            copySelectionToClipboard();
        }
    }

    @FXML
    private void copySelectionToClipboard() {
        ObservableList<DamagePotential> selectedItems = damagePotentialView.getSelectionModel().getSelectedItems();
        if (selectedItems.isEmpty()) return;

        StringBuilder clipboardString = new StringBuilder();
        clipboardString.append("Attacker\tDefender\tHit Chance (%)\tCrit Chance (%)\tDamage\tDamage Taken\n");
        for (DamagePotential row : selectedItems) {
            clipboardString
                    .append(row.getAttackerName()).append('\t')
                    .append(row.getDefenderName()).append('\t')
                    .append(fmt(row.getHitChance())).append('\t')
                    .append(fmt(row.getCritChance())).append('\t')
                    .append(fmt(row.getAvgDamage())).append('\t')
                    .append(fmt(row.getAvgDamageTaken())).append('\n');
        }
        final ClipboardContent content = new ClipboardContent();
        content.putString(clipboardString.toString());
        Clipboard.getSystemClipboard().setContent(content);
    }

    private static <T> void formatted(TableColumn<T, Double> col) {
        col.setCellFactory(_ -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : String.format("%.1f", v));
            }
        });
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}