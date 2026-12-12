package vbsdmgcal.model.equipment;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class NormalEquipSlot extends EquipSlot {

    public NormalEquipSlot(@NotNull EquipType equipType) {

        super(validateType(equipType));
    }
    public NormalEquipSlot(@NotNull EquipType equipType, @NotNull Equipment equipment) {
        super(validateType(equipType));
        setEquipment(Objects.requireNonNull(equipment));
    }

    public NormalEquipSlot(NormalEquipSlot o) {
        super(o.getType());
        setEquipment(o.getEquipment());
    }
    public NormalEquipSlot copy() {
        return new NormalEquipSlot(this);
    }
    private static EquipType validateType(EquipType type) {
        Objects.requireNonNull(type, "equipType");
        if (type == EquipType.FOOD) {
            throw new IllegalArgumentException(
                    "Normal Equip slot cannot be FOOD"
            );
        }
        return type;
    }

    @Override
    public boolean accepts(@NotNull Equipment e) {
        Objects.requireNonNull(e, "equipment");
        if (e.type()==EquipType.ANY_EQUIPMENT) return true;
        if (e.type() == EquipType.FOOD) return false;
        return getType() == EquipType.ANY_EQUIPMENT || e.type() == getType();
    }
}