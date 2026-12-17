package vbsdmgcal.util;

import org.controlsfx.control.SearchableComboBox;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

public final class ComboUtil {
    private ComboUtil() {}

    public static <T> void keepValueOnFilter(SearchableComboBox<T> combo, BooleanSupplier populating) {
        AtomicReference<T> last = new AtomicReference<>();
        combo.valueProperty().addListener((_, _, v) -> {
            if (v != null) last.set(v);
            else if (populating.getAsBoolean()) last.set(null);
        });
        combo.setOnHidden(_ -> {
            T prev = last.get();
            if (!populating.getAsBoolean() && combo.getValue() == null && prev != null)
                combo.setValue(prev);
        });
    }
}