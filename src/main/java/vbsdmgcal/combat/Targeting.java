package vbsdmgcal.combat;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import vbsdmgcal.model.skill.Skill;
import static vbsdmgcal.combat.Dice.roll;

/** Which copies of the defender one swing reaches. */
final class Targeting {
    static final int MAX_TARGETS = 6;

    static List<Combatant> createTargetPool(Combatant defender) {
        List<Combatant> pool = new ArrayList<>(MAX_TARGETS);
        pool.add(defender);
        while (pool.size() < MAX_TARGETS) {
            pool.add(new Combatant(defender));
        }
        return pool;
    }

    static List<Combatant> spawnTargets(Combatant attacker, List<Combatant> pool,
                                                RandomGenerator rng) {
        if (attacker.hasSkill(Skill.FOCUSED_ATTACK)) return pool.subList(0, 1);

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
            count = MAX_TARGETS;
        }
        if (attacker.hasSkill(Skill.LEGION_ATTACK)
                && getsThrough(defender, bypass, Skill.SURROUND_NULL)) {
            count = MAX_TARGETS;
        }
        return pool.subList(0, count);
    }

    static boolean getsThrough(Combatant defender, boolean bypass, Skill... nulls) {
        return bypass || Arrays.stream(nulls).noneMatch(skill -> defender.shared(skill) > 0);
    }
}
