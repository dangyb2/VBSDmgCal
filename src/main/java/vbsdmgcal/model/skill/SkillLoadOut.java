package vbsdmgcal.model.skill;

import java.util.*;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.race.Race;
import vbsdmgcal.model.race.RacialSkillType;

public final class SkillLoadOut {
    @NotNull
    private final Map<Skill, Integer> normalSkills = new EnumMap<>(Skill.class);
    @NotNull
    private final Map<RacialSkillType, Map<Race, Integer>> racialSkills = new EnumMap<>(RacialSkillType.class);
    @NotNull
    private final SkillSource source;

    public SkillLoadOut(@NotNull SkillSource source) {
        this.source = Objects.requireNonNull(source);
        for (RacialSkillType t : RacialSkillType.values())
            racialSkills.put(t, new EnumMap<>(Race.class));
    }

    private boolean countsTowardMax(RacialSkillType type) {
        return type != RacialSkillType.SLAY || source.countSlay;
    }

    public int limit() {
        int used = normalSkills.size();
        for (var e : racialSkills.entrySet())
            if (countsTowardMax(e.getKey())) used += e.getValue().size();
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
        map.merge(key, level, Integer::sum);
        if (countsTowardMax && exceededMax()) {
            restoreEntry(map, key, previous);
            throw new IllegalArgumentException("Exceeded max skill slots (" + source.max + ")");
        }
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

    // ---- normal skills ----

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
        if (Skill.ALT_SKILLS.contains(s)) level += getRawNormalSkill(Skill.FATE_ALTER);
        return Math.min(s.cap, level);
    }

    // ---- racial skills (generic) ----

    public void putRacial(RacialSkillType type, Race race, int level) {
        putToMap(racialSkills.get(type), race, level, countsTowardMax(type));
    }

    public void setRacial(RacialSkillType type, Race race, int level) {
        setInMap(racialSkills.get(type), race, level, countsTowardMax(type));
    }

    public int getRacial(RacialSkillType type, Race race) {
        return racialSkills.get(type).getOrDefault(race, 0);
    }

    public Map<Race, Integer> getRacial(RacialSkillType type) {
        return Collections.unmodifiableMap(racialSkills.get(type));
    }

    public void clearRacial(RacialSkillType type) {
        racialSkills.get(type).clear();
    }

    public void putSlay(Race r, int level) {
        putRacial(RacialSkillType.SLAY, r, level);
    }

    public void setSlay(Race r, int level) {
        setRacial(RacialSkillType.SLAY, r, level);
    }

    public int getSlay(Race r) {
        return getRacial(RacialSkillType.SLAY, r);
    }

    public Map<Race, Integer> getSlays() {
        return getRacial(RacialSkillType.SLAY);
    }

    public void clearSlay() {
        clearRacial(RacialSkillType.SLAY);
    }

    public void putSap(Race r, int level) {
        putRacial(RacialSkillType.SAP, r, level);
    }

    public void setSap(Race r, int level) {
        setRacial(RacialSkillType.SAP, r, level);
    }

    public int getSap(Race r) {
        return getRacial(RacialSkillType.SAP, r);
    }

    public Map<Race, Integer> getSaps() {
        return getRacial(RacialSkillType.SAP);
    }

    public void clearSap() {
        clearRacial(RacialSkillType.SAP);
    }

    public void putDominate(Race r, int level) {
        putRacial(RacialSkillType.DOMINATE, r, level);
    }

    public void setDominate(Race r, int level) {
        setRacial(RacialSkillType.DOMINATE, r, level);
    }

    public int getDominate(Race r) {
        return getRacial(RacialSkillType.DOMINATE, r);
    }

    public Map<Race, Integer> getDominates() {
        return getRacial(RacialSkillType.DOMINATE);
    }

    public void clearDominate() {
        clearRacial(RacialSkillType.DOMINATE);
    }


    public SkillLoadOut copy() {
        SkillLoadOut c = new SkillLoadOut(source);
        normalSkills.forEach(c::putNormalSkill);
        racialSkills.forEach((type, m) -> m.forEach((r, lv) -> c.putRacial(type, r, lv)));
        return c;
    }

    public static SkillLoadOut combine(@NotNull List<SkillLoadOut> list) {
        Objects.requireNonNull(list);
        SkillLoadOut combined = new SkillLoadOut(SkillSource.TOTAL);
        for (SkillLoadOut lo : list) {
            if (lo == null) continue;
            lo.normalSkills.forEach(combined::putNormalSkill);
            lo.racialSkills.forEach((type, m) -> m.forEach((r, lv) -> combined.putRacial(type, r, lv)));
        }
        return combined;
    }
}