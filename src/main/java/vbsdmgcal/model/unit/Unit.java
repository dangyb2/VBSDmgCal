package vbsdmgcal.model.unit;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.equipment.*;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.skill.AssistSkillInstance;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.stats.NonUnitStats;
import vbsdmgcal.model.title.Title;
import vbsdmgcal.model.stats.MutableUnitStats;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.stats.UnitStatsModifier;

import java.util.*;

public abstract class Unit {
    /** A division has 6 members: the unit itself and up to 5 teammates. */
    public static final int MAX_TEAMMATES = 5;
    @NotNull
    protected final String templateId;
    @NotNull
    protected String name;
    @NotNull protected MoonCycle moonCycle1, moonCycle2;
    @NotNull protected UnitClass unitClass;
    @NotNull
    protected final UnitStats baseStats;
    protected UnitStatsModifier modifiers = new UnitStatsModifier();
    protected int exp = 0;
    protected int cost;
    protected int valor = 25;
    protected int magnitude = 100;
    protected final char growth;
    protected Set<Race> races;
    protected SkillLoadOut baseSkills;
    protected boolean isLeader = false;
    private boolean isAssisting = false;
    /** Skills from assisting units. Only set on the copies made for a calculation. */
    private final Map<Skill, Integer> granted = new EnumMap<>(Skill.class);
    /** Name of this unit's file when saved as a teammate, without ".json". Null until first saved. */
    private String saveId;
    /** The rest of this unit's division. */
    private List<Unit> teammates = List.of();
    /** The legion's second and third divisions, each with up to 6 members. */
    private List<List<Unit>> otherDivisions = List.of(List.of(), List.of());
    protected final SkillLoadOut leaderSkills;
    protected AssistSkillInstance assistSkill = new AssistSkillInstance();
    @NotNull protected final EquipmentLoadOut equipSlots;
    protected Unit(@NotNull String templateId, @NotNull String name, @NotNull MoonCycle moonCycle1, MoonCycle moonCycle2, UnitClass unitClass, @NotNull UnitStats baseStats, int cost, char growth, @NotNull Set<Race> races, @NotNull SkillLoadOut baseSkills, @NotNull SkillLoadOut leaderSkills, @NotNull EquipmentLoadOut equipSlots) {
        Objects.requireNonNull(races);
        this.templateId = Objects.requireNonNull(templateId);
        this.name = Objects.requireNonNull(name);
        this.moonCycle1 = Objects.requireNonNull(moonCycle1);
        this.moonCycle2 = Objects.requireNonNull(moonCycle2);
        this.unitClass = Objects.requireNonNull(unitClass);
        this.baseStats = Objects.requireNonNull(baseStats);
        if (races.contains(Race.ALL))
            throw new IllegalArgumentException("races cant be ALL");
        if (cost < 1) throw new IllegalArgumentException("Cost must be greater than 0");
        setCost(cost);
        this.growth = growth;
        this.baseSkills = Objects.requireNonNull(baseSkills);
        this.leaderSkills = Objects.requireNonNull(leaderSkills);
        this.races = races.isEmpty()
                ? EnumSet.noneOf(Race.class)
                : EnumSet.copyOf(races);
        this.equipSlots = Objects.requireNonNull(equipSlots);
    }
    public Unit(@NotNull UnitTemplate template) {
        this(
                Objects.requireNonNull(template, "template must not be null").id(),
                template.name(),
                template.moonCycle1(),
                template.moonCycle2(),
                template.unitClass(),
                template.baseStats(),
                template.cost(),
                template.growth(),
                template.races(),
                template.baseSkills(),
                template.leaderSkills(),
                    template.convertToEquipmentLoadOut()
        );
        this.assistSkill = template.assistSkill();
        if (template.isHero() != this.isHero()) {
            throw new IllegalArgumentException("Wrong template type");
        }
    }

