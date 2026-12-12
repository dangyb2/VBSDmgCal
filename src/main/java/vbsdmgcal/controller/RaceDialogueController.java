package vbsdmgcal.controller;

import javafx.fxml.FXML;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import vbsdmgcal.ui.RaceToggle;
import vbsdmgcal.model.unit.Unit;

import java.util.List;

public class RaceDialogueController {
    @FXML
    private FlowPane racePane;
    private Unit unit;
    private final List<RaceToggle> raceToggles = RaceToggle.createRaceToggles();

// --- Inside RaceDialogueController.java ---

    public void setRaces(Unit unit) {
        this.unit = unit;
        racePane.getChildren().clear();
        for (RaceToggle raceToggle : raceToggles) {
            racePane.getChildren().add(raceToggle);
            raceToggle.setSelected(unit.hasRace(raceToggle.getRace()));
        }
    }

    @FXML
    private void handleOk() {
        unit.getRaces().clear();

        for (RaceToggle raceToggle : raceToggles) {
            if (raceToggle.isSelected()) {
                unit.getRaces().add(raceToggle.getRace());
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