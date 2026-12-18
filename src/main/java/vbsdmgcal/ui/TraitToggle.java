package vbsdmgcal.ui;

import javafx.beans.value.ObservableValue;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TraitToggle extends ToggleButton {
    private final Trait trait;

    public TraitToggle(@NotNull Trait trait) {
        this.trait = trait;
        String path = trait.getIconPath();
        ImageView image = new ImageView(
                new Image(Objects.requireNonNull(getClass().getResource(path)).toExternalForm())
        );
        image.setFitHeight(16);
        image.setFitWidth(16);
        this.setTooltip(new Tooltip(trait.toString()));
        this.setGraphic(image);

    }

    public static List<TraitToggle> createRaceToggles() {
        List<TraitToggle> res = new ArrayList<>();
        for (Race race : Race.VALID_OWNED_RACE) {
            res.add(new TraitToggle(race));
        }
        return res;
    }

    public Trait getTrait() {
        return this.trait;
    }

    public void bindDisable(ObservableValue<? extends Boolean> observable) {
        this.disableProperty().bind(observable);
    }
}