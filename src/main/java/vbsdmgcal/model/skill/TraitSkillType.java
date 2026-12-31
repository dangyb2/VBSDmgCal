package vbsdmgcal.model.skill;

import vbsdmgcal.util.EnumToString;

public enum TraitSkillType {
    SLAY, BOOST, COMMAND, SAP, DOMINATE;

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}
