package vbsdmgcal.controller;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.ui.TraitToggle;
import vbsdmgcal.ui.TraitSkillInput;

import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;

import static vbsdmgcal.model.trait.MoonCycle.VALID_FOR_SKILL;

public class TraitSkillDialogueController {
    @FXML
    private FlowPane skillPane;
    @FXML
    private Button okButton;
    private Set<TraitSkillInput> traitSkillInputs;
    private Runnable clearAction;
    private BiConsumer<Trait, Integer> putAction;
    private final IntegerProperty limit = new SimpleIntegerProperty();
    public void setRaceSkill(Map<Trait, Integer> readOnlyMap, int limit,
                             Runnable clearAction, BiConsumer<Trait, Integer> putAction) {
        this.clearAction = clearAction;
        this.putAction = putAction;
        this.limit.set(limit);
        skillPane.getChildren().clear();

        Comparator<TraitSkillInput> comparator = Comparator
                .comparing((TraitSkillInput in) -> !readOnlyMap.containsKey(in.getRaceBox().getTrait()))
                .thenComparing(in -> in.getRaceBox().getTrait(), Trait.COMPARATOR);
        this.traitSkillInputs = new TreeSet<>(comparator);

        for (Race race : Race.values()) addTrait(race, readOnlyMap);
        for (MoonCycle cycle : VALID_FOR_SKILL)
            addTrait(cycle, readOnlyMap);

        skillPane.getChildren().addAll(traitSkillInputs);

        BooleanBinding anyMissing = Bindings.createBooleanBinding(() -> false);
        for (TraitSkillInput input : traitSkillInputs) anyMissing = anyMissing.or(input.missingValue());
        okButton.disableProperty().bind(anyMissing);
    }

    private void addTrait(Trait trait, Map<Trait, Integer> existing) {
        TraitSkillInput input = new TraitSkillInput(new TraitToggle(trait));
        TraitToggle toggle = input.getRaceBox();
        toggle.setOnAction(_ -> limit.set(limit.get() + (toggle.isSelected() ? -1 : 1)));
        toggle.bindDisable(limit.lessThanOrEqualTo(0).and(toggle.selectedProperty().not()));
        Integer level = existing.get(trait);
        if (level != null) {
            toggle.setSelected(true);
            input.setSkillValue(level);
        }
        traitSkillInputs.add(input);
    }
    @FXML
    private void handleOk() {
        clearAction.run();
        traitSkillInputs.forEach(traitSkillInput -> {
            if (traitSkillInput.isSelected()) {
                // Run the action to put the new value directly into the Unit/Attacker
                putAction.accept(
                        traitSkillInput.getRaceBox().getTrait(),
                        traitSkillInput.getSkillValue()
                );
            }
        });
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) skillPane.getScene().getWindow();
        stage.close();
    }
}