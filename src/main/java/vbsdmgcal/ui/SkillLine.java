package vbsdmgcal.ui;

import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import vbsdmgcal.model.skill.SkillSource;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public abstract class SkillLine extends HBox {
    protected static final PseudoClass INACTIVE = PseudoClass.getPseudoClass("inactive");

    protected final Label nameLabel;
    protected final TextField valField;
    protected final SkillSource skillSource;
    private final int cap;

    protected SkillLine(SkillSource skillSource, String name, int cap, int initial,
                        Consumer<SkillLine> onRemove) {
        super(10);
        this.skillSource = skillSource;
        this.cap = cap;
        getStyleClass().add("skill-line");

        nameLabel = new Label(name);
        nameLabel.getStyleClass().addAll("skill-name", SourceStyle.of(skillSource));

        valField = new TextField();
        valField.getStyleClass().add("skill-value");
        valField.setTextFormatter(new TextFormatter<>(clampFilter(cap)));
        valField.setText(String.valueOf(Math.clamp(initial, 1, cap)));
        valField.textProperty().addListener((_, _, _) -> updateStyle());
        valField.setEditable(skillSource == SkillSource.BASE);

        // A cap of 1 is an on/off skill: keep the value, hide the editor.
        if (cap == 1) {
            valField.setVisible(false);
            valField.setManaged(false);
        }

        getChildren().addAll(nameLabel, valField);

        if (onRemove != null) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button removeBtn = new Button("✕");
            removeBtn.getStyleClass().add("skill-remove");
            removeBtn.setTooltip(new Tooltip("Remove skill"));
            removeBtn.setAccessibleText("Remove " + name);
            removeBtn.setOnAction(_ -> onRemove.accept(this));

            getChildren().addAll(spacer, removeBtn);
        }

        updateStyle();
    }
    public void setOnValueChanged(Consumer<SkillLine> listener) {
        valField.textProperty().addListener((_, _, _) -> listener.accept(this));
    }
    private static UnaryOperator<TextFormatter.Change> clampFilter(int cap) {
        return change -> {
            String next = change.getControlNewText();
            if (next.isEmpty()) return change;

            String digits = next.replaceAll("\\D", "");
            if (digits.isEmpty()) return null;

            String trimmed = digits.replaceFirst("^0+(?=\\d)", "");
            int parsed = trimmed.length() > 9 ? cap : Integer.parseInt(trimmed);
            int value = Math.clamp(parsed, 1, cap);
            String fixed = String.valueOf(value);

            if (fixed.equals(next)) return change;

            change.setRange(0, change.getControlText().length());
            change.setText(fixed);
            change.selectRange(fixed.length(), fixed.length());
            return change;
        };
    }

    public SkillSource getSkillSource() {
        return skillSource;
    }

    public int getCap() {
        return cap;
    }

    public int getSkillValue() {
        String t = valField.getText();
        return (t == null || t.isEmpty()) ? 0 : Integer.parseInt(t);
    }

    protected void updateStyle() {
        pseudoClassStateChanged(INACTIVE, getSkillValue() <= 0);
    }
}