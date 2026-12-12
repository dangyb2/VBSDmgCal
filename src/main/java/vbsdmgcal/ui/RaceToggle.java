package vbsdmgcal.ui;

import javafx.beans.value.ObservableValue;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.race.Race;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class RaceToggle extends ToggleButton {
    private final Race race;

    public RaceToggle(@NotNull Race race) {
        this.race = race;
        String path = race.getIconPath();
        ImageView image = new ImageView(
                new Image(Objects.requireNonNull(getClass().getResource(path)).toExternalForm())
        );
        image.setFitHeight(16);
        image.setFitWidth(16);
        this.setTooltip(new Tooltip(race.toString()));
        this.setGraphic(image);

    }

    public static List<RaceToggle> createRaceToggles() {
        List<RaceToggle> res = new ArrayList<>();
        for (Race race : Race.validOwnedRace) {
            res.add(new RaceToggle(race));
        }
        return res;
    }

    public Race getRace() {
        return this.race;
    }

    public void bindDisable(ObservableValue<? extends Boolean> observable) {
        this.disableProperty().bind(observable);
    }
}