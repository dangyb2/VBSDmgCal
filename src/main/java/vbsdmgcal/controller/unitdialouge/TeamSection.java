package vbsdmgcal.controller.unitdialouge;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.combat.Assists;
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
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The teammates column of the unit dialog. Changes are held here until the dialog is confirmed. */
final class TeamSection {
    private final ObservableList<Unit> team;
    private final ListView<Unit> view;
    /** Edited teammate -> the object it was before the first edit. */
    private final Map<Unit, Unit> originals = new IdentityHashMap<>();

    private final int capacity;
    private final IntSupplier fighterWis;             // the edited unit's WIS in Div 1, otherwise 0
    private final Unit owner;
    private final boolean ownDivision;
    /** The chosen leader and assisting unit. The owner itself stands for the fighter in Div 1. */
    private final ObjectProperty<Unit> leader = new SimpleObjectProperty<>();
    private final ObjectProperty<Unit> assist = new SimpleObjectProperty<>();
    private final Supplier<List<Unit>> taken;

    /**
     * @param taken    everyone already placed anywhere in this legion
     * @param makeMain opens the given teammate as the attacker or defender, or null if not offered
     */
    TeamSection(VBox box, String name, int capacity, Unit owner, List<Unit> initialTeam, boolean isAttacker,
                DmgCalController controller, Supplier<List<Unit>> taken, Consumer<Unit> makeMain,
                BooleanProperty ownerLeads, BooleanProperty ownerAssists, IntSupplier fighterWis) {
        this.fighterWis = fighterWis;
        this.capacity = capacity;
        this.taken = taken;
        this.owner = owner;
        this.ownDivision = makeMain != null;
        if (ownDivision && ownerLeads.get()) leader.set(owner);
        if (ownDivision && ownerAssists.get()) assist.set(owner);
        if (leader.get() == null) initialTeam.stream().filter(Unit::isLeader).findFirst().ifPresent(leader::set);
        if (ownDivision) {
            follow(leader, ownerLeads);
            follow(assist, ownerAssists);
        }
        if (assist.get() == null) initialTeam.stream().filter(Unit::isAssisting).findFirst().ifPresent(assist::set);
        team = FXCollections.observableArrayList(initialTeam);
        view = new ListView<>(team);
        team.addListener((ListChangeListener<Unit>) _ -> view.refresh()); // WIS total changed
        view.setPlaceholder(new Label("No members"));
        view.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(Unit unit, boolean empty) {
                super.updateItem(unit, empty);
                setText(empty || unit == null ? null : describe(unit)
                        + (unit == leader.get() ? "\n★ Leader" : "")
                        + (unit == assist.get() ? "\n◆ Assist: " + assistText(unit) : ""));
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

        var full = Bindings.size(team).greaterThanOrEqualTo(capacity);
        create.disableProperty().bind(full);
        fromList.disableProperty().bind(full);
        load.disableProperty().bind(full);

        Button edit = new Button("Edit");
        edit.setOnAction(_ -> editSelected(isAttacker, controller));
        Button remove = new Button("Remove");
        remove.setOnAction(_ -> {
            int i = view.getSelectionModel().getSelectedIndex();
            if (i < 0) return;
            Unit removed = team.remove(i);
            if (leader.get() == removed) leader.set(null);
            if (assist.get() == removed) assist.set(null);
        });
        Button swap = new Button(isAttacker ? "Make attacker" : "Make defender");
        swap.setOnAction(_ -> {
            Unit selected = view.getSelectionModel().getSelectedItem();
            if (selected != null && makeMain != null) makeMain.accept(selected);
        });
        var none = view.getSelectionModel().selectedItemProperty().isNull();
        Button lead = roleButton("Set leader", leader);
        Button helper = roleButton("Set assist", assist);
        lead.disableProperty().bind(none);
        helper.disableProperty().bind(none);
        leader.addListener(_ -> view.refresh());
        assist.addListener(_ -> view.refresh());
        swap.disableProperty().bind(none);
        edit.disableProperty().bind(none);
        remove.disableProperty().bind(none);

        Label title = new Label();
        title.getStyleClass().add("field-label");
        title.textProperty().bind(Bindings.format("%s (%d/%d)", name, Bindings.size(team), capacity));
        Label note = new Label(makeMain != null ? "Fights alongside this unit." : "Only legion-wide skills count.");
        swap.setVisible(makeMain != null);
        swap.setManaged(makeMain != null);
        note.getStyleClass().add("field-label");

        VBox.setVgrow(view, Priority.ALWAYS);
        box.getChildren().setAll(title, view, new FlowPane(6, 6, create, fromList, load, edit, remove, swap, lead, helper), note);
    }

    private Button roleButton(String text, ObjectProperty<Unit> role) {
        Button button = new Button(text);
        button.setOnAction(_ -> {
            Unit selected = view.getSelectionModel().getSelectedItem();
            role.set(role.get() == selected ? null : selected);
        });
        return button;
    }

    /** Keeps a role in step with the edited unit's own control for it. */
    private void follow(ObjectProperty<Unit> role, BooleanProperty ownerHasIt) {
        ownerHasIt.addListener((_, _, on) -> {
            if (on) role.set(owner);
            else if (role.get() == owner) role.set(null);
        });
        role.addListener((_, _, unit) -> ownerHasIt.set(unit == owner));
    }

    private String assistText(Unit unit) {
        var a = unit.getAssistSkill();
        if (a.isNone()) return "no assist skill";
        if (a.getCap() <= 1) return a.getSkill().toString();
        int total = Assists.value(a, divisionWis());
        return a.getSkill() + " " + a.getLevel() + " +" + (total - a.getLevel()) + " = " + total;
    }

    int divisionWis() {
        return fighterWis.getAsInt() + Assists.totalWis(team);
    }

    /** Runs the action whenever members are added, removed or edited. */
    void onMembersChanged(Runnable action) {
        team.addListener((ListChangeListener<Unit>) _ -> action.run());
    }

    void refresh() {
        view.refresh();
    }

    /** Writes the chosen roles to the units. Called when the dialog is confirmed. */
    void applyRoles(Unit fighter) {
        if (ownDivision) {
            fighter.setLeader(leader.get() == owner);
            fighter.setAssisting(assist.get() == owner);
        }
        for (Unit member : team) {
            member.setLeader(member == leader.get());
            member.setAssisting(member == assist.get());
        }
    }

    private int room() {
        return capacity - team.size();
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
            if (leader.get() == before) leader.set(after);
            if (assist.get() == before) assist.set(after);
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
        taken.get().forEach(offered::remove);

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
                setText(choice.label() + "  ·  ATK " + s.atk() + " DEF " + s.def() + " SPD " + s.spd() + " WIS " + s.wis());
            }
        };
    }

    private static String describe(Unit unit) {
        List<String> gear = new ArrayList<>();
        if (unit.hasTitle()) gear.add(unit.getTitle().getName());
        for (Equipment e : unit.getEquips())
            if (!e.isNone()) gear.add(e.name());
        return unit.getName() + "  Lv " + unit.getLevel()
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
