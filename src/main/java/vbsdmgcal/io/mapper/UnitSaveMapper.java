package vbsdmgcal.io.mapper;

import vbsdmgcal.io.Catalog;
import vbsdmgcal.io.LoadReport;
import vbsdmgcal.io.dto.StatBonus;
import vbsdmgcal.io.dto.UnitSave;
import vbsdmgcal.io.dto.UnitSave.SkillEdits;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.equipment.EquipSlot;
import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.skill.AssistSkill;
import vbsdmgcal.model.skill.AssistSkillInstance;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.unit.GenericUnit;
import vbsdmgcal.model.unit.HeroUnit;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.model.stats.UnitStatsModifier;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;

public final class UnitSaveMapper {
    public static final int CURRENT_VERSION = 1;

    private UnitSaveMapper() {
    }

    // ── Save ──────────────────────────────────────────────────────────────

    public static UnitSave toSave(Unit u, Unit template) {
        String prefix = null, suffix = null, hero = null;
        if (u instanceof GenericUnit g) {
            prefix = nameOf(g.getPrefix());
            suffix = nameOf(g.getSuffix());
        } else if (u instanceof HeroUnit h) {
            hero = nameOf(h.getTitle());
        }

        List<String> equips = new ArrayList<>();
        for (EquipSlot slot : u.getEquipSlots().slots()) {
            Equipment e = slot.getEquipment();
            equips.add(e.key());
        }
        AssistSkillInstance a = u.getAssistSkill();
        // "NONE" is saved so that a cleared slot does not fall back to the template's default.
        UnitSave.AssistSave assist = !a.isNone() ? new UnitSave.AssistSave(a.getSkill().name(), a.getLevel())
                : template.getAssistSkill().isNone() ? null : new UnitSave.AssistSave("NONE", 0);
        Set<Race> races = u.getRaces();

        return new UnitSave(
                CURRENT_VERSION,
                u.getTemplateId(),
                diff(u.getName(), template.getName()),
                diff(u.getBaseMoonCycle1(), template.getBaseMoonCycle1()),
                diff(u.getBaseMoonCycle2(), template.getBaseMoonCycle2()),
                diff(u.getUnitClass(), template.getUnitClass()),
                diff(u.getExp(), template.getExp()),
                diff(u.getValor(), template.getValor()),
                diff(u.getMagnitude(), template.getMagnitude()),
                diff(u.getCost(), template.getCost()),
                races,
                bonusOf(u.getModifiers()),
                diff(u.isLeader(), template.isLeader()),
                assist,
                diffSkills(u.getBaseSkills(), template.getBaseSkills()),
                equips,
                prefix,
                suffix,
                hero,
                u.isAssisting()
        );
    }

    // ── Load ──────────────────────────────────────────────────────────────

    public static Unit fromSave(UnitSave s, Catalog catalog, LoadReport report) {
        if (s.version() > CURRENT_VERSION)
            throw new IllegalArgumentException("Save version " + s.version() + " is newer than supported");
        if (s.templateId() == null) throw new IllegalArgumentException("Save has no templateId");

        Unit u = catalog.newUnit(s.templateId());   // fresh deep copy; throws if the id is unknown
        if (s.name() != null) u.setName(s.name());
        if (s.moonCycle1() != null) u.setMoonCycle1(s.moonCycle1());
        if (s.moonCycle2() != null) u.setMoonCycle2(s.moonCycle2());
        if (s.unitClass() != null) u.setUnitClass(s.unitClass());
        if (s.name() != null) u.setName(s.name());
        if (s.exp() != null) u.setExp(s.exp());
        if (s.valor() != null) u.setValor(s.valor());
        if (s.magnitude() != null) u.setMagnitude(s.magnitude());
        if (s.leader() != null) u.setLeader(s.leader());
        if (s.bonus() != null) {
            StatBonus b = s.bonus();
            UnitStatsModifier m = new UnitStatsModifier(b.hp(), b.atk(), b.def(), b.spd());
            m.setWis(b.wis());
            u.setModifiers(m);
        }
        applySkills(u.getBaseSkills(), s.baseSkillEdits(), report);
        applyEquips(u, s.equips(), catalog, report);
        if (s.cost() != null) u.setCost(s.cost());
        if (s.races() != null) {
            u.getRaces().clear();
            for (Race r : s.races())
                if (r != null && r != Race.ALL) u.getRaces().add(r);
        }
// assist block, with the renamed accessor:
        if (Boolean.TRUE.equals(s.assisting())) u.setAssisting(true);
        if (s.assistSkill() != null && "NONE".equals(s.assistSkill().skill())) {
            u.setAssistSkill(new AssistSkillInstance());
        } else if (s.assistSkill() != null) {
            try {
                AssistSkill skill = AssistSkill.valueOf(s.assistSkill().skill());
                u.setAssistSkill(new AssistSkillInstance(skill, s.assistSkill().level()));
            } catch (IllegalArgumentException | NullPointerException ex) {
                report.error("assist skill", String.valueOf(s.assistSkill().skill()), ex);
            }
        }
        if (u instanceof GenericUnit g) {
            g.setPrefix(resolve(catalog.prefix(s.prefix()), s.prefix(), "prefix", report));
            g.setSuffix(resolve(catalog.suffix(s.suffix()), s.suffix(), "suffix", report));
        } else if (u instanceof HeroUnit h && s.heroTitle() != null) {
            HeroTitle ht = catalog.titlesFor(u.getTemplateId()).stream().filter(t -> t.toString().equals(s.heroTitle())).findFirst().orElse(null);
            if (ht == null) report.error("hero title", s.heroTitle(), new NoSuchElementException("not found"));
            else h.setTitle(ht);
        }
        return u;
    }