    public abstract boolean isHero();
    public @NotNull String getTemplateId() {
        return templateId;
    }
    public abstract Unit copy();
    public UnitStatsModifier getModifiers() {
        return modifiers;
    }
    public void setModifiers(UnitStatsModifier modifiers) {
        this.modifiers = modifiers;
    }
    private MutableUnitStats statsBeforeModifiers(int allyEquipmentBoost) {
        MutableUnitStats total = createTotal();
        total.setHp((int)(total.getHp() *(1+(getLevel()-1)*0.25)));
        double equipmentModifier = totalLoadOut().getEffectiveNormalSkill(Skill.EQUIPMENT_BOOST)
                + allyEquipmentBoost; // stacks additively across the division
        equipmentModifier = 1+equipmentModifier/100.0;
        for (Equipment eq : getEquips()) {
            total.add(new NonUnitStats(
                    (int) (eq.stats().atk()*equipmentModifier),
                    (int) (eq.stats().def()*equipmentModifier),
                    (int) (eq.stats().spd()*equipmentModifier),
                    (int) (eq.stats().wis()*equipmentModifier)
            ));
        }
        Title title = getTitle();
        total.add(title.getStats());
        return total;
    }

    private @NotNull MutableUnitStats createTotal() {
        MutableUnitStats total = new MutableUnitStats(baseStats);
        total.setAtk(applyExpBonus(total.getAtk(), exp));
        total.setDef(applyExpBonus(total.getDef(), exp));
        total.setSpd(applyExpBonus(total.getSpd(), exp));
        total.setWis(applyExpBonus(total.getWis(), exp));
        total.setAtk((int) (total.getAtk() * magnitude / 100.0));
        total.setDef((int) (total.getDef() * magnitude / 100.0));
        total.setSpd((int) (total.getSpd() * magnitude / 100.0));
        total.setWis((int) (total.getWis() * magnitude / 100.0));
        int valorBonus = (int) (((this.valor - 25.0) / 2.0) / Math.sqrt(this.cost));
        total.setAtk(total.getAtk() + valorBonus);
        total.setDef(total.getDef() + valorBonus);
        return total;
    }

    public int getLevel(){
        return (int)Math.sqrt(Math.floor(exp /100.0))+1;
    }
    public UnitStats totalStats() {
        return totalStats(0);
    }
    /** @param allyEquipmentBoost Equipment Boost % received from the rest of the division */
    public UnitStats totalStats(int allyEquipmentBoost) {
        MutableUnitStats total = statsBeforeModifiers(allyEquipmentBoost);
        total.add(modifiers);
        return total.toUnitStats();
    }
    public static int expForLevel(int level) {
        int n = Math.max(1, level) - 1;
        return 100 * n * n;          // smallest exp that gives this level
    }

    public void setLevel(int level) {
        setExp(expForLevel(level));
    }
    public void setDesiredStats(int desiredHp, int desiredAtk, int desiredDef, int desiredSpd) {
        MutableUnitStats base = statsBeforeModifiers(0);
        modifiers.setHp(desiredHp - base.getHp());
        modifiers.setAtk(desiredAtk - base.getAtk());
        modifiers.setDef(desiredDef - base.getDef());
        modifiers.setSpd(desiredSpd - base.getSpd());
    }

    public void setDesiredWis(int desired) {
        modifiers.setWis(desired - statsBeforeModifiers(0).getWis());
    }

    public @NotNull String getName() {
        return name;
    }
    public void setName(@NotNull String name) {
        this.name = name;
    }

    public @NotNull MoonCycle getMoonCycle1() {
        return moonCycle1;
    }

    public void setMoonCycle1(@NotNull MoonCycle moonCycle1) {

        this.moonCycle1 =Objects.requireNonNull(moonCycle1);
    }

    public @NotNull MoonCycle getMoonCycle2() {
        return moonCycle2;
    }

    public void setMoonCycle2(@NotNull MoonCycle moonCycle2) {
        this.moonCycle2 =Objects.requireNonNull(moonCycle2);
    }
    public @NotNull UnitClass getUnitClass() {
        return unitClass;
    }

    public void setUnitClass(@NotNull UnitClass unitClass) {
        this.unitClass = Objects.requireNonNull(unitClass);
    }

