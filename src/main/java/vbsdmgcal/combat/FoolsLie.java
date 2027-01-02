package vbsdmgcal.combat;

import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.unit.Unit;

import java.util.List;

/**
 * Fool's Lie: each legion uses its highest level, and the difference between the two legions disables
 * that many base skill slots, from the first one, on every member of the legion with the lower level.
 * Terrain Null on either side stops it completely.
 */
final class FoolsLie {

    private FoolsLie() {}

    /** Changes the units it is given, so pass copies. */
    static void apply(List<List<Unit>> attackers, List<List<Unit>> defenders) {
        if (has(attackers, Skill.TERRAIN_NULL) || has(defenders, Skill.TERRAIN_NULL)) return;
        int difference = highest(attackers, Skill.FOOLS_LIE) - highest(defenders, Skill.FOOLS_LIE);
        if (difference == 0) return;
        List<List<Unit>> losers = difference > 0 ? defenders : attackers;
        losers.forEach(division -> division.forEach(
                unit -> unit.getBaseSkills().disableFirstSlots(Math.abs(difference))));
    }

    private static int highest(List<List<Unit>> legion, Skill skill) {
        return legion.stream().flatMap(List::stream)
                .mapToInt(unit -> unit.totalLoadOut().getEffectiveNormalSkill(skill))
                .max().orElse(0);
    }

    private static boolean has(List<List<Unit>> legion, Skill skill) {
        return highest(legion, skill) > 0;
    }
}
