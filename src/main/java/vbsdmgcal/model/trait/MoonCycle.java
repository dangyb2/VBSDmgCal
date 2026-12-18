package vbsdmgcal.model.trait;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.util.EnumToString;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum MoonCycle implements Trait {
    NONE(-1), PYRO(0), WATER(1), WIND(2), EARTH(3), LIGHT(4), DARK(5);
    public final int id;
    private static final double MOON_BONUS = 0.25;
    public static final Set<MoonCycle> VALID_FOR_SKILL = Collections.unmodifiableSet(EnumSet.complementOf(EnumSet.of(NONE)));
    MoonCycle(int id) {
        this.id = id;
    }
    private MoonCycle opposite() {
        return switch (this) {
            case PYRO -> WATER;
            case WATER -> PYRO;
            case WIND -> EARTH;
            case EARTH -> WIND;
            case LIGHT -> DARK;
            case DARK -> LIGHT;
            default -> null;
        };
    }
    public String getIconPath() {
        return "/icons/moon-cycles/" + name().toLowerCase() + ".png";
    }
    public double getModifierAgainst(@NotNull MoonCycle o) {
        Objects.requireNonNull(o);
        if (this == NONE || o == NONE) return 0;
        if (this == o) return MOON_BONUS;
        if (this.opposite() == o) return -MOON_BONUS;
        return 0;
    }
    @Override
    public String toString() {
        if(this == NONE) return "Moon Cycle";
        return EnumToString.convert(this.name());
    }
    private static final Map<Integer, MoonCycle> BY_ID = Stream.of(values())
            .collect(Collectors.toUnmodifiableMap(m -> m.id, Function.identity()));

    public static MoonCycle fromId(int id) {
        MoonCycle cycle = BY_ID.get(id);
        if (cycle == null) {
            throw new IllegalArgumentException("Unknown MoonCycle id: " + id);
        }
        return cycle;
    }
}
