package vbsdmgcal.combat;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import vbsdmgcal.model.skill.Skill;
import static vbsdmgcal.combat.Dice.roll;

/** Which copies of the defender one swing reaches. */
final class Targeting {
    static final int DIVISION_TARGETS = 6;
    static final int LEGION_TARGETS = 3 * DIVISION_TARGETS;

    static List<Combatant> createTargetPool(Combatant defender) {
        List<Combatant> pool = new ArrayList<>(LEGION_TARGETS);
        pool.add(defender);
        while (pool.size() < LEGION_TARGETS) {
            pool.add(new Combatant(defender));
        }
        return pool;
    }

    /**
     * The groups of targets that swings rotate through; the first of each group is its primary.
     * Legion Attack gives one group per division, anything else a single group.
     */
    static List<List<Combatant>> spawnTargets(Combatant attacker, List<Combatant> pool,
                                                RandomGenerator rng) {
        boolean legion = attacker.hasSkill(Skill.LEGION_ATTACK);
        boolean focused = attacker.hasSkill(Skill.FOCUSED_ATTACK);
        if (focused && !legion) return List.of(pool.subList(0, 1));

        Combatant defender = pool.getFirst();
        boolean bypass = roll(rng, attacker.getSkill(Skill.NULL_DEVOUR));
        boolean cross = attacker.hasSkill(Skill.CROSS_ATTACK);
        int count = 1;

        if ((cross || attacker.hasSkill(Skill.PIERCE_ATTACK))
                && getsThrough(defender, bypass, Skill.PIERCE_NULL, Skill.CROSS_NULL, Skill.SURROUND_NULL)) {
            count += 1;
        }
        if ((cross || attacker.hasSkill(Skill.WIDE_ATTACK))
                && getsThrough(defender, bypass, Skill.WIDE_NULL, Skill.CROSS_NULL, Skill.SURROUND_NULL)) {
            count += 2;
        }
        if (attacker.hasSkill(Skill.ALL_ATTACK)
                && getsThrough(defender, bypass, Skill.ALL_NULL, Skill.SURROUND_NULL)) {
            count = DIVISION_TARGETS;
        }
        if (legion) {
            // Focused Attack or Surround Null leaves only each division's primary, but still rotates.
            int reach = !focused && getsThrough(defender, bypass, Skill.SURROUND_NULL) ? DIVISION_TARGETS : 1;
            List<List<Combatant>> divisions = new ArrayList<>();
            for (int start = 0; start < LEGION_TARGETS; start += DIVISION_TARGETS) {
                divisions.add(pool.subList(start, start + reach));
            }
            return divisions;
        }
        return List.of(pool.subList(0, count));
    }

    static boolean getsThrough(Combatant defender, boolean bypass, Skill... nulls) {
        return bypass || Arrays.stream(nulls).noneMatch(skill -> defender.shared(skill) > 0);
    }
}
