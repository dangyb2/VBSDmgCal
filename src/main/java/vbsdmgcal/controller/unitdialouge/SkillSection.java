package vbsdmgcal.controller.unitdialouge;

import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.controller.TraitSkillDialogueController;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.skill.TraitSkillType;
import vbsdmgcal.model.skill.*;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.ui.*;

import java.util.*;
import java.util.function.BiConsumer;

final class SkillSection {
    private static final Comparator<SkillLine> BY_SOURCE = Comparator.comparing(SkillLine::getSkillSource);

    private final VBox box;
    private final SearchableComboBox<Skill> addCombo;
    private final TextField addValue;
    private final Runnable onChanged;                 // wire to statsSection::refreshStats
    private final BooleanProperty noSlotsLeft = new SimpleBooleanProperty();

    private Unit unit;
    private int addCap = Skill.DEFAULT_CAP;

    SkillSection(VBox box, SearchableComboBox<Skill> addCombo, TextField addValue,
                 Button addBtn, Runnable onChanged) {
        this.box = box; this.addCombo = addCombo; this.addValue = addValue;
        this.onChanged = onChanged;

        addCombo.setConverter(new StringConverter<>() {
            @Override public String toString(Skill s) { return s == null ? "Add skill..." : s.toString(); }
            @Override public Skill fromString(String s) { return null; }
        });
        addCombo.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Skill s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? "Add skill..." : s.toString());
            }
        });
        addCombo.disableProperty().bind(noSlotsLeft);
        addCombo.valueProperty().addListener((_, _, s) -> onSkillPicked(s));

        // digits only, max 9 digits, so parseLong can never overflow
        addValue.setTextFormatter(new TextFormatter<String>(
                c -> c.getControlNewText().matches("\\d{0,9}") ? c : null));
        addValue.managedProperty().bind(addValue.visibleProperty());
        addValue.setVisible(false);
        addValue.textProperty().addListener((_, _, t) -> {
            if (t.isEmpty()) return;
            String fixed = String.valueOf(Math.clamp(Long.parseLong(t), 1, addCap));
            if (!t.equals(fixed)) addValue.setText(fixed);
        });

        addBtn.disableProperty().bind(addCombo.valueProperty().isNull()
                .or(addValue.textProperty().isEmpty())
                .or(noSlotsLeft));
    }

    // ── lifecycle ────────────────────────────────────────────────────────────

    void populate(Unit unit) {
        this.unit = unit;
        box.getChildren().clear();
        unit.getBaseSkills().getNormalSkills()
                .forEach((s, v) -> box.getChildren().add(baseLine(s, v)));   // builds lines only, no model writes
        refreshDerived();
        refreshAddCombo();
        refreshLimit();
    }

    void refreshDerived() {
        if (unit == null) return;
        List<SkillLine> lines = new ArrayList<>();
        for (Node n : box.getChildren())
            if (n instanceof SkillLine l && l.getSkillSource() == SkillSource.BASE) lines.add(l);

        for (Equipment eq : unit.getEquips()) collect(lines, eq.skills(), SkillSource.EQUIPMENT);
        if (unit.isLeader()) collect(lines, unit.getLeaderSkills(), SkillSource.LEADER);
        if (unit.hasTitle()) collect(lines, unit.getTitle().getSkills(), SkillSource.TITLE);

        lines.sort(BY_SOURCE);
        box.getChildren().setAll(lines);
    }

    /** Called from OK: writes base values (empty / 0 removes the skill, as before). */
    void commit() {
        for (Node n : box.getChildren())
            if (n instanceof NormalSkillLine l && l.getSkillSource() == SkillSource.BASE)
                unit.getBaseSkills().setNormalSkill(l.getSkill(), l.getSkillValue());
    }

    // ── base skills ──────────────────────────────────────────────────────────

    void addSelected() {
        Skill skill = addCombo.getValue();
        if (skill == null || unit == null) return;
        String t = addValue.getText();
        int value = t.isEmpty() ? 1 : Math.clamp(Long.parseLong(t), 1, skill.cap);
        try {
            unit.getBaseSkills().setNormalSkill(skill, value);   // model first: throws if no slot is left
        } catch (IllegalArgumentException e) {
            refreshLimit();
            return;
        }
        box.getChildren().add(baseLine(skill, value));
        afterBaseChange();
        Platform.runLater(addCombo::requestFocus);
    }

    private NormalSkillLine baseLine(Skill skill, int value) {
        NormalSkillLine line = new NormalSkillLine(skill, SkillSource.BASE, value, this::removeBase);
        line.setOnValueChanged(l -> {
            int v = l.getSkillValue();
            if (v <= 0) return;                    // empty = "pending removal", handled by commit()
            unit.getBaseSkills().setNormalSkill(skill, v);   // key already present, so it can't exceed the max
            onChanged.run();
        });
        return line;
    }

    private void removeBase(SkillLine line) {
        unit.getBaseSkills().setNormalSkill(((NormalSkillLine) line).getSkill(), 0);
        box.getChildren().remove(line);
        afterBaseChange();
    }

    private void afterBaseChange() {
        refreshDerived();                          // re-sorts
        refreshAddCombo();
        refreshLimit();
        onChanged.run();
    }

    private void collect(List<SkillLine> out, SkillLoadOut lo, SkillSource src) {
        lo.getNormalSkills().forEach((s, v) -> out.add(new NormalSkillLine(s, src, v, null)));
        for (TraitSkillType t : TraitSkillType.values())
            lo.getTraits(t).forEach((trait, v) -> out.add(new TraitSkillLine(trait, t, src, v, null)));
    }

    // ── add-skill controls ───────────────────────────────────────────────────

    private void onSkillPicked(Skill skill) {
        if (skill == null) {
            addCap = Skill.DEFAULT_CAP;
            addValue.clear();
            addValue.setVisible(false);
            return;
        }
        addCap = skill.cap;
        boolean fixed = addCap == 1;               // cap 1 = on/off skill, no value editor
        addValue.setVisible(!fixed);
        String t = addValue.getText();
        if (fixed) addValue.setText("1");
        else if (!t.isEmpty() && Long.parseLong(t) > addCap) addValue.setText("");
    }

    private void refreshAddCombo() {
        Set<Skill> used = unit.getBaseSkills().getNormalSkills().keySet();
        List<Skill> available = Arrays.stream(Skill.values()).filter(s -> !used.contains(s)).toList();
        addCombo.setValue(null);
        addCombo.getItems().setAll(available);
    }

    private void refreshLimit() {
        noSlotsLeft.set(unit != null && unit.getLimit() <= 0);
    }

    // ── slay / sap / dominate dialogs ────────────────────────────────────────

    void editSlays() {
        SkillLoadOut b = unit.getBaseSkills();
        openRaceDialog("Slay", 999, b.getSlays(), b::clearSlay, b::putSlay);
    }

    void editSaps() {
        SkillLoadOut b = unit.getBaseSkills();
        openRaceDialog("Sap", unit.getLimit(), b.getSaps(), b::clearSap, b::putSap);
    }

    void editDominates() {
        SkillLoadOut b = unit.getBaseSkills();
        openRaceDialog("Dominate", unit.getLimit(), b.getDominates(), b::clearDominate, b::putDominate);
    }

    void editBoosts() {
        SkillLoadOut b = unit.getBaseSkills();
        openRaceDialog("Boost", unit.getLimit(), b.getBoosts(), b::clearBoost, b::putBoost);
    }

    void editCommands() {
        SkillLoadOut b = unit.getBaseSkills();
        openRaceDialog("Command", unit.getLimit(), b.getCommands(), b::clearCommand, b::putCommand);
    }

    private void openRaceDialog(String title, int limit, Map<Trait, Integer> current,
                                Runnable clear, BiConsumer<Trait, Integer> put) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/RaceSkillDialogue.fxml"));
            Parent root = loader.load();
            TraitSkillDialogueController c = loader.getController();
            c.setRaceSkill(current, limit, clear, put);
            DmgCalApplication.showDialog(root, title).showAndWait();
        } catch (Exception e) {
            DmgCalApplication.showAlert("Error", "Could not open the " + title + " dialog: " + e.getMessage());
        }
        refreshLimit();                            // after all three, not just sap and dominate
    }
}