package vbsdmgcal.controller;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.ui.RaceToggle;
import vbsdmgcal.ui.RaceSkillInput;

import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;

public class RaceSkillDialogueController {
    @FXML
    private FlowPane skillPane;
    private Set<RaceSkillInput> raceSkillInputs;
    private Runnable clearAction;
    private BiConsumer<Race, Integer> putAction;
    private final IntegerProperty limit = new SimpleIntegerProperty();
    public void setRaceSkill(Map<Race, Integer> readOnlyMap, int limit,Runnable clearAction, BiConsumer<Race, Integer> putAction) {
        this.clearAction = clearAction;
        this.putAction = putAction;
        this.limit.set(limit);
        skillPane.getChildren().clear();
        Comparator<RaceSkillInput> comparator = Comparator
                .comparing((RaceSkillInput input) -> !readOnlyMap.containsKey(input.getRaceBox().getRace()))
                .thenComparing(input -> input.getRaceBox().getRace());

        this.raceSkillInputs = new TreeSet<>(comparator);
        for (Race race : Race.values()) {
            RaceSkillInput raceSkillInput = new RaceSkillInput(new RaceToggle(race));
            RaceToggle raceToggle = raceSkillInput.getRaceBox();
            raceToggle.setOnAction(_ -> this.limit.set(this.limit.get() + (raceToggle.isSelected() ? -1 : 1)));
            raceToggle.bindDisable(this.limit.lessThanOrEqualTo(0).and(raceToggle.selectedProperty().not()));
            if (readOnlyMap.containsKey(race)) {
                raceSkillInput.getRaceBox().setSelected(true);
                raceSkillInput.setSkillValue(readOnlyMap.get(race));
            }
            raceSkillInputs.add(raceSkillInput);

        }
        skillPane.getChildren().addAll(raceSkillInputs);
    }

    @FXML
    private void handleOk() {
        clearAction.run();
        raceSkillInputs.forEach(raceSkillInput -> {
            if (raceSkillInput.isSelected()) {
                // Run the action to put the new value directly into the Unit/Attacker
                putAction.accept(
                        raceSkillInput.getRaceBox().getRace(),
                        raceSkillInput.getSkillValue()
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