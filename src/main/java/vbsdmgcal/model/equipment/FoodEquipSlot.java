package vbsdmgcal.model.equipment;


import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class FoodEquipSlot extends EquipSlot {

    public FoodEquipSlot(Equipment equipment) {
        super(EquipType.FOOD);
        setEquipment(equipment);
    }

    public FoodEquipSlot() {
        super(EquipType.FOOD);
    }

    public FoodEquipSlot copy() {
        return new FoodEquipSlot(this.getEquipment());
    }

    @Override
    public boolean accepts(@NotNull Equipment e) {
        Objects.requireNonNull(e);
        return e.type() == EquipType.FOOD;
    }

}