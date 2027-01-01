package vbsdmgcal.controller.unitdialouge;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.app.DmgCalApplication;
import vbsdmgcal.controller.DmgCalController;
import vbsdmgcal.controller.RaceDialogueController;
import vbsdmgcal.model.skill.TraitSkillType;
import vbsdmgcal.io.GameDataLoader;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.unit.GenericUnit;
import vbsdmgcal.model.unit.HeroUnit;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.model.unit.UnitTemplate;
import vbsdmgcal.ui.IconCombo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class UnitDialogueController {
    @FXML
    private Button raceButton, slayButton, sapButton, dominateButton, boostButton, commandButton;
    @FXML
    private SearchableComboBox<UnitTemplate> unitTemplateComboBox;
    @FXML
    private VBox skillBox, teamBox;
    @FXML
    private TextField nameField, hpField, atkField, defField, spdField, wisField, expField,
            levelField, loyaltyField, valorField, costField, addSkillValueField;
    @FXML
    private Button addSkillBtn;
    @FXML
    private SearchableComboBox<HeroTitle> heroTitleCombo;
    @FXML
    private SearchableComboBox<GenericTitle> prefixTitleCombo, suffixTitleCombo;
    @FXML
    private SearchableComboBox<Equipment> equip1Combo, equip2Combo, foodEquipCombo;
    @FXML
    private SearchableComboBox<Skill> addNormalSkillCombo;
    @FXML
    private ToggleButton leaderToggle;
    @FXML
    private Button saveAsCopyBtn;
    @FXML
    private ComboBox<UnitClass> unitClassCombo;
    @FXML
    private ComboBox<MoonCycle> moon1Combo, moon2Combo;
    private Unit oldUnit, newUnit;
    private boolean isAttacker;
    private DmgCalController dmgCalController;
    private boolean updatingTemplateCombo;
    private boolean populating;

    private final ImageView leaderIconView = new ImageView();
    private final List<IconCombo<?>> iconCombos = new ArrayList<>();
    private StatsSection statsSection;
    private EquipmentSection equipmentSection;
    private TitleSection titleSection;
    private SkillSection skillSection;
    private final CheckBox assistCheck = new CheckBox();
    private TeamSection teamSection;              // null while editing a teammate
    private List<TeamSection> divisionSections = List.of();   // own division first
    private Consumer<Unit> teammateDone;          // set only while editing a teammate

    public void setup(boolean isAttacker) {
        this.isAttacker = isAttacker;
        statsSection = new StatsSection(hpField, atkField, defField, spdField, wisField,
                expField, levelField, loyaltyField, valorField, costField);
        equipmentSection = new EquipmentSection(equip1Combo, equip2Combo, foodEquipCombo, this::onBuildChanged);
        titleSection = new TitleSection(heroTitleCombo, prefixTitleCombo, suffixTitleCombo, this::onBuildChanged);
        skillSection = new SkillSection(skillBox, addNormalSkillCombo, addSkillValueField,
                addSkillBtn, assistCheck, statsSection::refreshStats);
        skillSection.showRacesOnHover(raceButton);
        skillSection.showTraitSkillOnHover(slayButton, TraitSkillType.SLAY);
        skillSection.showTraitSkillOnHover(sapButton, TraitSkillType.SAP);
        skillSection.showTraitSkillOnHover(dominateButton, TraitSkillType.DOMINATE);
        skillSection.showTraitSkillOnHover(boostButton, TraitSkillType.BOOST);
        skillSection.showTraitSkillOnHover(commandButton, TraitSkillType.COMMAND);
        setupTemplateDropdown();
        setupIconButtons();
        setupLeaderToggle();
        // The field follows every change to this unit's WIS: level, gear, titles, typing.
        wisField.textProperty().addListener((_, _, _) -> updateDivisionWis());
        assistCheck.selectedProperty().addListener((_, _, sel) -> {
            if (!populating && newUnit != null) newUnit.setAssisting(sel);
        });
        nameField.textProperty().addListener((_, _, _) -> {
            if (teamSection != null) teamSection.refresh();
        });
    }

    /**
     * Equipment, title or leader changed: skill lines and stats both depend on them.
     */
    private void updateDivisionWis() {
        if (teamSection == null) {                     // editing a teammate: division not known
            skillSection.showDivisionWis(null);
            return;
        }
        teamSection.refresh();
        skillSection.showDivisionWis(teamSection.divisionWis());
    }

    private void onBuildChanged() {
        skillSection.refreshDerived();
        statsSection.refreshStats();
        if (teamSection != null) teamSection.refresh();
        refreshMoonCombos();
    }

    private void refreshMoonCombos() {
        iconCombos.forEach(IconCombo::refresh);
        boolean lock1 = false, lock2 = false;
        if (newUnit instanceof GenericUnit g) {
            lock1 = g.getPrefix().getMoonCycle() != MoonCycle.NONE;
            lock2 = g.getSuffix().getMoonCycle() != MoonCycle.NONE;
        }
        moon1Combo.setDisable(lock1);
        moon2Combo.setDisable(lock2);
    }

    private void setupIconButtons() {
        iconCombos.add(IconCombo.bind(unitClassCombo, () -> newUnit, Unit::getUnitClass, Unit::setUnitClass,
                UnitClass.NONE, UnitClass.values(), UnitClass::getIconPath));
        iconCombos.add(IconCombo.bind(moon1Combo, () -> newUnit, Unit::getMoonCycle1, Unit::setMoonCycle1,
                MoonCycle.NONE, MoonCycle.values(), MoonCycle::getIconPath));
        iconCombos.add(IconCombo.bind(moon2Combo, () -> newUnit, Unit::getMoonCycle2, Unit::setMoonCycle2,
                MoonCycle.NONE, MoonCycle.values(), MoonCycle::getIconPath));
    }

    private void setupLeaderToggle() {
        leaderIconView.setFitWidth(24);
        leaderIconView.setFitHeight(24);
        leaderIconView.setPreserveRatio(true);
        leaderIconView.setSmooth(true);
        leaderToggle.setGraphic(leaderIconView);
        leaderToggle.selectedProperty().addListener((_, _, sel) -> {
            updateLeaderIcon(sel);
            if (populating || newUnit == null) return;
            newUnit.setLeader(sel);
            onBuildChanged();
        });
    }

    private void updateLeaderIcon(boolean selected) {
        leaderIconView.setImage(IconCombo.loadIcon(
                selected ? "/icons/leader_selected.png" : "/icons/leader_unselected.png"));
    }

    // ── template dropdown ────────────────────────────────────────────────────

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

    private void populateTemplateCombo(Unit unit) {
        updatingTemplateCombo = true;
        try {
            List<UnitTemplate> all = GameDataLoader.getUnitDatabase();
            unitTemplateComboBox.setValue(null);
            unitTemplateComboBox.getItems().setAll(all);
            all.stream().filter(t -> t.id().equals(unit.getTemplateId()))
                    .findFirst().ifPresent(unitTemplateComboBox::setValue);
        } finally {
            updatingTemplateCombo = false;
        }
    }

    private void applyTemplate(UnitTemplate template) {
        newUnit = template.isHero() ? new HeroUnit(template) : new GenericUnit(template);
        populateFrom(newUnit, dmgCalController);
        if (teamSection != null) teamSection.refresh();

    }

    public void open(Unit oldUnit, Unit newUnit, DmgCalController controller, boolean editingExisting) {
        saveAsCopyBtn.setVisible(editingExisting);
        saveAsCopyBtn.setManaged(editingExisting);
        this.oldUnit = oldUnit;
        this.newUnit = newUnit;
        this.dmgCalController = controller;
        populateTemplateCombo(newUnit);
        populateFrom(newUnit, controller);
        showTeam(oldUnit.getTeammates(), oldUnit.getOtherDivisions());
    }

    /**
     * Replaces the legion shown in the dialog. It is applied only if the dialog is confirmed.
     */
    public void showTeam(List<Unit> team, List<List<Unit>> others) {
        List<TeamSection> sections = new ArrayList<>();
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        var tabWidth = tabs.widthProperty().divide(3).subtract(20);
        tabs.tabMinWidthProperty().bind(tabWidth);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        for (int i = 0; i < 3; i++) {
            VBox box = new VBox(6);
            boolean own = i == 0;
            sections.add(new TeamSection(box, "Members",
                    own ? Unit.MAX_TEAMMATES : Unit.MAX_TEAMMATES + 1,
                    oldUnit, own ? team : others.get(i - 1), isAttacker, dmgCalController,
                    () -> sections.stream().flatMap(s -> s.teammates().stream()).toList(),
                    own ? this::makeMain : null,
                    leaderToggle.selectedProperty(), assistCheck.selectedProperty(),
                    own ? () -> newUnit.totalStats().wis() : () -> 0,
                    () -> newUnit, nameField::getText));
            tabs.getTabs().add(new Tab(own ? "Current Division" : "Ally Division", box));
        }
        VBox.setVgrow(tabs, Priority.ALWAYS);
        teamBox.getChildren().setAll(tabs);
        divisionSections = sections;
        teamSection = sections.getFirst();
        teamSection.onMembersChanged(this::updateDivisionWis);
        updateDivisionWis();
    }

    /**
     * Edits a teammate: no teammates column, and the result goes to {@code done}.
     */
    public void openTeammate(Unit copy, DmgCalController controller, Consumer<Unit> done) {
        saveAsCopyBtn.setVisible(false);
        saveAsCopyBtn.setManaged(false);
        teamBox.setVisible(false);
        teamBox.setManaged(false);
        this.newUnit = copy;
        this.dmgCalController = controller;
        this.teammateDone = done;
        populateTemplateCombo(copy);
        populateFrom(copy, controller);
    }

    public void populateFrom(Unit unit, DmgCalController controller) {
        withoutListeners(() -> doPopulate(unit, controller));
    }

    private void doPopulate(Unit unit, DmgCalController controller) {
        this.newUnit = unit;
        this.dmgCalController = controller;
        nameField.setText(unit.getName());
        statsSection.populate(unit);
        equipmentSection.populate(unit);
        titleSection.populate(unit);
        skillSection.populate(unit);
        leaderToggle.setSelected(unit.isLeader());
        assistCheck.setSelected(unit.isAssisting());
        updateLeaderIcon(unit.isLeader());
        refreshMoonCombos();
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

    // ── buttons ──────────────────────────────────────────────────────────────

    @FXML
    private void onAddSkillClicked() {
        skillSection.addSelected();
    }

    @FXML
    private void onSlayClicked() {
        skillSection.editSlays();
    }

    @FXML
    private void onSapClicked() {
        skillSection.editSaps();
    }

    @FXML
    private void onDominateClicked() {
        skillSection.editDominates();
    }

    @FXML
    private void onBoostClicked() {
        skillSection.editBoosts();
    }

    @FXML
    private void onCommandClicked() {
        skillSection.editCommands();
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
            DmgCalApplication.showAlert("Error", "Could not open the Race dialog: " + e.getMessage());
        }
    }

    @FXML
    private void onOkClicked() {
        if (!commitEdits()) return;
        if (teammateDone != null) {
            teammateDone.accept(newUnit);
        } else {
            apply();
        }
        closeDialog();
    }

    private void apply() {
        // Teammates first, so that the owner's replacement also reaches their teams.
        divisionSections.forEach(s -> s.forEachEdit(dmgCalController::replaceUnit));
        dmgCalController.unitUpdated(oldUnit, newUnit, isAttacker);
    }

    /**
     * Saves this dialog, then opens the teammate with this unit and the others as its team.
     */
    private void makeMain(Unit teammate) {
        if (!commitEdits()) return;
        apply();
        List<Unit> team = new ArrayList<>();
        team.add(newUnit);
        newUnit.getTeammates().stream().filter(u -> u != teammate).forEach(team::add);
        divisionSections.forEach(s -> s.applyRoles(newUnit));
        List<List<Unit>> others = newUnit.getOtherDivisions();
        DmgCalController controller = dmgCalController;
        closeDialog();
        Platform.runLater(() -> controller.openAsMain(teammate, team, others, isAttacker));
    }

    /**
     * Keeps the original unit and adds the edited one beside it.
     */
    @FXML
    private void onSaveAsCopyClicked() {
        if (!commitEdits()) return;
        if (newUnit.getName().equals(oldUnit.getName()))
            newUnit.setName(newUnit.getName() + " (copy)");
        divisionSections.forEach(TeamSection::detachEdits);
        dmgCalController.unitAddedAsCopy(newUnit, isAttacker);
        closeDialog();
    }

    /**
     * Writes the form into {@code newUnit}; false (after telling the user) if it is invalid.
     */
    private boolean commitEdits() {
        statsSection.commitAll();                     // in case a field still has focus
        if (nameField.getText().isEmpty()) {
            DmgCalApplication.showAlert("Invalid Input", "Name must not be empty.");
            return false;
        }
        newUnit.setName(nameField.getText());
        skillSection.commit();
        if (teamSection != null) {
            newUnit.setTeammates(teamSection.teammates());
            newUnit.setOtherDivisions(divisionSections.stream().skip(1).map(TeamSection::teammates).toList());
            divisionSections.forEach(s -> s.applyRoles(newUnit));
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