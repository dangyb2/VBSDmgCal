package vbsdmgcal.model.trait;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.util.EnumToString;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
public enum UnitClass {
    NONE(-1), BLADER(0), LANCER(1), SHOOTER(2), CASTER(3), GUARDER(4), DESTROYER(5),HEALER(6) ;
    public final int id;
    private static final double CLASS_BONUS = 0.5;
    UnitClass(int id) {
        this.id = id;
    }
    public String getIconPath() {
        return "/icons/unit-classes/" + name().toLowerCase() + ".png";
    }
    private UnitClass counter() {
        return switch (this) {
            case BLADER -> DESTROYER;
            case LANCER -> BLADER;
            case SHOOTER -> LANCER;
            case CASTER -> SHOOTER;
            case GUARDER -> CASTER;
            case DESTROYER -> GUARDER;
            default -> null;
        };
    }

    public double getBonus(@NotNull UnitClass o) {
        Objects.requireNonNull(o);
        if (this.counter() == o) return CLASS_BONUS;
        return 0;
    }
    @Override
    public String toString() {
        if(this == NONE) return "Class";
        return EnumToString.convert(this.name());
    }
    private static final Map<Integer, UnitClass> BY_ID = Stream.of(values())
            .collect(Collectors.toUnmodifiableMap(m -> m.id, Function.identity()));

    public static UnitClass fromId(int id) {
        UnitClass cycle = BY_ID.get(id);
        if (cycle == null) {
            throw new IllegalArgumentException("Unknown Unit Class id: " + id);
        }
        return cycle;
    }
}
