package vbsdmgcal.model.skill;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.Trait;

import java.util.Comparator;
import java.util.Objects;


public record TraitSkill(@NotNull Trait trait, @NotNull TraitSkillType type) implements Comparable<TraitSkill>{
    public TraitSkill {
        Objects.requireNonNull(trait, "trait");
        Objects.requireNonNull(type, "type");
    }
    private static final Comparator<TraitSkill> ORDER =
            Comparator.comparing(TraitSkill::type)
                    .thenComparing(TraitSkill::trait, Trait.COMPARATOR);

    @Override
    public int compareTo(@NotNull TraitSkill o) {
        return ORDER.compare(this, o);
    }

    @Override
    public @NotNull String toString() {
        return trait + " " + type;
    }
}
