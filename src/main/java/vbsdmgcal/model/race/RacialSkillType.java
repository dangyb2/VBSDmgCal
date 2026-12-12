package vbsdmgcal.model.race;

import vbsdmgcal.util.EnumToString;

public enum RacialSkillType {
    SLAY,SAP,DOMINATE;

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}
