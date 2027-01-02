package vbsdmgcal.model.skill;

import java.util.*;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.trait.Trait;

public final class SkillLoadOut {
    @NotNull
    private final Map<Skill, Integer> normalSkills = new EnumMap<>(Skill.class);
    private final Map<TraitSkill, Integer> traitSkills = new TreeMap<>();    @NotNull
    private final SkillSource source;

    /** Base skill slots in the order they were filled, for Fool's Lie. A null key is a skill the app ignores. */
    private final List<Slot> slots = new ArrayList<>();

    private record Slot(Object key, int level) {}

    public SkillLoadOut(@NotNull SkillSource source) {
        this.source = Objects.requireNonNull(source);
    }

    private boolean countsTowardMax(TraitSkillType type) {
        return type != TraitSkillType.SLAY || source.countSlay;
    }

    public int limit() {
        int used = normalSkills.size();
        for (TraitSkill k : traitSkills.keySet())
            if (countsTowardMax(k.type())) used++;
        return source.max - used;
    }


    public boolean exceededMax() {
        return limit() < 0;
    }

    public @NotNull SkillSource getSource() {
        return source;
    }


    private <T> void putToMap(Map<T, Integer> map, T key, int level, boolean countsTowardMax) {
        Objects.requireNonNull(key, "Key cannot be null");
        checkValidLevel(level);
        Integer previous = map.get(key);
        if (key == Skill.REGRESSION_HEAL)
            map.merge(key, level, Integer::max);
        else
            map.merge(key, level, Integer::sum);
        if (countsTowardMax && exceededMax()) {
            restoreEntry(map, key, previous);
            throw new IllegalArgumentException("Exceeded max skill slots (" + source.max + ")");
        }
        // A skill that was removed and added back keeps its old slot.
        if (countsTowardMax && (previous != null || !hasSlot(key))) addSlot(key, level);
    }

    private <T> void setInMap(Map<T, Integer> map, T key, int level, boolean countsTowardMax) {
        Objects.requireNonNull(key, "Key cannot be null");
        Integer previous = map.get(key);
        if (level <= 0) {
            map.remove(key);
        } else {
            map.put(key, level);
        }
        if (countsTowardMax && exceededMax()) {
            restoreEntry(map, key, previous);
            throw new IllegalArgumentException("Exceeded max skill slots (" + source.max + ")");
        }
        if (countsTowardMax && level > 0 && !hasSlot(key)) addSlot(key, level);
    }

    private void addSlot(Object key, int level) {
        if (source == SkillSource.BASE) slots.add(new Slot(key, level));
    }

    private boolean hasSlot(Object key) {
        return slots.stream().anyMatch(slot -> key.equals(slot.key()));
    }

    /** Records a slot taken by a skill that has no effect in the calculator. */
    public void addBlankSlot() {
        addSlot(null, 0);
    }

    /** Removes the skills in the first {@code count} filled slots. */
    public void disableFirstSlots(int count) {
        int i = 0;
        while (count > 0 && i < slots.size()) {
            Slot slot = slots.get(i);
            Object key = slot.key();
            if (key instanceof Skill s && !normalSkills.containsKey(s)
                    || key instanceof TraitSkill t && !traitSkills.containsKey(t)) {
                i++; // the user removed this skill, so the slot is empty
                continue;
            }
            slots.remove(i);
            count--;
            if (key instanceof Skill skill) disable(normalSkills, skill, slot);
            else if (key instanceof TraitSkill trait) disable(traitSkills, trait, slot);
        }
    }

    /** Takes one slot's level away, or the whole skill if no other slot holds it. */
    private <T> void disable(Map<T, Integer> map, T key, Slot slot) {
        if (hasSlot(key) && map.get(key) > slot.level()) map.put(key, map.get(key) - slot.level());
        else map.remove(key);
    }

    private static <T> void restoreEntry(Map<T, Integer> map, T key, Integer previous) {
        if (previous == null) {
            map.remove(key);
        } else {
            map.put(key, previous);
        }
    }

    private static void checkValidLevel(int level) {
        if (level <= 0) {
            throw new IllegalArgumentException("Level must be positive: " + level);
        }
    }


    public void putNormalSkill(@NotNull Skill skill, int level) {
            putToMap(normalSkills, skill, level, true);
    }

    public void setNormalSkill(@NotNull Skill skill, int level) {
            setInMap(normalSkills, skill, level, true);
    }

    public void putAssistSkill(AssistSkillInstance assistSkill) {
        if (assistSkill == null || assistSkill.isNone()) return;
        putToMap(normalSkills, assistSkill.getSkill(), assistSkill.getLevel(), false);
    }

    /** Adds levels granted by assisting units; they take no skill slot. */
    public void addGranted(Map<Skill, Integer> granted) {
        granted.forEach((skill, level) ->
                normalSkills.merge(skill, level, (a, b) -> Math.min(skill.cap, a + b)));
    }

