package vbsdmgcal.model.skill;

import vbsdmgcal.model.trait.Race;
import vbsdmgcal.util.EnumToString;

import java.util.*;


public enum Skill {
    RANGED_ATTACK(1),
    FLANK_ATTACK,
    PIERCE_ATTACK(1),
    WIDE_ATTACK(1),
    CROSS_ATTACK(1),
    ALL_ATTACK(1),
    PARALYSIS_ATTACK(2),
    POISON_ATTACK,
    CURSE_ATTACK,
    SEALING_ATTACK,
    DISPEL_ATTACK,
    DEBUFF_ATTACK,
    DEBUFF_DEFENSE,
    DEBUFF_SPEED,
    RAINBOW_VENOM,
    FREEZING_ATTACK(100),
    VAMPIRIC_ATTACK,
    CHARM_ATTACK(2),
    FORCED_AILMENT(100),
    LEGION_ATTACK(3),
    FOCUSED_ATTACK(1),
    HELMET_SPLIT(75),
    DIMENSIONAL_SLASH(75), // Gives Parry
    CRITICAL_BOOST,
    LETHAL_CRITICAL,
    MAX_POWER_ATTACK,
    ADDED_ATTACK,
    RAMPAGE_ATTACK,
    MULTI_ATTACK(6),
    NULL_DEVOUR,
    FINAL_GAMBIT,
    HEART_PIERCE,
    GIANT_SLAY,
    COUNTER_RESIST(90),
    DEFENSE_ONLY(1),
    COUNTER_AMP, // Counter Amp 1 = x2 counter damage
    HARDY_PHYSIQUE(90),
    GODLY_PHYSIQUE(98),
    TINY_PHYSIQUE(80),
    SLAYER_DEFENSE(100),
    INTANGIBLE_BODY(50),
    CRITICAL_RESIST,
    LETHAL_RESIST,
    RESIST_AILMENT(1),
    MULTI_AILMENT(1),
    COUNTER_AILMENT(1),
    DIMENSIONAL_BARRIER,
    PARRY,
    EVADE,
    BLOCK(75),
    DEFENSE_MASTER,
    PIERCE_NULL(1, Scope.DIVISION_ALL),
    WIDE_NULL(1, Scope.DIVISION_ALL),
    CROSS_NULL(1, Scope.DIVISION_ALL),
    ALL_NULL(1, Scope.DIVISION_ALL),
    SURROUND_NULL(1, Scope.DIVISION_ALL),
    RANGED_NULL(1, Scope.DIVISION_ALL),
    DRAGON_SCALE,
    FATE_ALTER,
    WHEEL_OF_FORTUNE(Scope.DIVISION_ALL),
    WILD_FANG,
    EVOLVE,
    HEROIC_AURA(Scope.DIVISION_OTHERS),
    BERSERK,
    EQUIPMENT_BOOST(200, Scope.DIVISION_ALL),
    CURSED_ONES(Scope.LEGION_OTHERS),
    PURE_BLOOD(Scope.DIVISION_OTHERS),
    DRAGON_SONG,
    DRAGON_RESONANCE,
    ATTACK_FORMATION(Scope.DIVISION_ALL),
    ATTACK_COMMAND(Scope.DIVISION_ALL),
    ATTACK_DOMINATE(Scope.DIVISION_ALL),
    ATTACK_SAP,
    DEFENSE_FORMATION(Scope.DIVISION_ALL),
    DEFENSE_COMMAND(Scope.DIVISION_ALL),
    DEFENSE_DOMINATE(Scope.DIVISION_ALL),
    DEFENSE_SAP,
    SPEED_FORMATION(Scope.DIVISION_ALL),
    SPEED_COMMAND(Scope.DIVISION_ALL),
    SPEED_DOMINATE(Scope.DIVISION_ALL),
    SPEED_SAP,
    WISDOM_FORMATION(Scope.DIVISION_ALL),
    WISDOM_COMMAND(Scope.DIVISION_ALL),
    WISDOM_DOMINATE(Scope.DIVISION_ALL),
    WISDOM_SAP,
    DIVISION_BOOST(Scope.DIVISION_OTHERS),
    DIVISION_COMMAND(Scope.DIVISION_OTHERS),
    DIVISION_SAP,
    DIVISION_DOMINATE(Scope.DIVISION_OTHERS),
    LEGION_BOOST(Scope.LEGION_OTHERS),
    LEGION_COMMAND(Scope.LEGION_OTHERS),
    LEGION_SAP,
    LEGION_DOMINATE(Scope.LEGION_OTHERS),
    NIGHT_ADAPTED(1),
    SUN_ADAPTED(1),
    NOCTURNAL,
    SUN_WORSHIP,
    MENTAL_BLOCK(1),
    BRAVEHEART(1),
    TAUNT(1),
    SELF_HEAL,
    DIVISION_HEAL(Scope.DIVISION_ALL),
    EQUITABLE_HEAL(Scope.DIVISION_ALL),
    DEMON_MEDIC(Scope.DIVISION_ALL),
    LEGION_HEAL(Scope.LEGION_ALL),
    GOURMAND(Scope.DIVISION_ALL),
    AMPLIFICATION(Scope.DIVISION_ALL),
    DAY_REGEN,
    NIGHT_REGEN,
    REGRESSION_HEAL(100),
    PARALYSIS_CURE(1, Scope.DIVISION_ALL),
    POISON_CURE(1, Scope.DIVISION_ALL),
    CURSE_CURE(1, Scope.DIVISION_ALL),
    DEBUFF_CURE(1, Scope.DIVISION_ALL),
    ABSOLUTE_CURE(1, Scope.DIVISION_ALL),
    SELF_DESTRUCT,
    SELF_DESTRUCT_WARD(100),
    SELF_DESTRUCT_BARRIER(100),
    RECOVERY(100),
    REVIVE(100, Scope.DIVISION_ALL),
    PACIFIST(1),
    FOOLS_LIE(SkillSource.BASE.max, Scope.LEGION_ALL),
    TERRAIN_NULL(1,Scope.LEGION_ALL),
    TROOP_CARRIER(1,Scope.DIVISION_ALL),
    WALL_BUILDER(Scope.LEGION_ALL),
    WALL_BREAKER(Scope.LEGION_ALL),
    ;

