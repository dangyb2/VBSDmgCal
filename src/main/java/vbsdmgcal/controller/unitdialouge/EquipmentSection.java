package vbsdmgcal.controller.unitdialouge;

import javafx.util.StringConverter;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.io.GameDataLoader;
import vbsdmgcal.model.equipment.EquipSlot;
import vbsdmgcal.model.equipment.EquipType;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.equipment.EquipmentLoadOut;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.ComboUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

final class EquipmentSection {
    private final Runnable onChanged;
    private Unit unit;
    private boolean populating;

    private final SearchableComboBox<Equipment> equip1, equip2, food;

    EquipmentSection(SearchableComboBox<Equipment> equip1,
                     SearchableComboBox<Equipment> equip2,
                     SearchableComboBox<Equipment> food,
                     Runnable onChanged) {
        this.equip1 = equip1; this.equip2 = equip2; this.food = food;
        this.onChanged = onChanged;

        StringConverter<Equipment> conv = new StringConverter<>() {
            @Override public String toString(Equipment e) { return e == null ? "" : e.name(); }
            @Override public Equipment fromString(String s) { return null; }
        };
        bind(equip1, conv, EquipmentLoadOut::equipSlot1);
        bind(equip2, conv, EquipmentLoadOut::equipSlot2);
        bind(food,   conv, EquipmentLoadOut::foodEquipSlot);
    }

    private void bind(SearchableComboBox<Equipment> combo, StringConverter<Equipment> conv,
                      Function<EquipmentLoadOut, EquipSlot> slotOf) {
        combo.setConverter(conv);
        combo.valueProperty().addListener((_, _, eq) -> {
            if (populating || unit == null || eq == null) return;
            slotOf.apply(unit.getEquipSlots()).setEquipment(eq);
            onChanged.run();
        });
        ComboUtil.keepValueOnFilter(combo, () -> populating);
    }

    void populate(Unit unit) {
        this.unit = unit;
        populating = true;
        try {
            List<Equipment> all = GameDataLoader.getEquipDatabase();
            EquipmentLoadOut lo = unit.getEquipSlots();
            fill(equip1, lo.equipSlot1(),    all);
            fill(equip2, lo.equipSlot2(),    all);
            fill(food,   lo.foodEquipSlot(), all);
        } finally {
            populating = false;
        }
    }

    private static void fill(SearchableComboBox<Equipment> combo, EquipSlot slot, List<Equipment> all) {
        Equipment none = slot.getType() == EquipType.FOOD ? Equipment.NONE_FOOD : Equipment.NONE;
        List<Equipment> items = new ArrayList<>();
        items.add(none);
        for (Equipment eq : all)
            if (eq != none && slot.accepts(eq)) items.add(eq);

        combo.setValue(null);
        combo.getItems().setAll(items);
        combo.setDisable(false);
        combo.setPromptText(slot.getType().toString());
        combo.setValue(slot.getEquipment());
    }
}