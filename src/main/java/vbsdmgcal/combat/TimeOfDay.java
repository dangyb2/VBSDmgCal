package vbsdmgcal.combat;

import vbsdmgcal.util.EnumToString;

public enum TimeOfDay {
    NONE, DAY, NIGHT;

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}
