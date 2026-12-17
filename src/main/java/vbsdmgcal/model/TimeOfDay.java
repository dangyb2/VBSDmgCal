package vbsdmgcal.model;

import vbsdmgcal.util.EnumToString;

public enum TimeOfDay {
    NONE, DAY, NIGHT;
    public String getIconPath() {
        return "/icons/time-of-day/" + name().toLowerCase() + ".png";
    }

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}
