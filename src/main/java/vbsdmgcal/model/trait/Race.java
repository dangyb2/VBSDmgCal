package vbsdmgcal.model.trait;

import vbsdmgcal.util.EnumToString;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum Race implements Trait {
    ALL(-1), BEAST(5), INSECT(12), DEMON(3), DIVINE(4), DRAGON(10), HUMAN(2), MAN(0), WOMAN(1), FIRE(13), FLY(17), ICE(15), LIGHTNING(14), MECHANICAL(9), NATURE(6), NIGHT(19), POISON(16), AQUA(8), KNIGHT(18), SUPREME(20), UNDEAD(11), EARTHBORN(7);
    public final int index;

    Race(int index) {
        this.index = index;
    }

    public static final Set<Race> VALID_OWNED_RACE = Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.of(ALL)));
    public String getIconPath() {
        return "/icons/races/" + name().toLowerCase() + ".png";
    }
    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}