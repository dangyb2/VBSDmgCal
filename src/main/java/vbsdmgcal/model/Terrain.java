package vbsdmgcal.model;

import vbsdmgcal.model.trait.Race;

import java.util.List;

/**
 * A battlefield.
 *
 * @param name   Japanese name from the data file, which marks the night versions
 * @param label  name shown to the user
 * @param effect percent change to ATK, DEF and SPD for each race, in {@link Race#index} order
 * @param wall   wall value both sides start with
 */
public record Terrain(String name, String label, List<Integer> effect, int wall) {
    public static final Terrain NONE = new Terrain("No terrain", "No terrain", List.of(), 0);

    /** Night versions of a terrain carry this in front of the day version's name. */
    private static final String NIGHT_PREFIX = "夜・";

    public Terrain {
        effect = List.copyOf(effect);
    }

    public boolean isNight() {
        return name.startsWith(NIGHT_PREFIX);
    }

    /** The name without the night mark, shared by the day and night versions. */
    public String baseName() {
        return isNight() ? name.substring(NIGHT_PREFIX.length()) : name;
    }

    /** Percent change for one race. */
    public int effectOn(Race race) {
        return race.index >= 0 && race.index < effect.size() ? effect.get(race.index) : 0;
    }

    @Override
    public String toString() {
        return label;
    }
}
