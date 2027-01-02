package vbsdmgcal.combat;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.TimeOfDay;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.unit.Unit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Combatant {
    static final int MAX_DIVISION_SIZE = 6;
    private final String name;
    private final Unit unit;
    /** Wheel of Fortune levels from the whole division, added to Fate Alter. */
    private int fortune;
    private final MoonCycle moonCycle1, moonCycle2;
    private final UnitClass unitClass;
    private final Set<Race> races;
    final int maxHp;
    private final MutableUnitStats combatStats;
    private final SkillLoadOut skills;
    private final boolean isAttacker;
    private final int level;
    /** DEF from walls. Kept apart from combatStats so that nothing reduces or scales it. */
    private int wallDef;
    private final Ailments ailments = new Ailments();
    /** The other members of this unit's division. They give buffs and debuffs but do not fight. */
    private List<Combatant> allies = List.of();

    /** Members of the legion's other divisions. Only their legion-wide skills reach this division. */
    private List<Combatant> otherDivisions = List.of();

    public Combatant(@NotNull Unit unit, boolean isAttacker) {
        Objects.requireNonNull(unit);
        this.unit = unit;
        this.name = unit.getName();
        this.moonCycle1 = unit.getMoonCycle1();
        this.moonCycle2 = unit.getMoonCycle2();
        this.unitClass = unit.getUnitClass();
        this.level = unit.getLevel();
        this.races = unit.getRaces();
        combatStats = unit.totalStats().toMutableUnitStats();
        maxHp = combatStats.getHp();
        this.skills = unit.totalLoadOut();
        this.isAttacker = isAttacker;
    }

    public Combatant(@NotNull Combatant combatant) {
        Objects.requireNonNull(combatant);
        this.unit = combatant.unit;
        this.fortune = combatant.fortune;
        this.wallDef = combatant.wallDef;
        this.name = combatant.name;
        this.moonCycle1 = combatant.moonCycle1;
        this.moonCycle2 = combatant.moonCycle2;
        this.unitClass = combatant.unitClass;
        this.level = combatant.level;
        this.races = new HashSet<>(combatant.races);
        this.maxHp = combatant.maxHp;
        this.skills = combatant.skills.copy();
        this.isAttacker = combatant.isAttacker;
        this.combatStats = combatant.combatStats.copy();
        this.allies = combatant.allies;
        this.otherDivisions = combatant.otherDivisions;
    }

    /** @param members the rest of the division, without this unit */
    void setAllies(@NotNull List<Unit> members) {
        if (members.size() >= MAX_DIVISION_SIZE)
            throw new IllegalArgumentException("A division has at most " + MAX_DIVISION_SIZE + " members");
        allies = members.stream().map(u -> new Combatant(u, isAttacker)).toList();

        int wheel = total(division(), Skill.WHEEL_OF_FORTUNE);
        division().forEach(member -> member.fortune = wheel);

        UnitStats boosted = unit.totalStats(total(allies, Skill.EQUIPMENT_BOOST));
        combatStats.set(boosted.atk(), boosted.def(), boosted.spd());
        combatStats.setWis(boosted.wis());
    }

    /** @param divisions the legion's other two divisions */
    void setOtherDivisions(@NotNull List<List<Unit>> divisions) {
        if (divisions.size() > 2 || divisions.stream().anyMatch(d -> d.size() > MAX_DIVISION_SIZE))
            throw new IllegalArgumentException("A legion has at most 3 divisions of " + MAX_DIVISION_SIZE);
        otherDivisions = divisions.stream().flatMap(List::stream).map(u -> new Combatant(u, isAttacker)).toList();
    }

    /** Everyone else in the legion: teammates, then the other divisions. */
    List<Combatant> legionAllies() {
        List<Combatant> out = new ArrayList<>(allies);
        out.addAll(otherDivisions);
        return out;
    }

    /** This unit followed by everyone else in the legion. */
    List<Combatant> legion() {
        List<Combatant> out = division();
        out.addAll(otherDivisions);
        return out;
    }

    /** This unit followed by its teammates. */
    List<Combatant> division() {
        List<Combatant> out = new ArrayList<>(allies.size() + 1);
        out.add(this);
        out.addAll(allies);
        return out;
    }

    static int total(List<Combatant> members, Skill skill) {
        return members.stream().mapToInt(member -> member.getSkill(skill)).sum();
    }

    /**
     * Level of a skill as it protects this unit: skills with a division or legion scope
     * also count the teammates', up to the skill's cap.
     */
    int shared(@NotNull Skill skill) {
        int level = getSkill(skill);
        if (skill.scope == Skill.Scope.DIVISION_ALL || skill.scope == Skill.Scope.LEGION_ALL) {
            level = Math.min(skill.cap, level + total(allies, skill));
        }
        return level;
    }

    List<Combatant> getAllies() {
        return allies;
    }

    public String getName() {
        return name;
    }

    Set<Race> getRaces() {
        return Collections.unmodifiableSet(races);
    }

    /** Effective skill level. Sealing lowers Absolute Cure by one level. */
    int getSkill(@NotNull Skill skill) {
        Objects.requireNonNull(skill);
        int skillLevel = skills.getEffectiveNormalSkill(skill);
        if (skillLevel > 0 && fortune > 0 && Skill.FATE_SKILLS.contains(skill)) {
            skillLevel = Math.min(skill.cap, skillLevel + fortune);
        }
        if (skill == Skill.ABSOLUTE_CURE && ailments.isSealed()) {
            skillLevel = Math.max(0, skillLevel - Ailments.SEAL_ABSOLUTE_CURE_REDUCTION);
        }
        return skillLevel;
    }

    boolean hasTrait(Trait trait) {
        if (races.contains(trait)) {
            return true;
        }
        return moonCycle1 == trait || moonCycle2 == trait;
    }

    MutableUnitStats getCombatStats() {
        return combatStats;
    }

    SkillLoadOut getSkills() {
        return skills;
    }

    Ailments getAilments() {
        return ailments;
    }

    boolean hasSkill(@NotNull Skill skill) {
        return skills.getNormalSkills().containsKey(Objects.requireNonNull(skill));
    }

    boolean isOppositeGender(Combatant other) {
        return (hasTrait(Race.MAN) && other.hasTrait(Race.WOMAN))
                || (hasTrait(Race.WOMAN) && other.hasTrait(Race.MAN));
    }

    /** True if this unit is protected from {@code skill} by a race or by one of its own skills. */
    boolean isImmuneTo(@NotNull Skill skill) {
        Objects.requireNonNull(skill);
        for (Race race : skill.immuneRaces()) {
            if (hasTrait(race)) return true;
        }
        for (Skill protection : skill.immuneSkills()) {
            if (shared(protection) > 0) return true;
        }
        return false;
    }

    public double getMoonCycleModifier(@NotNull MoonCycle moonCycle) {
        Objects.requireNonNull(moonCycle);
        return moonCycle1.getModifierAgainst(moonCycle) + moonCycle2.getModifierAgainst(moonCycle);
    }

    int getWallDef() {
        return wallDef;
    }

    void setWall(int wall) {
        wallDef = (int) Math.sqrt(Math.max(0, wall));
    }

    public int getLevel() {
        return level;
    }

    /**
     * Moon cycle correction for Forced Ailment, with this unit as the attacker.
     * Pairs are checked in the order A1-D1, A1-D2, A2-D1, A2-D2 and the last pair that is
     * either the same cycle (0.5) or opposing cycles (2.0) decides; no such pair gives 1.
     */
    double forcedAilmentMoonCorrection(Combatant defender) {
        double correction = 1.0;
        correction = moonPairCorrection(moonCycle1, defender.moonCycle1, correction);
        correction = moonPairCorrection(moonCycle1, defender.moonCycle2, correction);
        correction = moonPairCorrection(moonCycle2, defender.moonCycle1, correction);
        correction = moonPairCorrection(moonCycle2, defender.moonCycle2, correction);
        return correction;
    }

    private static double moonPairCorrection(MoonCycle attacker, MoonCycle defender, double previous) {
        double modifier = attacker.getModifierAgainst(defender); // +: same, -: opposing, 0: no match
        if (modifier > 0) return 0.5;
        if (modifier < 0) return 2.0;
        return previous;
    }

    public UnitClass getUnitClass() {
        return unitClass;
    }

    public boolean isAttacker() {
        return isAttacker;
    }
    public boolean isDebuffedByTime(TimeOfDay timeOfDay) {
        if (timeOfDay == TimeOfDay.NONE) return false;
        if (timeOfDay == TimeOfDay.DAY) {
            if (this.hasSkill(Skill.SUN_ADAPTED))
                return false;
            return this.hasTrait(Race.NIGHT);
        }
        if (this.hasSkill(Skill.NIGHT_ADAPTED))
            return false;
        return !this.hasTrait(Race.NIGHT);
    }

}