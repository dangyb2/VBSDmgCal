package vbsdmgcal.controller.unitdialouge;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.controller.DmgCalController;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.ComboUtil;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** The teammates column of the unit dialog. Changes are held here until the dialog is confirmed. */
final class TeamSection {
    private final ObservableList<Unit> team;
    private final ListView<Unit> view;
    /** Edited teammate -> the object it was before the first edit. */
    private final Map<Unit, Unit> originals = new IdentityHashMap<>();

    /** @param makeMain opens the given teammate as the attacker or defender */
    TeamSection(VBox box, Unit owner, List<Unit> initialTeam, boolean isAttacker,
                DmgCalController controller, Consumer<Unit> makeMain) {
        team = FXCollections.observableArrayList(initialTeam);
        view = new ListView<>(team);
        view.setPlaceholder(new Label("No teammates"));
        view.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(Unit unit, boolean empty) {
                super.updateItem(unit, empty);
                setText(empty || unit == null ? null : describe(unit));
            }
        });
        view.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) editSelected(isAttacker, controller);
        });

        Button create = new Button("New");
        create.setOnAction(_ -> controller.editTeammate(box.getScene().getWindow(), null, isAttacker, team::add));

        Button fromList = new Button("From list");
        fromList.setOnAction(_ -> addFromList(owner, controller.unitsOn(isAttacker)));

        Button load = new Button("Load...");
        load.setOnAction(_ -> {
            List<Unit> loaded = controller.loadTeammates(box.getScene().getWindow());
            team.addAll(loaded.subList(0, Math.min(loaded.size(), room())));
        });

        var full = Bindings.size(team).greaterThanOrEqualTo(Unit.MAX_TEAMMATES);
        create.disableProperty().bind(full);
        fromList.disableProperty().bind(full);
        load.disableProperty().bind(full);

        Button edit = new Button("Edit");
        edit.setOnAction(_ -> editSelected(isAttacker, controller));
        Button remove = new Button("Remove");
        remove.setOnAction(_ -> {
            int i = view.getSelectionModel().getSelectedIndex();
            if (i >= 0) team.remove(i);
        });
        Button swap = new Button(isAttacker ? "Make attacker" : "Make defender");
        swap.setOnAction(_ -> {
            Unit selected = view.getSelectionModel().getSelectedItem();
            if (selected != null) makeMain.accept(selected);
        });
        var none = view.getSelectionModel().selectedItemProperty().isNull();
        swap.disableProperty().bind(none);
        edit.disableProperty().bind(none);
        remove.disableProperty().bind(none);

        Label title = new Label();
        title.getStyleClass().add("field-label");
        title.textProperty().bind(Bindings.format("Teammates (%d/%d)", Bindings.size(team), Unit.MAX_TEAMMATES));
        Label note = new Label("Only Dominate skills count so far.");
        note.getStyleClass().add("field-label");

        VBox.setVgrow(view, Priority.ALWAYS);
        box.getChildren().setAll(title, view, new FlowPane(6, 6, create, fromList, load, edit, remove, swap), note);
    }

    private int room() {
        return Unit.MAX_TEAMMATES - team.size();
    }

    private void editSelected(boolean isAttacker, DmgCalController controller) {
        int i = view.getSelectionModel().getSelectedIndex();
        if (i < 0) return;
        Unit before = team.get(i);
        controller.editTeammate(view.getScene().getWindow(), before, isAttacker, after -> {
            after.setSaveId(before.getSaveId());
            Unit original = originals.remove(before);
            originals.put(after, original == null ? before : original);
            team.set(i, after);
        });
    }

    /** A unit offered by "From list", labelled so that units with the same name can be told apart. */
    private record Choice(Unit unit, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /** Offers the other units in the list, and the teammates those units have. */
    private void addFromList(Unit owner, List<Unit> sideList) {
        // Units do not override equals, so shared teammates are offered once, by object.
        Map<Unit, String> offered = new LinkedHashMap<>();
        for (Unit u : sideList)
            offered.put(u, "in your list");
        for (Unit u : sideList)
            for (Unit mate : u.getTeammates())
                offered.putIfAbsent(mate, "teammate of " + u.getName());
        offered.remove(owner);
        team.forEach(offered::remove);

        if (offered.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "There are no other units or teammates to add.").showAndWait();
            return;
        }
        List<Choice> choices = new ArrayList<>();
        offered.forEach((u, where) -> choices.add(new Choice(u, u.getName() + "  ·  " + where)));

        SearchableComboBox<Choice> box = new SearchableComboBox<>();
        box.getItems().setAll(choices);
        ComboUtil.keepValueOnFilter(box, () -> false);
        // Search matches the label only; the stats are added for display.
        box.setCellFactory(_ -> choiceCell());
        box.setButtonCell(choiceCell());
        box.setValue(choices.getFirst());
        box.setPrefWidth(420);

        Dialog<Choice> dialog = new Dialog<>();
        dialog.initOwner(view.getScene().getWindow());
        dialog.setTitle("Add teammate");
        dialog.setHeaderText("Pick a unit or another unit's teammate. Open the box to search.");
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK ? box.getValue() : null);
        dialog.showAndWait().ifPresent(choice -> team.add(choice.unit()));
    }

    private static ListCell<Choice> choiceCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Choice choice, boolean empty) {
                super.updateItem(choice, empty);
                if (empty || choice == null) {
                    setText(null);
                    return;
                }
                UnitStats s = choice.unit().totalStats();
                setText(choice.label() + "  ·  ATK " + s.atk() + " DEF " + s.def() + " SPD " + s.spd());
            }
        };
    }

    private static String describe(Unit unit) {
        UnitStats s = unit.totalStats();
        List<String> gear = new ArrayList<>();
        if (unit.hasTitle()) gear.add(unit.getTitle().getName());
        for (Equipment e : unit.getEquips())
            if (!e.isNone()) gear.add(e.name());
        return unit.getName() + "\nATK " + s.atk() + " · DEF " + s.def() + " · SPD " + s.spd()
                + (gear.isEmpty() ? "" : "\n" + String.join(" · ", gear));
    }

    List<Unit> teammates() {
        return List.copyOf(team);
    }

    /** Calls {@code replace(original, edited)} for every edited teammate that is still in the team. */
    void forEachEdit(BiConsumer<Unit, Unit> replace) {
        originals.forEach((edited, original) -> {
            if (team.contains(edited)) replace.accept(original, edited);
        });
    }

    /** For "Save as copy": edited teammates become their own units, leaving the originals alone. */
    void detachEdits() {
        originals.keySet().forEach(u -> u.setSaveId(null));
    }
}
