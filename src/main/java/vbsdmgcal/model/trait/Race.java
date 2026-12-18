package vbsdmgcal.model.trait;

import vbsdmgcal.util.EnumToString;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum Race implements Trait {
    ALL, BEAST, INSECT, DEMON, DIVINE, DRAGON, HUMAN, MAN, WOMAN,
    FIRE, FLY, ICE, LIGHTNING, MECHANICAL, NATURE, NIGHT, POISON,
    AQUA, KNIGHT, SUPREME, UNDEAD, EARTHBORN;
    public static final Set<Race> VALID_OWNED_RACE = Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.of(ALL)));
    public String getIconPath() {
        return "/icons/races/" + name().toLowerCase() + ".png";
    }
    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}