    public @NotNull UnitStats getBaseStats() {
        return baseStats;
    }
    public int getLimit() {
        return baseSkills.limit();
    }
    protected final <T extends Unit> void copyStateTo(T target) {
        target.exp = exp;
        target.valor = valor;
        target.magnitude = magnitude;
        target.isLeader = isLeader;
        target.setAssisting(isAssisting());
        target.setTeammates(getTeammates());
        target.setOtherDivisions(getOtherDivisions());
        target.setSaveId(saveId);
        target.modifiers = new UnitStatsModifier(modifiers.getHp(), modifiers.getAtk(), modifiers.getDef(), modifiers.getSpd());
        target.modifiers.setWis(modifiers.getWis());

    }
    public int getExp() {
        return exp;
    }

    public void setExp(int exp) {
        if (exp < 0)
            throw new IllegalArgumentException("Exp must be non-negative");
        this.exp = exp;
    }

    public int getCost() {
        return cost;
    }

    public void setCost(int cost) {
        this.cost = Math.clamp(cost,1,99);
    }

    public int getValor() {
        return valor;
    }

    public void setValor(int valor) {
        this.valor = Math.clamp(valor,0,100);
    }
    public int getMagnitude() {
        return magnitude;
    }

    public void setMagnitude(int magnitude) {
        this.magnitude = Math.clamp(magnitude,0,100);

    }

    public SkillLoadOut getBaseSkills() {
        return baseSkills;
    }

    public SkillLoadOut getLeaderSkills() {
        return leaderSkills.copy();
    }

    public @NotNull AssistSkillInstance getAssistSkill() { return assistSkill; }
    public void setAssistSkill(AssistSkillInstance a) {
        this.assistSkill = a == null ? new AssistSkillInstance() : a;
    }

    public @NotNull EquipmentLoadOut getEquipSlots() {
        return equipSlots;
    }

    public Set<Race> getRaces() {
        return races;
    }
//
    public boolean hasRace(Race race) {
        return races.contains(race);
    }
    public char getGrowth() {
        return growth;
    }

    public boolean isAssisting() {
        return isAssisting;
    }

    public void setAssisting(boolean assisting) {
        isAssisting = assisting;
    }

    public void grant(@NotNull Skill skill, int level) {
        granted.merge(skill, level, Integer::sum);
    }

    public boolean isLeader() {
        return isLeader;
    }

    public void setLeader(boolean leader) {
        this.isLeader = leader;
    }

    public String getSaveId() {
        return saveId;
    }

    public void setSaveId(String saveId) {
        this.saveId = saveId;
    }

    public @NotNull List<List<Unit>> getOtherDivisions() {
        return otherDivisions;
    }
    public void setOtherDivisions(@NotNull List<List<Unit>> divisions) {
        if (divisions.size() != 2) throw new IllegalArgumentException("A legion has 2 other divisions");
        this.otherDivisions = divisions.stream().map(List::copyOf).toList();
    }
    /** Everyone in the other two divisions. */
    public @NotNull List<Unit> getLegionMembers() {
        return otherDivisions.stream().flatMap(List::stream).toList();
    }
    public @NotNull List<Unit> getTeammates() {
        return teammates;
    }

    public void setTeammates(@NotNull List<Unit> teammates) {
        this.teammates = List.copyOf(teammates);
    }

    public List<Equipment> getEquips() {
        List<Equipment> out = new ArrayList<>();
        for (EquipSlot s : equipSlots.slots()) out.add(s.getEquipment());
        return out;
    }

    public abstract @NotNull Title getTitle();
    public abstract boolean hasTitle();

    private static int applyExpBonus(int base, int exp) {
        double sqrtExp = Math.sqrt(exp);
        double expMultiplier = sqrtExp / 1000.0;
        int expFlat = (int) (sqrtExp / 50.0);
        return (int) ((base + expFlat) + (base * expMultiplier));
    }
    public SkillLoadOut totalLoadOut() {
        List<SkillLoadOut> src = new ArrayList<>();
        src.add(baseSkills);
        if (isLeader) src.add(leaderSkills);
        if(hasTitle())
            src.add(this.getTitle().getSkills());
        for (Equipment e : getEquips()) src.add(e.skills());
        SkillLoadOut res = SkillLoadOut.combine(src);
        res.addGranted(granted);
        return res;
    }
    public final @NotNull MoonCycle getBaseMoonCycle1() {
        return moonCycle1;
    }

    public final @NotNull MoonCycle getBaseMoonCycle2() {
        return moonCycle2;
    }
    @Override
    public String toString() {
        return name;
    }
}
