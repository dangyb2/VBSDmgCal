package vbsdmgcal.model;


import vbsdmgcal.model.skill.TraitSkill;

import java.util.Comparator;

public sealed interface Trait permits MoonCycle, Race {
    String getIconPath();
    String name();

    Comparator<Trait> COMPARATOR =
            Comparator.comparingInt((Trait t) -> t instanceof Race ? 0 : 1)
                    .thenComparingInt(t -> ((Enum<?>) t).ordinal());
}
