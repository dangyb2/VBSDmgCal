package vbsdmgcal.model.equipment;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public abstract class EquipSlot {
    @NotNull
    private final EquipType type;
    @NotNull
    private Equipment equipment;

    protected EquipSlot(@NotNull EquipType type) {
        this.type = Objects.requireNonNull(type, "type");
        if (this.type != EquipType.FOOD) {
            this.equipment = Equipment.NONE;
        } else {
            this.equipment = Equipment.NONE_FOOD;
        }
    }

    public abstract EquipSlot copy();

    public abstract boolean accepts(Equipment e);

    public final void setEquipment(@NotNull Equipment e) {
        Objects.requireNonNull(e, "e");
        if (!accepts(e))
            throw new IllegalArgumentException(
                    e + " (" + e.type() + ") doesn't fit a " + type + " slot");
        this.equipment = e;
    }

    public @NotNull EquipType getType() {
        return type;
    }

    public @NotNull Equipment getEquipment() {
        return equipment;
    }
}