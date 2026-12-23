package vbsdmgcal.model.skill;

import vbsdmgcal.model.trait.Race;
import vbsdmgcal.util.EnumToString;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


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
    DIMENSIONAL_SLASH(75),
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
    COUNTER_AMP,
    HARDY_PHYSIQUE(90),
    GODLY_PHYSIQUE(98),
    TINY_PHYSIQUE(80),
    SLAYER_DEFENSE(100),
    INTANGIBLE_BODY,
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
    PIERCE_NULL(1),
    WIDE_NULL(1),
    CROSS_NULL(1),
    ALL_NULL(1),
    SURROUND_NULL(1),
    RANGED_NULL(1),
    DRAGON_SCALE,
    FATE_ALTER,
    WILD_FANG,
    EVOLVE,
    HEROIC_AURA,
    BERSERK,
    EQUIPMENT_BOOST(200),
    CURSED_ONES,
    PURE_BLOOD(1),
    DRAGON_SONG,
    DRAGON_RESONANCE,
    ATTACK_FORMATION,
    ATTACK_COMMAND,
    ATTACK_DOMINATE,
    SAP_ATTACK,
    DEFENSE_FORMATION,
    DEFENSE_COMMAND,
    DEFENSE_DOMINATE,
    SAP_DEFENSE,
    SPEED_FORMATION,
    SPEED_COMMAND,
    SPEED_DOMINATE,
    SAP_SPEED,
    NIGHT_ADAPTED(1),
    SUN_ADAPTED(1),
    NOCTURNAL,
    SUN_WORSHIP,
    MENTAL_BLOCK(1),
    BRAVEHEART(1),
    TAUNT(1),
    SELF_HEAL,
    DAY_REGEN,
    NIGHT_REGEN,
    REGRESSION_HEAL(100),
    PARALYSIS_CURE(1),
    POISON_CURE(1),
    CURSE_CURE(1),
    DEBUFF_CURE(1),
    ABSOLUTE_CURE(6);

    public static final int DEFAULT_CAP = 999;

    private final String displayName;
    public final int cap;

    private Set<Skill> immuneSkills = Set.of();
    private Set<Race> immuneRaces = Set.of();

    private static final Map<String, Skill> BY_NAME = Stream.of(values())
            .collect(Collectors.toUnmodifiableMap(
                    s -> s.name().toUpperCase(Locale.ROOT),
                    Function.identity()
            ));

    Skill(int cap) {
        this.displayName = EnumToString.convert(this.name());
        this.cap = cap;
    }

    Skill() {
        this(DEFAULT_CAP);
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static Optional<Skill> fromName(String name) {
        if (name == null) return Optional.empty();
        String normalized = name.trim().replace(' ', '_').toUpperCase(Locale.ROOT);
        return Optional.ofNullable(BY_NAME.get(normalized));
    }

    // --- Immunities ---

    /** Skills that, when the target has them, stop this skill from working on it. */
    public Set<Skill> immuneSkills() {
        return immuneSkills;
    }

    /** Races (or other traits) of a target that this skill never works on. */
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
                EnumSet.of(Race.LIGHTNING,Race.SUPREME));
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