    public void removeNormalSkillsIf(Predicate<Skill> filter) {
        normalSkills.keySet().removeIf(filter);
    }

    public void clearNormalSkill() {
        normalSkills.clear();
    }

    public Map<Skill, Integer> getNormalSkills() {
        return Collections.unmodifiableMap(normalSkills);
    }

    public int getRawNormalSkill(Skill skill) {
        return normalSkills.getOrDefault(skill, 0);
    }

    public int getEffectiveNormalSkill(Skill s) {
        int level = getRawNormalSkill(s);
        if (level == 0) return 0;
        if (Skill.FATE_SKILLS.contains(s)) level += getRawNormalSkill(Skill.FATE_ALTER);
        return Math.min(s.cap, level);
    }

    // ---- racial skills (generic) ----

    public void putTrait(TraitSkillType type, Trait trait, int level) {
        putToMap(traitSkills, new TraitSkill(trait, type), level, countsTowardMax(type));
    }
    public void setTrait(TraitSkillType type, Trait trait, int level) {
        setInMap(traitSkills, new TraitSkill(trait, type), level, countsTowardMax(type));
    }
    public int getTrait(TraitSkillType type, Trait trait) {
        return traitSkills.getOrDefault(new TraitSkill(trait, type), 0);
    }
    public Map<Trait, Integer> getTraits(TraitSkillType type) {
        Map<Trait, Integer> out = new LinkedHashMap<>();
        traitSkills.forEach((k, v) -> { if (k.type() == type) out.put(k.trait(), v); });
        return Collections.unmodifiableMap(out);
    }
    public void clearTraits(TraitSkillType type) {
        traitSkills.keySet().removeIf(k -> k.type() == type);
    }
    public void putSlay(Trait r, int level) {
        putTrait(TraitSkillType.SLAY, r, level);
    }

    public void setSlay(Trait r, int level) {
        setTrait(TraitSkillType.SLAY, r, level);
    }

    public int getSlay(Trait r) {
        return getTrait(TraitSkillType.SLAY, r);
    }

    public Map<Trait, Integer> getSlays() {
        return getTraits(TraitSkillType.SLAY);
    }

    public void clearSlay() {
        clearTraits(TraitSkillType.SLAY);
    }

    public void putSap(Trait r, int level) {
        putTrait(TraitSkillType.SAP, r, level);
    }

    public void setSap(Trait r, int level) {
        setTrait(TraitSkillType.SAP, r, level);
    }

    public int getSap(Trait r) {
        return getTrait(TraitSkillType.SAP, r);
    }

    public Map<Trait, Integer> getSaps() {
        return getTraits(TraitSkillType.SAP);
    }

    public void clearSap() {
        clearTraits(TraitSkillType.SAP);
    }

    public void putDominate(Trait r, int level) {
        putTrait(TraitSkillType.DOMINATE, r, level);
    }

    public void setDominate(Trait r, int level) {
        setTrait(TraitSkillType.DOMINATE, r, level);
    }

    public int getDominate(Trait r) {
        return getTrait(TraitSkillType.DOMINATE, r);
    }

    public Map<Trait, Integer> getDominates() {
        return getTraits(TraitSkillType.DOMINATE);
    }

    public void clearDominate() {
        clearTraits(TraitSkillType.DOMINATE);
    }


    public void putBoost(Trait r, int level) { putTrait(TraitSkillType.BOOST, r, level); }
    public void setBoost(Trait r, int level) { setTrait(TraitSkillType.BOOST, r, level); }
    public Map<Trait, Integer> getBoosts() { return getTraits(TraitSkillType.BOOST); }
    public void clearBoost() { clearTraits(TraitSkillType.BOOST); }

    public void putCommand(Trait r, int level) { putTrait(TraitSkillType.COMMAND, r, level); }
    public void setCommand(Trait r, int level) { setTrait(TraitSkillType.COMMAND, r, level); }
    public Map<Trait, Integer> getCommands() { return getTraits(TraitSkillType.COMMAND); }
    public void clearCommand() { clearTraits(TraitSkillType.COMMAND); }

    public SkillLoadOut copy() {
        SkillLoadOut c = new SkillLoadOut(source);
        c.normalSkills.putAll(normalSkills);
        c.traitSkills.putAll(traitSkills);
        c.slots.addAll(slots);
        return c;
    }

    public static SkillLoadOut combine(@NotNull List<SkillLoadOut> list) {
        Objects.requireNonNull(list);
        SkillLoadOut combined = new SkillLoadOut(SkillSource.TOTAL);
        for (SkillLoadOut lo : list) {
            if (lo == null) continue;
            lo.normalSkills.forEach((k, v) -> combined.normalSkills.merge(
                    k, v, k == Skill.REGRESSION_HEAL ? Integer::max : Integer::sum
            ));            lo.traitSkills.forEach((k, v) -> combined.traitSkills.merge(k, v, Integer::sum));
        }
        return combined;
    }
}