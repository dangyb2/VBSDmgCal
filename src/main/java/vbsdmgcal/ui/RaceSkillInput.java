package vbsdmgcal.ui;

import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import vbsdmgcal.model.skill.Skill;

public class RaceSkillInput extends HBox {
    private final TextField skillValueInput;
    private final RaceToggle raceToggle;

    public RaceSkillInput(RaceToggle raceToggle) {
        super(5);
        this.raceToggle = raceToggle;
        setAlignment(Pos.CENTER_LEFT);

        skillValueInput = new TextField();
        skillValueInput.setPromptText("Value");
        skillValueInput.setPrefWidth(50);
        skillValueInput.disableProperty().bind(raceToggle.selectedProperty().not());
        skillValueInput.textProperty().addListener((_, _, newVal) -> {

            String sanitized = newVal.replaceAll("\\D", "");
            if (sanitized.isEmpty()) {
                skillValueInput.setText("");
                return;
            }
            int value = Math.clamp(Long.parseLong(sanitized), 1, Skill.DEFAULT_CAP);
            skillValueInput.setText(String.valueOf(value));
        });
        getChildren().addAll(raceToggle, skillValueInput);
    }

    public boolean isSelected() {
        return raceToggle.isSelected();
    }

    public int getSkillValue() throws NumberFormatException {
        return Integer.parseInt(skillValueInput.getText());
    }

    public RaceToggle getRaceBox() {
        return this.raceToggle;
    }

    public void setSkillValue(int value) {
        skillValueInput.setText(String.valueOf(value));
    }

}