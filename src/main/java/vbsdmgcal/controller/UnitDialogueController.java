package vbsdmgcal.controller;

import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.io.GameDataLoader;
import vbsdmgcal.model.equipment.EquipSlot;
import vbsdmgcal.model.equipment.EquipType;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.race.RacialSkillType;
import vbsdmgcal.model.skill.*;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.unit.*;
import vbsdmgcal.ui.NormalSkillLine;
import vbsdmgcal.ui.RacialSkillLine;
import vbsdmgcal.ui.SkillLine;

import java.util.*;
import java.util.function.BiConsumer;

public class UnitDialogueController {
    @FXML
    private SearchableComboBox<UnitTemplate> unitTemplateComboBox;
    @FXML
    private VBox skillBox;
    @FXML
    private TextField nameField, hpField, atkField, defField, spdField, expField,loyaltyField,valorField, costField, addSkillValueField;
    @FXML
    private Button addSkillBtn;
    @FXML
    private HBox hpRow;
    @FXML
    private SearchableComboBox<HeroTitle> heroTitleCombo;
    @FXML
    private SearchableComboBox<GenericTitle> prefixTitleCombo, suffixTitleCombo;
    @FXML
    private SearchableComboBox<Equipment> equip1Combo, equip2Combo, foodEquipCombo;
    @FXML
    private SearchableComboBox<Skill> addNormalSkillCombo;
    @FXML
    private SearchableComboBox<AssistSkill> assistSkillCombo;
    @FXML
    private TextField assistSkillField;
    @FXML
    private CheckBox leaderCheck;
    private Unit oldUnit, newUnit;
    private boolean isAttacker;
    private DmgCalController dmgCalController;
    private boolean updatingTemplateCombo;
    private boolean populating;
    private final BooleanProperty noSlotsLeft = new SimpleBooleanProperty(false);

    private void refreshLimitState() {
        noSlotsLeft.set(newUnit != null && newUnit.getLimit() <= 0);
    }

    private int addSkillCap = Skill.DEFAULT_CAP;

