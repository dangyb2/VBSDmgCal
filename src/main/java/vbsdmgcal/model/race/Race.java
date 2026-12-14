package vbsdmgcal.model.race;

import vbsdmgcal.util.EnumToString;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum Race {
    ALL("/icons/races/all.png"),
    BEAST("/icons/races/beast.png"),
    INSECT("/icons/races/insect.png"),
    DEMON("/icons/races/demon.png"),
    DIVINE("/icons/races/divine.png"),
    DRAGON("/icons/races/dragon.png"),
    HUMAN("/icons/races/human.png"),
    MAN("/icons/races/man.png"),
    WOMAN("/icons/races/woman.png"),
    FIRE("/icons/races/fire.png"),
    FLY("/icons/races/fly.png"),
    ICE("/icons/races/ice.png"),
    LIGHTNING("/icons/races/lightning.png"),
    MECHANICAL("/icons/races/mechanical.png"),
    NATURE("/icons/races/nature.png"),
    NIGHT("/icons/races/night.png"),
    POISON("/icons/races/poison.png"),
    SEA("/icons/races/sea.png"),
    KNIGHT("/icons/races/knight.png"),
    SUPREME("/icons/races/supreme.png"),
    UNDEAD("/icons/races/undead.png"),
    EARTH("/icons/races/earthborne.png");
    public static final Set<Race> validOwnedRace = Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.of(ALL)));
    private final String icon;
    Race(String icon) {
        this.icon = icon;
    }
    public String getIconPath() {
        return icon;
    }
    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }
}