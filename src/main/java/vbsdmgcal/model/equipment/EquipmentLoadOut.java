package vbsdmgcal.model.equipment;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;


public record EquipmentLoadOut(@NotNull NormalEquipSlot equipSlot1,
                               @NotNull NormalEquipSlot equipSlot2,
                               @NotNull FoodEquipSlot foodEquipSlot) {
    public EquipmentLoadOut {
        Objects.requireNonNull(equipSlot1, "equipSlot1");
        Objects.requireNonNull(equipSlot2, "equipSlot2");
        Objects.requireNonNull(foodEquipSlot, "foodEquipSlot");
    }

    public EquipmentLoadOut copy() {
        return new EquipmentLoadOut(equipSlot1.copy(), equipSlot2.copy(), foodEquipSlot.copy());
    }

    public List<EquipSlot> slots() {
        return List.of(equipSlot1, equipSlot2, foodEquipSlot);
    }
    public List<EquipType> types() {
        return List.of(equipSlot1.getType(), equipSlot2.getType(), EquipType.FOOD);
    }

    public List<Equipment> getEquips() {
        return slots().stream()
                .map(EquipSlot::getEquipment)
                .toList();
    }

    public void setEquips(Equipment equip1, Equipment equip2, Equipment food) {
        if (equipSlot1.accepts(equip1) && equipSlot2.accepts(equip2) && foodEquipSlot.accepts(food)) {
            equipSlot1.setEquipment(equip1);
            equipSlot2.setEquipment(equip2);
            foodEquipSlot.setEquipment(food);
            return;
        }
        throw new IllegalArgumentException("Equipment type mismatch");
    }
    public void setEquip1(Equipment equip) {
        equipSlot1.setEquipment(equip);
    }
    public void setEquip2(Equipment equip) {
        equipSlot2.setEquipment(equip);
    }
    public void setFood(Equipment equip) {
        foodEquipSlot.setEquipment(equip);
    }
}
