package vbsdmgcal.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import vbsdmgcal.model.unit.Unit;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** An icon-only ComboBox bound to one enum property of the current Unit. */
public final class IconCombo<T extends Enum<T>> {
    private static final double ICON_SIZE = 18;
    private static final Map<String, Optional<Image>> CACHE = new ConcurrentHashMap<>();

    private final ComboBox<T> combo;
    private final Supplier<Unit> unitSource;
    private final Function<Unit, T> getter;
    private boolean populating;

    private IconCombo(ComboBox<T> combo, Supplier<Unit> unitSource, Function<Unit, T> getter,
                      BiConsumer<Unit, T> setter, T none, T[] all, Function<T, String> iconPath) {
        this.combo = combo;
        this.unitSource = unitSource;
        this.getter = getter;

        setup(combo, none, all, iconPath);               // look and items

        combo.valueProperty().addListener((_, _, v) -> {
            Unit u = unitSource.get();
            if (populating || u == null || v == null) return;
            setter.accept(u, v);
        });
    }

    /** Styles any ComboBox<enum> as an icon-only picker. No Unit involved. */
    public static <T extends Enum<T>> void setup(ComboBox<T> combo, T none, T[] all,
                                                 Function<T, String> iconPath) {
        combo.getItems().setAll(all);
        combo.setCellFactory(_ -> cell(none, iconPath));
        combo.setButtonCell(cell(none, iconPath));
        combo.getStyleClass().add("icon-combo");
        combo.setMaxWidth(Double.MAX_VALUE);

        if (combo.getParent() instanceof StackPane holder) {
            Region arrow = new Region();
            arrow.getStyleClass().add("icon-combo-arrow");
            arrow.setMouseTransparent(true);
            StackPane.setAlignment(arrow, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(arrow, new Insets(0, 3, 3, 0));
            holder.getChildren().add(arrow);
        }
    }
    public static <T extends Enum<T>> IconCombo<T> bind(
            ComboBox<T> combo, Supplier<Unit> unitSource, Function<Unit, T> getter,
            BiConsumer<Unit, T> setter, T none, T[] all, Function<T, String> iconPath) {
        return new IconCombo<>(combo, unitSource, getter, setter, none, all, iconPath);
    }

    public void refresh() {
        Unit u = unitSource.get();
        populating = true;
        try {
            combo.setValue(u == null ? null : getter.apply(u));
        } finally {
            populating = false;
        }
    }

    private static <T extends Enum<T>> ListCell<T> cell(T none, Function<T, String> iconPath) {
        ImageView view = new ImageView();
        view.setFitWidth(ICON_SIZE);
        view.setFitHeight(ICON_SIZE);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(null);
                setTooltip(null);
                if (empty || item == null) return;

                Image img = loadIcon(iconPath.apply(item));
                if (img != null) {
                    view.setImage(img);
                    setGraphic(view);
                } else {
                    setText(item == none ? "–" : item.name());   // text fallback
                }
                setTooltip(new Tooltip(item == none ? "None" : item.toString()));
            }
        };
    }

    /** Returns the icon, or null if the resource is missing. Misses are cached too. */
    public static Image loadIcon(String path) {
        if (path == null) return null;
        return CACHE.computeIfAbsent(path, p -> {
            try (var in = IconCombo.class.getResourceAsStream(p)) {
                return in == null ? Optional.empty()
                        : Optional.of(new Image(in, 0, 0, true, true));
            } catch (IOException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }
}