package vbsdmgcal.model.skill;

public enum AssistSkill {
    NONE,
    FLANK_ATTACK, RANGED_ATTACK, ADDED_ATTACK, CRITICAL_BOOST, LETHAL_CRITICAL, HELMET_SPLIT, MAX_POWER_ATTACK,
    COUNTER_RESIST, HEART_PIERCE, FINAL_GAMBIT, SLAYER_DEFENSE, PARRY, EVADE, HARDY_PHYSIQUE, CRITICAL_RESIST, LETHAL_RESIST, ATTACK_FORMATION, ATTACK_COMMAND, DEFENSE_FORMATION, DEFENSE_COMMAND, SPEED_FORMATION, SPEED_COMMAND, WISDOM_FORMATION, WISDOM_COMMAND, DIVISION_BOOST, DIVISION_COMMAND, DIVISION_HEAL, EQUITABLE_HEAL, DEMON_MEDIC, RECOVERY, DRAGON_SCALE, PARALYSIS_CURE, POISON_CURE, CURSE_CURE, DEBUFF_CURE, ABSOLUTE_CURE, SELF_DESTRUCT, SELF_DESTRUCT_WARD, TERRAIN_NULL, TROOP_CARRIER;
    public static final int ASSIST_SKILL_CAP = 25;
    public final Skill skill;

    AssistSkill() {
        this.skill = name().equals("NONE") ? null : Skill.valueOf(name());
    }

    public boolean isNone() {
        return this == NONE;
    }

    public Skill toSkill() {
        if (skill == null) throw new IllegalStateException("NONE has no skill");
        return skill;
    }

    @Override
    public String toString() {
        if (skill == null) return "Assist Skill";
        return skill.toString();
    }
}