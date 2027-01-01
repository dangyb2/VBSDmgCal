package vbsdmgcal.ui;

import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.TraitSkillType;
import vbsdmgcal.model.stats.NonUnitStats;
import vbsdmgcal.model.trait.MoonCycle;

import java.util.function.Function;

/** Hover text and search for combo boxes of titles and equipment. */
public final class InfoTooltips {
    private InfoTooltips() {}
    public static final String MOON_PREFIX = "Moon: ";
    public static String describe(NonUnitStats stats, SkillLoadOut skills) {
        StringBuilder b = new StringBuilder();
        if (stats.atk() != 0) b.append("ATK ").append(stats.atk()).append('\n');
        if (stats.def() != 0) b.append("DEF ").append(stats.def()).append('\n');
        if (stats.spd() != 0) b.append("SPD ").append(stats.spd()).append('\n');
        if (stats.wis() != 0) b.append("WIS ").append(stats.wis()).append('\n');
        skills.getNormalSkills().forEach((s, lv) -> {
            b.append(s);
            if (s.cap != 1 || lv != 1) b.append(' ').append(lv); // "1" says nothing if it is the maximum
            b.append('\n');
        });
        for (TraitSkillType type : TraitSkillType.values()) {
            skills.getTraits(type).forEach((trait, lv) ->
                    b.append(type).append(' ').append(trait).append(' ').append(lv).append('\n'));
        }
        return b.toString().strip();
    }

    /**
     * Sets up a SearchableComboBox: it shows names, can be searched by name or skill,
     * and describes each item on hover. Replaces setConverter.
     */
    public static <T> void install(ComboBox<T> combo, Function<T, String> name,
                                   Function<T, SkillLoadOut> skills, Function<T, String> info) {
        // SearchableComboBox searches the converter's text, so that text includes the skills...
        combo.setConverter(new StringConverter<>() {
            @Override public String toString(T item) {
                if (item == null) return "";
                StringBuilder b = new StringBuilder(name.apply(item));
                SkillLoadOut loadOut = skills.apply(item);
                loadOut.getNormalSkills().keySet().forEach(s -> b.append('\n').append(s));
                for (TraitSkillType type : TraitSkillType.values()) {
                    loadOut.getTraits(type).keySet().forEach(trait ->
                            b.append('\n').append(type).append(' ').append(trait));
                }
                return b.toString();
            }
            @Override public T fromString(String s) { return null; }
        });
        // ...while the cells show only the name
        combo.setButtonCell(cell(combo, name, info));
        combo.setCellFactory(_ -> cell(combo, name, info));
        combo.valueProperty().addListener((_, _, v) ->
                combo.setTooltip(v == null ? null : tooltip(info.apply(v))));
    }

    private static <T> ListCell<T> cell(ComboBox<T> combo, Function<T, String> name,
                                        Function<T, String> info) {
        return new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                boolean blank = empty || item == null;
                // index -1 is the closed box, which shows the prompt when nothing is selected
                setText(!blank ? name.apply(item) : getIndex() < 0 ? combo.getPromptText() : null);
                setTooltip(blank ? null : tooltip(info.apply(item)));
            }
        };
    }

    private static Tooltip tooltip(String text) {
        if (text.isEmpty()) return null;
        VBox lines = new VBox();
        // the popup does not see stylesheets declared in the dialog's FXML
        lines.getStylesheets().add(InfoTooltips.class.getResource("/css/style.css").toExternalForm());
        text.lines().forEach(line -> lines.getChildren().add(label(line)));
        Tooltip tooltip = new Tooltip();
        tooltip.setGraphic(lines);
        tooltip.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        tooltip.setShowDelay(Duration.millis(150));   // the default is 1 second
        tooltip.setShowDuration(Duration.INDEFINITE); // stay up while hovering
        return tooltip;
    }

    /** One line of a description, with ATK, DEF and SPD in the main screen's colours. */
    private static Label label(String line) {
        Label label = new Label(line);
        label.getStyleClass().add("tooltip-line");   // new
        if (line.startsWith("ATK ")) label.getStyleClass().add("stat-atk");
        else if (line.startsWith("DEF ")) label.getStyleClass().add("stat-def");
        else if (line.startsWith("SPD ")) label.getStyleClass().add("stat-spd");
        else if (line.startsWith("WIS ")) label.getStyleClass().add("stat-wis");
        if (line.startsWith(MOON_PREFIX)) {
            MoonCycle moon = MoonCycle.valueOf(line.substring(MOON_PREFIX.length()));
            Image img = IconCombo.loadIcon(moon.getIconPath());
            if (img != null) {
                ImageView icon = new ImageView(img);
                icon.setFitWidth(16);
                icon.setFitHeight(16);
                icon.setPreserveRatio(true);
                label.setText(null);
                label.setGraphic(icon);
            }
        }
        return label;
    }
}