    public static final int DEFAULT_CAP = 999;

    /**
     * Who in a division receives a skill's buff.
     */
    public enum Scope {SELF, DIVISION_OTHERS, DIVISION_ALL, LEGION_OTHERS, LEGION_ALL}

    public final int cap;
    public final Scope scope;

    private Set<Skill> immuneSkills = Set.of();
    private Set<Race> immuneRaces = Set.of();

    Skill(int cap, Scope scope) {
        this.cap = cap;
        this.scope = scope;
    }

    Skill(int cap) {
        this(cap, Scope.SELF);
    }

    Skill(Scope scope) {
        this(DEFAULT_CAP, scope);
    }

    Skill() {
        this(DEFAULT_CAP);
    }

    @Override
    public String toString() {
        return EnumToString.convert(this.name());
    }


    // --- Immunities ---

    /**
     * Skills that, when the target has them, stop this skill from working on it.
     */
    public Set<Skill> immuneSkills() {
        return immuneSkills;
    }

    /**
     * Races (or other traits) of a target that this skill never works on.
     */
    public Set<Race> immuneRaces() {
        return immuneRaces;
    }

    private void setImmunities(Set<Skill> skills, Set<Race> races) {
        this.immuneSkills = Collections.unmodifiableSet(skills);
        this.immuneRaces = Collections.unmodifiableSet(races);
    }

    private static Set<Skill> skills(Set<Skill> base, Skill... extra) {
        EnumSet<Skill> result = EnumSet.copyOf(base);
        result.addAll(Arrays.asList(extra));
        return result;
    }

    // Shared immunity groups. Must be declared before the static block that uses them.
    private static final Set<Skill> AILMENT_RESIST = EnumSet.of(RESIST_AILMENT, GODLY_PHYSIQUE);
    private static final Set<Skill> DEBUFF_RESIST = skills(AILMENT_RESIST, DEBUFF_CURE, ABSOLUTE_CURE);
    private static final Set<Race> SUPREME_ONLY = EnumSet.of(Race.SUPREME);

    static {

        PARALYSIS_ATTACK.setImmunities(skills(AILMENT_RESIST, PARALYSIS_CURE, ABSOLUTE_CURE),
                EnumSet.of(Race.LIGHTNING, Race.SUPREME));
        POISON_ATTACK.setImmunities(skills(AILMENT_RESIST, POISON_CURE, ABSOLUTE_CURE),
                EnumSet.of(Race.UNDEAD, Race.POISON, Race.SUPREME));
        CURSE_ATTACK.setImmunities(skills(AILMENT_RESIST, CURSE_CURE, ABSOLUTE_CURE),
                EnumSet.of(Race.DIVINE, Race.SUPREME));
        SEALING_ATTACK.setImmunities(skills(AILMENT_RESIST, BRAVEHEART), SUPREME_ONLY);

        for (Skill s : List.of(DEBUFF_ATTACK, DEBUFF_DEFENSE, DEBUFF_SPEED)) {
            s.setImmunities(DEBUFF_RESIST, SUPREME_ONLY);
        }
        DISPEL_ATTACK.setImmunities(skills(DEBUFF_RESIST, BERSERK), SUPREME_ONLY);
        FREEZING_ATTACK.setImmunities(skills(AILMENT_RESIST, ABSOLUTE_CURE),
                EnumSet.of(Race.ICE, Race.SUPREME));
        CHARM_ATTACK.setImmunities(skills(AILMENT_RESIST, BRAVEHEART),
                EnumSet.of(Race.FIRE, Race.SUPREME));
        VAMPIRIC_ATTACK.setImmunities(AILMENT_RESIST,
                EnumSet.of(Race.UNDEAD, Race.MECHANICAL, Race.SUPREME));
    }

    // --- Static Helper Sets ---
    public static final Set<Skill> ATTACKER_MUL_SKILLS = Collections.unmodifiableSet(
            EnumSet.of(MAX_POWER_ATTACK, NULL_DEVOUR, HEART_PIERCE, GIANT_SLAY)
    );
    public static final Set<Skill> DEFENDER_MUL_SKILLS = Collections.unmodifiableSet(
            EnumSet.of(NULL_DEVOUR, HEART_PIERCE, GIANT_SLAY)
    );
    public static final Set<Skill> FATE_SKILLS = Collections.unmodifiableSet(
            EnumSet.of(CRITICAL_BOOST, ADDED_ATTACK, NULL_DEVOUR, RAMPAGE_ATTACK, CRITICAL_RESIST,
                    PARRY, EVADE, BLOCK, DEFENSE_MASTER, INTANGIBLE_BODY, FREEZING_ATTACK, FORCED_AILMENT)
    );
}