    private static void applyEquips(Unit u, List<String> names, Catalog catalog, LoadReport report) {
        if (names == null) return;
        List<EquipSlot> slots = u.getEquipSlots().slots();
        for (int i = 0; i < slots.size() && i < names.size(); i++) {
            String name = names.get(i);
            if (name == null) continue;
            Equipment e = resolve(catalog.equipment(name), name, "equipment", report);
            if (e == null) continue;
            try {
                slots.get(i).setEquipment(e);          // per slot, so one mismatch doesn't drop the others
            } catch (IllegalArgumentException ex) {
                report.error("equipment", name, ex);
            }
        }
    }

    private static <T> T resolve(T found, String name, String kind, LoadReport report) {
        if (name != null && found == null) report.error(kind, name, new NoSuchElementException("not found"));
        return found;
    }

    // ── Skill deltas ──────────────────────────────────────────────────────
    static SkillEdits diffSkills(SkillLoadOut cur, SkillLoadOut base) {
        SkillEdits e = new SkillEdits(
                diffMap(cur.getNormalSkills(), base.getNormalSkills(), Skill::name),
                diffMap(cur.getSlays(), base.getSlays(), Trait::name),
                diffMap(cur.getSaps(), base.getSaps(), Trait::name),
                diffMap(cur.getDominates(), base.getDominates(), Trait::name),
                diffMap(cur.getBoosts(), base.getBoosts(), Trait::name),
                diffMap(cur.getCommands(), base.getCommands(), Trait::name));
        boolean empty = e.skills() == null && e.slay() == null && e.sap() == null && e.dominate() == null
                && e.boost() == null && e.command() == null;
        return empty ? null : e;
    }
    private static <K> Map<String, Integer> diffMap(Map<K, Integer> cur, Map<K, Integer> base,
                                                    Function<K, String> keyName) {
        Set<K> keys = new HashSet<>(cur.keySet());
        keys.addAll(base.keySet());
        Map<String, Integer> out = new TreeMap<>();
        for (K k : keys) {
            int c = cur.getOrDefault(k, 0), b = base.getOrDefault(k, 0);
            if (c != b) out.put(keyName.apply(k), c);   // 0 means "removed"
        }
        return out.isEmpty() ? null : out;
    }

    static void applySkills(SkillLoadOut target, SkillEdits e, LoadReport report) {
        if (e == null) return;
        applyMap(e.skills(),   Skill::valueOf,             target::setNormalSkill, report);
        applyMap(e.slay(),     UnitSaveMapper::parseTrait, target::setSlay,        report);
        applyMap(e.sap(),      UnitSaveMapper::parseTrait, target::setSap,         report);
        applyMap(e.dominate(), UnitSaveMapper::parseTrait, target::setDominate,    report);
        applyMap(e.boost(),    UnitSaveMapper::parseTrait, target::setBoost,       report);
        applyMap(e.command(),  UnitSaveMapper::parseTrait, target::setCommand,     report);
    }
    private static final Map<String, Trait> TRAITS_BY_NAME = buildTraitTable();

    private static Map<String, Trait> buildTraitTable() {
        Map<String, Trait> m = new HashMap<>();
        for (Race r : Race.values()) m.put(r.name(), r);
        for (MoonCycle c : MoonCycle.values()) {
            if (c == MoonCycle.NONE) continue;                 // placeholder, never a real trait
            if (m.put(c.name(), c) != null)
                throw new IllegalStateException("Race and MoonCycle share the name " + c.name()
                        + "; saves can no longer tell them apart");
        }
        return Map.copyOf(m);
    }

    private static Trait parseTrait(String name) {
        Trait t = name == null ? null : TRAITS_BY_NAME.get(name);
        if (t == null) throw new IllegalArgumentException("Unknown trait: " + name);
        return t;
    }
    private static <K> void applyMap(Map<String, Integer> edits, Function<String, K> parser,
                                     BiConsumer<K, Integer> setter, LoadReport report) {
        if (edits == null) return;
        edits.forEach((name, level) -> {
            try {
                setter.accept(parser.apply(name), level);
            } catch (IllegalArgumentException | NullPointerException ex) {
                report.error("skill edit", name, ex);
            }
        });
    }

    private static StatBonus bonusOf(UnitStatsModifier m) {
        if (m.getHp() == 0 && m.getAtk() == 0 && m.getDef() == 0 && m.getSpd() == 0 && m.getWis() == 0) return null;
        return new StatBonus(m.getHp(), m.getAtk(), m.getDef(), m.getSpd(), m.getWis());
    }
    // ── Helpers ───────────────────────────────────────────────────────────

    private static <T> T diff(T value, T base) {
        return Objects.equals(value, base) ? null : value;
    }

    private static String nameOf(GenericTitle t) {
        return t == null ? null : t.getName();
    }

    private static String nameOf(HeroTitle t) {
        return t == null ? null : t.toString();
    }
}