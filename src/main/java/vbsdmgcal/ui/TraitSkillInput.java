package vbsdmgcal.ui;

import javafx.beans.binding.BooleanBinding;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import vbsdmgcal.model.skill.Skill;

public class TraitSkillInput extends HBox {
    private final TextField skillValueInput;
    private final TraitToggle traitToggle;

    public TraitSkillInput(TraitToggle traitToggle) {
        super(5);
        this.traitToggle = traitToggle;
        setAlignment(Pos.CENTER_LEFT);

        skillValueInput = new TextField();
        skillValueInput.setPromptText("Value");
        skillValueInput.setPrefWidth(50);
        skillValueInput.disableProperty().bind(traitToggle.selectedProperty().not());
        skillValueInput.textProperty().addListener((_, _, newVal) -> {

            String sanitized = newVal.replaceAll("\\D", "");
            if (sanitized.isEmpty()) {
                skillValueInput.setText("");
                return;
            }
            int value = Math.clamp(Long.parseLong(sanitized), 1, Skill.DEFAULT_CAP);
            skillValueInput.setText(String.valueOf(value));
        });
        getChildren().addAll(traitToggle, skillValueInput);
    }

    /** True while the trait is ticked but has no value. */
    public BooleanBinding missingValue() {
        return traitToggle.selectedProperty().and(skillValueInput.textProperty().isEmpty());
    }

    public boolean isSelected() {
        return traitToggle.isSelected();
    }

    public int getSkillValue() throws NumberFormatException {
        return Integer.parseInt(skillValueInput.getText());
    }

    public TraitToggle getRaceBox() {
        return this.traitToggle;
    }

    public void setSkillValue(int value) {
        skillValueInput.setText(String.valueOf(value));
    }

}