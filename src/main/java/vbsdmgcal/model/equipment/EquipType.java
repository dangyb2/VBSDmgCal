package vbsdmgcal.model.equipment;

import vbsdmgcal.util.EnumToString;

public enum EquipType {
    ONE_HANDED(0),
    TWO_HANDED(1),
    POLEARM(2),
    RANGED(3),
    STAFF(4),
    WHIP(5),
    CLAW(6),
    SHIELD(7),
    ARMOR(8),
    BEAST_GEAR(9),
    ROBE(10),
    ACCESSORY(11),
    ITEM(12),
    FOOD(13),
    ANY_EQUIPMENT(-1);
    private final int id;

    EquipType(int id) {
        this.id = id;
    }

    public static EquipType fromId(int id) {
        for (EquipType type : EquipType.values()) {
            if (type.id == id) {
                return type;
            }
        }
        throw new IllegalArgumentException("No EquipType with id " + id);
    }

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}