    public void setup(boolean isAttacker) {
        this.isAttacker = isAttacker;

        addNumericListener(hpField, UnitStats.MIN_STATS, UnitStats.MAX_STATS);
        addNumericListener(atkField, 1, 99999);
        addNumericListener(defField, 1, 99999);
        addNumericListener(spdField, 1, 99999);
        addNumericListener(expField, 0, 9999999);
        addNumericListener(loyaltyField, 0, 100);
        addNumericListener(valorField, 0, 100);
        addNumericListener(costField, 1, 99);
        setupTemplateDropdown();
        addSkillValueField.textProperty().addListener((_, _, newVal) -> {
            if (populating || newUnit == null) return;
            String sanitized = newVal.replaceAll("\\D", "");
            String fixed = sanitized.isEmpty() ? "" : String.valueOf(Math.clamp(Integer.parseInt(sanitized), 1, addSkillCap));
            if (!newVal.equals(fixed)) addSkillValueField.setText(fixed);

        });
        addSkillValueField.managedProperty().bind(addSkillValueField.visibleProperty());
        addSkillValueField.setVisible(false);
        assistSkillCombo.getItems().setAll(AssistSkill.values());   // includes NONE
        assistSkillCombo.valueProperty().addListener((_, _, a) -> {
            if (populating || a == null || newUnit == null) return;
            AssistSkillInstance inst = a.isNone() ? new AssistSkillInstance() : new AssistSkillInstance(a, 1);
            newUnit.setAssistSkill(inst);
            boolean showLevel = inst.getCap() > 1;
            assistSkillField.setVisible(showLevel);
            withoutListeners(() -> assistSkillField.setText(showLevel ? "1" : ""));
        });

        assistSkillField.textProperty().addListener((_, _, t) -> {
            if (populating || newUnit == null) return;
            AssistSkillInstance inst = newUnit.getAssistSkill();
            if (inst.isNone()) return;
            String digits = t.replaceAll("\\D", "");
            if (digits.isEmpty()) return;
            inst.setLevel(Math.clamp(Long.parseLong(digits), 1, inst.getCap()));
            String fixed = String.valueOf(inst.getLevel());
            if (!t.equals(fixed)) withoutListeners(() -> assistSkillField.setText(fixed));
        });
        setupSearchAndFilters();
        addSkillBtn.disableProperty().bind(
                addNormalSkillCombo.valueProperty().isNull()
                        .or(addSkillValueField.textProperty().isEmpty())
                        .or(addNormalSkillCombo.disableProperty()));
        leaderCheck.selectedProperty().addListener((_, _, isSelected) -> {
            if (populating) return;
            newUnit.setLeader(isSelected);
            refreshDerivedCards();
        });
        equip1Combo.valueProperty().addListener((_, _, eq) -> {
            if (populating || eq == null) return;
            newUnit.getEquipSlots().setEquip1(eq);
            refreshDerivedCards();
            updateStats();
        });
        equip2Combo.valueProperty().addListener((_, _, eq) -> {
            if (populating || eq == null) return;
            newUnit.getEquipSlots().setEquip2(eq);
            refreshDerivedCards();
            updateStats();
        });
        foodEquipCombo.valueProperty().addListener((_, _, eq) -> {
            if (populating || eq == null) return;
            newUnit.getEquipSlots().setFood(eq);
            refreshDerivedCards();
            updateStats();
        });
        prefixTitleCombo.valueProperty().addListener((_, _, newTitle) -> {
            if (populating || newTitle == null) return;
            GenericUnit newGenericUnit = (GenericUnit) newUnit;
            newGenericUnit.setPrefix(newTitle);
            refreshDerivedCards();
            updateStats();
        });
        suffixTitleCombo.valueProperty().addListener((_, _, newTitle) -> {
            if (populating || newTitle == null) return;
            GenericUnit newGenericUnit = (GenericUnit) newUnit;
            newGenericUnit.setSuffix(newTitle);
            refreshDerivedCards();
            updateStats();
        });
        heroTitleCombo.valueProperty().addListener((_, _, newTitle) -> {
            if (populating || newTitle == null) return;
            HeroUnit newHeroUnit = (HeroUnit) newUnit;
            newHeroUnit.setTitle(newTitle);
            refreshDerivedCards();
            updateStats();
        });
        heroTitleCombo.managedProperty().bind(heroTitleCombo.visibleProperty());
        prefixTitleCombo.managedProperty().bind(prefixTitleCombo.visibleProperty());
        suffixTitleCombo.managedProperty().bind(suffixTitleCombo.visibleProperty());
        addNormalSkillCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Skill skill, boolean empty) {
                super.updateItem(skill, empty);
                setText(empty || skill == null ? "Add skill..." : skill.toString());
            }
        });
    }
    private void addNumericListener(TextField field, int min, int max) {
        field.textProperty().addListener((_, _, newVal) -> {
            if (populating || newUnit == null) return;   // ignore programmatic updates

            String sanitized = newVal.replaceAll("\\D", "");
            if (sanitized.isEmpty()) {
                field.setText("");
                return;
            }
            int value = Math.clamp(Long.parseLong(sanitized), min, max);
            field.setText(String.valueOf(value));

            UnitStats s = newUnit.totalStats();
            if (field == hpField) {
                newUnit.setDesiredStats(value, s.atk(), s.def(), s.spd());
            } else if (field == atkField) {
                newUnit.setDesiredStats(s.hp(), value, s.def(), s.spd());
            } else if (field == defField) {
                newUnit.setDesiredStats(s.hp(), s.atk(), value, s.spd());
            } else if (field == spdField) {
                newUnit.setDesiredStats(s.hp(), s.atk(), s.def(), value);
            } else if (field == expField) {
                newUnit.setExp(value);
            }else if (field == loyaltyField) {
                newUnit.setMagnitude(value);
            }  else if (field == valorField) {
                newUnit.setValor(value);
            } else if (field == costField) {
                newUnit.setCost(value);
            }
            updateStats();
        });
    }
    private void refreshDerivedCards() {
        skillBox.getChildren().removeIf(n -> n instanceof SkillLine c && c.getSkillSource() != SkillSource.BASE);
        for (Equipment eq : newUnit.getEquips())
            addAllSkills(eq.skills(), SkillSource.EQUIPMENT);
        if (leaderCheck.isSelected())
            addAllSkills(newUnit.getLeaderSkills(), SkillSource.LEADER);
        addAllSkills(newUnit.getTitle().getSkills(), SkillSource.TITLE);
    }

    private void populateSkillPane() {
        skillBox.getChildren().clear();
        newUnit.getBaseSkills().getNormalSkills().forEach((s, v) -> addNormalSkill(s, SkillSource.BASE, v));

        refreshDerivedCards();
        refreshAddNormalSkillCombo();
    }

    private void withoutListeners(Runnable r) {
        boolean was = populating;
        populating = true;
        try {
            r.run();
        } finally {
            populating = was;
        }

    }

    public void populateFrom(Unit unit, DmgCalController controller) {
        withoutListeners(() -> doPopulate(unit, controller));   // your current body
    }

    private void updateStats() {
        withoutListeners(() -> {
            UnitStats s = newUnit.totalStats();
            hpField.setText(String.valueOf(s.hp()));
            atkField.setText(String.valueOf(s.atk()));
            defField.setText(String.valueOf(s.def()));
            spdField.setText(String.valueOf(s.spd()));
        });
    }
    // ── Dropdown Logic ────────────────────────────────────────────────────────

    private void setupTemplateDropdown() {
        unitTemplateComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(UnitTemplate t) {
                return t == null ? "" : t.name();
            }

            @Override
            public UnitTemplate fromString(String s) {
                return null;
            }
        });
        unitTemplateComboBox.getSelectionModel().selectedItemProperty().addListener((_, _, template) -> {
            if (!updatingTemplateCombo && template != null && newUnit != null)
                Platform.runLater(() -> applyTemplate(template));
        });
    }

    private void applyTemplate(UnitTemplate template) {
        if (template.isHero()) newUnit = new HeroUnit(template);
        else newUnit = new GenericUnit(template);
        populateFrom(newUnit, dmgCalController);
    }

    private void fillEquipCombo(SearchableComboBox<Equipment> combo, EquipSlot slot, List<Equipment> all) {
        List<Equipment> equipments = new ArrayList<>();
        Equipment none = slot.getType() == EquipType.FOOD ? Equipment.NONE_FOOD : Equipment.NONE;
        equipments.add(none);
        for (Equipment eq : all) {
            if (eq != none && slot.accepts(eq)) equipments.add(eq);
        }
        combo.setValue(null);
        combo.getItems().setAll(equipments);
        combo.setDisable(false);
        combo.setPromptText(slot.getType().toString());
        combo.setValue(slot.getEquipment());
    }

    public void doPopulate(Unit unit, DmgCalController controller) {
        boolean isNewUnit = this.newUnit != unit;
        this.newUnit = unit;
        this.dmgCalController = controller;
        nameField.setText(unit.getName());
        updateStats();
        expField.setText(String.valueOf(unit.getExp()));
        loyaltyField.setText(String.valueOf(unit.getMagnitude()));
        valorField.setText(String.valueOf(unit.getValor()));
        costField.setText(String.valueOf(unit.getCost()));
        leaderCheck.setSelected(unit.isLeader());
        populateSkillPane();
        AssistSkillInstance as = unit.getAssistSkill();
        assistSkillCombo.setValue(as.isNone() ? AssistSkill.NONE : AssistSkill.valueOf(as.getSkill().name()));
        boolean showLevel = as.getCap() > 1;
        assistSkillField.setVisible(showLevel);
        assistSkillField.setText(showLevel ? String.valueOf(as.getLevel()) : "");
        boolean isHero = unit instanceof HeroUnit;
        heroTitleCombo.setVisible(isHero);
        prefixTitleCombo.setVisible(!isHero);
        suffixTitleCombo.setVisible(!isHero);

        if (unit instanceof HeroUnit heroUnit) {
            NavigableSet<HeroTitle> unitHeroTitles = HeroTitle.getHeroTitles(heroUnit.getTemplateId());
            heroTitleCombo.setValue(null);
            heroTitleCombo.getItems().setAll(unitHeroTitles);
            heroTitleCombo.setValue(heroUnit.getTitle());

            prefixTitleCombo.getItems().clear();
            suffixTitleCombo.getItems().clear();
            prefixTitleCombo.setValue(null);
            suffixTitleCombo.setValue(null);
        } else {
            GenericUnit genericUnit = (GenericUnit) unit;
            heroTitleCombo.getItems().clear();
            heroTitleCombo.setValue(null);

            int maxRank = GenericTitle.getMaxTitleRank(unit.getGrowth());
            List<GenericTitle> prefixes = new ArrayList<>();
            GameDataLoader.getGenericPrefixDatabase().stream().filter(t -> t.getRank() <= maxRank).forEach(prefixes::add);
            List<GenericTitle> suffixes = new ArrayList<>();
            GameDataLoader.getGenericSuffixDatabase().stream().filter(t -> t.getRank() <= maxRank).forEach(suffixes::add);

            prefixTitleCombo.setValue(null);
            prefixTitleCombo.getItems().setAll(prefixes);
            suffixTitleCombo.setValue(null);
            suffixTitleCombo.getItems().setAll(suffixes);

            prefixTitleCombo.setValue(prefixes.contains(genericUnit.getPrefix()) ? genericUnit.getPrefix() : null);
            suffixTitleCombo.setValue(suffixes.contains(genericUnit.getSuffix()) ? genericUnit.getSuffix() : null);
        }

        List<Equipment> allEquipments = GameDataLoader.getEquipDatabase();
        List<EquipSlot> equipments = unit.getEquipSlots().slots();
        fillEquipCombo(equip1Combo, equipments.get(0), allEquipments);
        fillEquipCombo(equip2Combo, equipments.get(1), allEquipments);
        fillEquipCombo(foodEquipCombo, equipments.get(2), allEquipments);
        if (isNewUnit) {
            populateTemplateCombo(unit);
        }
    }

    private void setupSearchAndFilters() {

        StringConverter<Equipment> equipConverter = new StringConverter<>() {
            @Override
            public String toString(Equipment eq) {
                return eq == null ? "" : eq.name();
            }

            @Override
            public Equipment fromString(String s) {
                return null;
            }
        };
        addNormalSkillCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Skill s) {
                return s == null ? "Add skill..." : s.toString();
            }

            @Override
            public Skill fromString(String s) {
                return null;
            }
        });
        addNormalSkillCombo.valueProperty().addListener((_, _, skill) -> {
            if (skill == null) {
                addSkillCap = Skill.DEFAULT_CAP;
                addSkillValueField.clear();
                addSkillValueField.setVisible(false);
                return;
            }
            addSkillCap = skill.cap;
            boolean fixed = addSkillCap == 1;
            addSkillValueField.setVisible(!fixed);
            String text = addSkillValueField.getText();
            if (fixed) {
                addSkillValueField.setText("1");
            } else if (text.isEmpty() || Integer.parseInt(text) > addSkillCap) {
                addSkillValueField.setText("");
            }
        });
        equip1Combo.setConverter(equipConverter);
        equip2Combo.setConverter(equipConverter);
        foodEquipCombo.setConverter(equipConverter);
        StringConverter<GenericTitle> genTitleConverter = new StringConverter<>() {
            @Override
            public String toString(GenericTitle t) {
                return t == null ? "" : t.getName();
            }

            @Override
            public GenericTitle fromString(String s) {
                return null;
            }
        };
        prefixTitleCombo.setConverter(genTitleConverter);
        suffixTitleCombo.setConverter(genTitleConverter);

        heroTitleCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(HeroTitle t) {
                return t == null ? "" : t.getName();
            }

            @Override
            public HeroTitle fromString(String s) {
                return null;
            }
        });
    }

    public void open(Unit oldUnit, Unit newUnit, DmgCalController controller) {
        this.oldUnit = oldUnit;
        this.newUnit = newUnit;
        addNormalSkillCombo.disableProperty().bind(noSlotsLeft);
        this.dmgCalController = controller;
        populateTemplateCombo(newUnit);
        populateFrom(newUnit, controller);
    }

    private void populateTemplateCombo(Unit unit) {
        updatingTemplateCombo = true;
        try {
            List<UnitTemplate> all = GameDataLoader.getUnitDatabase();
            unitTemplateComboBox.setValue(null);
            unitTemplateComboBox.getItems().setAll(all);
            all.stream().filter(t -> t.id().equals(unit.getTemplateId())).findFirst().ifPresent(unitTemplateComboBox::setValue);
        } finally {
            updatingTemplateCombo = false;
        }
    }

    private static final Comparator<Node> SKILL_LINE_COMPARATOR = Comparator.comparing((Node n) -> ((SkillLine) n).getSkillSource());

    private void addNormalSkill(Skill skill, SkillSource source, int value) {
        skillBox.getChildren().add(new NormalSkillLine(skill, source, value, c -> {
            skillBox.getChildren().remove(c);
            if (source == SkillSource.BASE) {
                newUnit.getBaseSkills().setNormalSkill(skill, 0);
                refreshLimitState();
            }
            refreshAddNormalSkillCombo();
        }));
        if (source == SkillSource.BASE) {
            newUnit.getBaseSkills().setNormalSkill(skill, value);
            refreshLimitState();
        }
        FXCollections.sort(skillBox.getChildren(), SKILL_LINE_COMPARATOR);
    }

    private void addRacialSkill(Race race, RacialSkillType type, SkillSource source, int value) {
        skillBox.getChildren().add(new RacialSkillLine(race, type, source, value, c -> skillBox.getChildren().remove(c)));
        FXCollections.sort(skillBox.getChildren(), SKILL_LINE_COMPARATOR);
    }

    private void addAllSkills(SkillLoadOut loadOut, SkillSource source) {
        loadOut.getNormalSkills().forEach((s, v) -> addNormalSkill(s, source, v));
        for (RacialSkillType t : RacialSkillType.values())
            loadOut.getRacial(t).forEach((r, v) -> addRacialSkill(r, t, source, v));
    }

    private void refreshAddNormalSkillCombo() {
        List<Skill> available = new ArrayList<>(List.of(Skill.values()));
        for (Node n : skillBox.getChildren()) {
            if (n instanceof NormalSkillLine c && c.getSkillSource() == SkillSource.BASE)
                available.remove(c.getSkill());
        }
        addNormalSkillCombo.getItems().setAll(available);
        addNormalSkillCombo.setValue(null);
    }

    @FXML
    private void onAddSkillClicked() {
        Skill skill = addNormalSkillCombo.getValue();
        if (skill == null) return;
        String text = addSkillValueField.getText();
        int value = (text == null || text.isEmpty()) ? 1 : Integer.parseInt(text);
        addNormalSkill(skill, SkillSource.BASE, value);
        refreshAddNormalSkillCombo();
        Platform.runLater(addNormalSkillCombo::requestFocus);
    }

    @FXML
    private void onRaceClicked() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/RaceDialogue.fxml"));
            Parent root = loader.load();
            RaceDialogueController controller = loader.getController();
            controller.setRaces(newUnit);
            DmgCalApplication.showDialog(root, "Race").showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onSlayClicked() {
        openRaceSkillDialog(newUnit.getBaseSkills().getSlays(), 999, "Slay", newUnit.getBaseSkills()::clearSlay, newUnit.getBaseSkills()::putSlay);
    }

    @FXML
    private void onSapClicked() {
        openRaceSkillDialog(newUnit.getBaseSkills().getSaps(), newUnit.getLimit(), "Sap", newUnit.getBaseSkills()::clearSap, newUnit.getBaseSkills()::putSap);
        refreshLimitState();
    }

    @FXML
    private void onDominateClicked() {
        openRaceSkillDialog(newUnit.getBaseSkills().getDominates(), newUnit.getLimit(), "Dominate", newUnit.getBaseSkills()::clearDominate, newUnit.getBaseSkills()::putDominate);
        refreshLimitState();
    }

    private void openRaceSkillDialog(Map<Race, Integer> skillMap, int limit, String title, Runnable clearAction, BiConsumer<Race, Integer> putAction) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/RaceSkillDialogue.fxml"));
            Parent root = loader.load();
            RaceSkillDialogueController controller = loader.getController();
            controller.setRaceSkill(skillMap, limit, clearAction, putAction);
            DmgCalApplication.showDialog(root, title).showAndWait();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ── OK / Cancel ───────────────────────────────────────────────────────────

    @FXML
    private void onOkClicked() {
        if (!validateInputs()) return;

        newUnit.setName(nameField.getText());
        newUnit.setExp(Integer.parseInt(expField.getText().isEmpty() ? "0" : expField.getText()));
        newUnit.setValor(Integer.parseInt(valorField.getText().isEmpty() ? "25" : valorField.getText()));
        newUnit.setCost(Integer.parseInt(costField.getText().isEmpty() ? "12" : costField.getText()));
        newUnit.setLeader(leaderCheck.isSelected());
        for (Node n : skillBox.getChildren()) {
            if (n instanceof NormalSkillLine c  && c.getSkillSource() == SkillSource.BASE)
                newUnit.getBaseSkills().setNormalSkill(c.getSkill(), c.getSkillValue());
        }
        newUnit.getEquipSlots().setEquips(equip1Combo.getValue(), equip2Combo.getValue(), foodEquipCombo.getValue());
        if (newUnit instanceof HeroUnit heroUnit) {
            heroUnit.setTitle(heroTitleCombo.getValue());
        } else {
            GenericUnit genericUnit = (GenericUnit) newUnit;
            genericUnit.setPrefix(prefixTitleCombo.getValue());
            genericUnit.setSuffix(suffixTitleCombo.getValue());
        }
        newUnit.setDesiredStats(Integer.parseInt(hpField.getText().isEmpty() ? "0" : hpField.getText()), Integer.parseInt(atkField.getText().isEmpty() ? "0" : atkField.getText()), Integer.parseInt(defField.getText().isEmpty() ? "0" : defField.getText()), Integer.parseInt(spdField.getText().isEmpty() ? "0" : spdField.getText()));

        dmgCalController.unitUpdated(oldUnit, newUnit, isAttacker);
        closeDialog();
    }


    private boolean validateInputs() {
        boolean hpRequired = hpRow.isVisible() && hpField.getText().isEmpty();
        if (nameField.getText().isEmpty() || hpRequired || atkField.getText().isEmpty() || spdField.getText().isEmpty()) {
            DmgCalApplication.showAlert("Invalid Input", "All fields must be filled out.");
            return false;
        }
        return true;
    }

    @FXML
    private void onCancelClicked() {
        closeDialog();
    }

    private void closeDialog() {
        ((Stage) nameField.getScene().getWindow()).close();
    }

}
