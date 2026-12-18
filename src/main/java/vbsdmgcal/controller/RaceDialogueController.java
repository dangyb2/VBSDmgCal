package vbsdmgcal.controller;

import javafx.fxml.FXML;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.ui.TraitToggle;
import vbsdmgcal.model.unit.Unit;

import java.util.List;

public class RaceDialogueController {
    @FXML
    private FlowPane racePane;
    private Unit unit;
    private final List<TraitToggle> traitToggles = TraitToggle.createRaceToggles();

// --- Inside RaceDialogueController.java ---

    public void setRaces(Unit unit) {
        this.unit = unit;
        racePane.getChildren().clear();
        for (TraitToggle traitToggle : traitToggles) {
            racePane.getChildren().add(traitToggle);
            traitToggle.setSelected(unit.hasRace((Race)traitToggle.getTrait()));
        }
    }

    @FXML
    private void handleOk() {
        unit.getRaces().clear();

        for (TraitToggle traitToggle : traitToggles) {
            if (traitToggle.isSelected()) {
                unit.getRaces().add((Race) traitToggle.getTrait());
            }
        }
        handleClose();
    }
    @FXML
    private void handleCancel() {
        handleClose();
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) racePane.getScene().getWindow();
        stage.close();
    }
}