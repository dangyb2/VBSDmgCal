package vbsdmgcal.io;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import vbsdmgcal.io.dto.*;
import vbsdmgcal.io.mapper.*;
import vbsdmgcal.model.Medal;
import vbsdmgcal.model.Terrain;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.model.trait.Trait;
import vbsdmgcal.model.trait.UnitClass;
import vbsdmgcal.model.equipment.*;
import vbsdmgcal.model.trait.Race;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.title.TitleSlot;
import vbsdmgcal.model.unit.UnitTemplate;
import vbsdmgcal.model.stats.NonUnitStats;
import vbsdmgcal.model.stats.UnitStats;

import java.util.function.Function;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;
import java.util.function.Predicate;

public class GameDataLoader {

    private static final List<UnitTemplate> unitDatabase = new ArrayList<>();
    private static final Map<String, String> nameDictionary = new HashMap<>();
    private static final List<Equipment> equipDatabase = new ArrayList<>();
    private static final List<GenericTitle> genericPrefixDatabase = new ArrayList<>();
    private static final List<GenericTitle> genericSuffixDatabase = new ArrayList<>();
    private static final Map<String, GenericTitle> heroTitlePieces = new HashMap<>();
    private static final Set<String> heroIds = new HashSet<>();

    /** "No terrain" first, then every terrain in the data file. */
    public static List<Terrain> loadTerrains() {
        List<Terrain> out = new ArrayList<>();
        out.add(Terrain.NONE);
        nameDictionary.putAll(read("/data/Translations.json", new TypeToken<Map<String, String>>() {
        }.getType()));
        for (TerrainDTO d : readArray("/data/TerrainData.json", TerrainDTO[].class))
            {
            Terrain terrain = new Terrain(d.name(), d.name(), d.effect(), d.wall());
            // Night versions reuse the day translation unless they have one of their own.
            String label = nameDictionary.containsKey(d.name()) || !terrain.isNight()
                    ? translate(d.name())
                    : "Night - " + translate(terrain.baseName());
            out.add(new Terrain(d.name(), label, d.effect(), d.wall()));
        }
        return out;
    }

    public static Catalog loadAllData() {
        LoadReport report = new LoadReport();

        unitDatabase.clear();
        unitDatabase.add(UnitTemplate.DUMMY);
        equipDatabase.clear();
        equipDatabase.addAll(List.of(Equipment.NONE, Equipment.NONE_FOOD));
        heroIds.clear();
        genericPrefixDatabase.clear();
        genericPrefixDatabase.add(GenericTitle.NONE_PREFIX);
        genericSuffixDatabase.clear();
        genericSuffixDatabase.add(GenericTitle.NONE_SUFFIX);
        heroTitlePieces.clear();
        HeroTitle.clearRegistry();
        nameDictionary.clear();
        nameDictionary.putAll(read("/data/Translations.json",
                new TypeToken<Map<String, String>>() {
                }.getType()));
        loadTitles(report);
        equipDatabase.addAll(loadAll("equipment",
                readArray("/data/EquipmentData.json", EquipmentDataSetDTO[].class),
                EquipmentDataSetDTO::name, d -> buildEquipment(d, report), report,
                GameDataLoader::isPastSupportedEquipTypes));
        loadHeroTitles(report);
        unitDatabase.addAll(loadAll(
                readArray("/data/UnitData.json", UnitDataSetDTO[].class),
                UnitDataSetDTO::name, d -> buildUnit(d, report), report));
        Catalog catalog = new Catalog(
                unitDatabase,
                equipDatabase,
                genericPrefixDatabase,
                genericSuffixDatabase,
                report);
        report.print();
        return catalog;
    }

    private static UnitTemplate buildUnit(UnitDataSetDTO dto, LoadReport report) {
        if (isBlank(dto.name())) return null;

        UnitStats stats = new UnitStats(dto.basic()._hp(), dto.basic()._pow(),
                dto.basic()._def(), dto.basic()._spd(), dto.basic()._wis());
        SkillLoadOut base = loadSkills(SkillSource.BASE,dto.skillBase(), report);
        SkillLoadOut leader = loadSkills(SkillSource.LEADER,dto.leader(), report);
        traitsFromChars(dto.special()).forEach(r -> base.putSlay(r, 1));
        Set<Race> races = racesFromChars(dto.tribe());
        String name = translate(dto.name());
        boolean isHero = heroIds.contains(dto.id());
        return new UnitTemplate(dto.id(), name, MoonCycle.fromId(dto.divine().get(0)),MoonCycle.fromId(dto.divine().get(1)),
                UnitClass.fromId(dto.job()), stats, dto.cost(), dto.growth(), races, base, leader,
                EquipType.fromId(dto.equipID().get(0)), EquipType.fromId(dto.equipID().get(1)), isHero, loadAssist(dto.assist(), report));

    }

    private static Equipment buildEquipment(EquipmentDataSetDTO dto, LoadReport report) {
        if (isBlank(dto.name())) return null;
        EquipType type = EquipType.fromId(dto.equipType()._id());
        return new Equipment(translate(dto.name()), type,
                statsFrom(dto.status()), loadSkills(SkillSource.EQUIPMENT,dto.attach(), report));
    }

    private static void addToSkillLoadOut(SkillLoadOut out, String name, int power, LoadReport report) {
        Skill skill = SkillMapper.getSkillFromName(name);
        if (skill != null) {
            out.putNormalSkill(skill, power);
            return;
        }
        Trait trait = TraitMapper.getTraitFromKanji(name);
        if (trait != null) {
            if (name.endsWith("支配")) out.putDominate(trait, power);
            else if (name.endsWith("弱体")) out.putSap(trait, power);
            else if (name.endsWith("特攻")) out.putSlay(trait, power);
            else if (name.endsWith("活性")) out.putBoost(trait, power);
            else if (name.endsWith("指揮")) out.putCommand(trait, power);
            else {
                out.addBlankSlot();
                report.unmappedSkill(name);
            }
            return;
        }
        out.addBlankSlot();
        report.unmappedSkill(name);
    }

    private static <T, R> List<R> loadAll(T[] raw, Function<T, String> nameOf,
                                          Function<T, R> builder, LoadReport report) {
        return loadAll("unit", raw, nameOf, builder, report, _ -> false);
    }

    private static <T, R> List<R> loadAll(String label, T[] raw, Function<T, String> nameOf,
                                          Function<T, R> builder, LoadReport report,
                                          Predicate<T> stopAt) {
        List<R> out = new ArrayList<>();
        for (int i = 0; i < raw.length; i++) {
            T dto = raw[i];
            if (stopAt.test(dto)) {
                report.note(label + ": stopped at entry " + i + " (" + (raw.length - i) + " entries not read)");
                break;
            }
            try {
                R built = builder.apply(dto);
                if (built != null) out.add(built);
            } catch (RuntimeException e) {
                report.error(label, nameOf.apply(dto), e);
            }
        }
        return out;
    }

    private static boolean isPastSupportedEquipTypes(EquipmentDataSetDTO dto) {
        return !isBlank(dto.name())
                && dto.equipType() != null
                && dto.equipType()._id() >= EquipType.values().length - 1;
    }

    private static void loadTitles(LoadReport report) {
        Map<Integer, Medal> medals = new HashMap<>();
        for (MedalDTO m : readArray("/data/MedalData.json", MedalDTO[].class)) {
            medals.put(m.id() - 1, new Medal(translate(m.name()), m.rare()));
        }

        for (TitleDataSetDTO dto : readArray("/data/TitleData.json", TitleDataSetDTO[].class)) {
            try {
                MoonCycle moon = dto.divine() == null ? MoonCycle.NONE : MoonCycle.fromId(dto.divine());
                if (isBlank(dto.name())) continue;
                String id = dto.id() == null ? "" : dto.id();
                TitleSlot slot = TitleSlot.fromPos(dto.pos());
                SkillLoadOut skills = loadSkills(SkillSource.TITLE,
                        dto.attach() == null ? null : List.of(dto.attach()), report);
                if (!isBlank(dto.special()))
                    traitsFromChars(dto.special().substring(0, 1)).forEach(r -> skills.putSlay(r, 1));

                Medal medal = medals.get(dto.medal());
                if (medal == null && !isHeroTitleId(id)) {
                    throw new IllegalArgumentException("unknown medal " + dto.medal());
                }
                GenericTitle title = new GenericTitle(translate(dto.name()), medal,
                        statsFrom(dto.status()),moon, skills, slot);
                if (isHeroTitleId(id)) {
                    heroTitlePieces.put(id, title);
                } else {
                    if (slot.isPrefix()) genericPrefixDatabase.add(title);
                    if (slot.isSuffix()) genericSuffixDatabase.add(title);
                }
            } catch (RuntimeException e) {
                report.error("title", dto.name(), e);
            }
        }
    }

    private static void loadHeroTitles(LoadReport report) {
        for (HeroDataSetDTO dto : readArray("/data/HeroData.json", HeroDataSetDTO[].class)) {
            if (!isBlank(dto.unitId())) heroIds.add(dto.unitId());
            if (isBlank(dto.name())) continue;
            try {

                if (dto.titleLists() == null) continue;
                String heroId = dto.unitId();
                List<String> pre = orEmpty(dto.titleLists().prefix());
                List<String> suf = orEmpty(dto.titleLists().suffix());
                for (int i = 0; i < Math.min(pre.size(), suf.size()); i++) {
                    GenericTitle p = heroTitlePieces.get(pre.get(i));
                    GenericTitle s = heroTitlePieces.get(suf.get(i));
                    if (p == null || s == null) {
                        report.error("hero title", dto.name(), new IllegalStateException(
                                "unknown title id: " + pre.get(i) + " / " + suf.get(i)));
                        continue;
                    }
                    HeroTitle.createTitle(heroId, i + 1, p.getName(), p.getStats(), p.getSkills(),
                            s.getName(), s.getSkills());
                }
            } catch (RuntimeException e) {
                report.error("hero", dto.name(), e);
            }
        }
    }

    private static NonUnitStats statsFrom(List<StatusDTO> entries) {
        int atk = 0, def = 0, spd = 0, wis = 0;
        if (entries != null) for (StatusDTO e : entries) {
            switch (e._id()) {
                case "S001" -> atk = e._power();
                case "S002" -> def = e._power();
                case "S003" -> spd = e._power();
                case "S004" -> wis = e._power();
                default -> {
                }
            }
        }
        return new NonUnitStats(atk, def, spd, wis);
    }

    public static List<Equipment> getEquipDatabase() {
        return equipDatabase;
    }

    public static List<GenericTitle> getGenericPrefixDatabase() {
        return genericPrefixDatabase;
    }

    public static List<GenericTitle> getGenericSuffixDatabase() {
        return genericSuffixDatabase;
    }


    public static List<UnitTemplate> getUnitDatabase() {
        return unitDatabase;
    }

    private static final Gson GSON = new Gson();

    private static <T> T read(String path, Type type) {
        try (InputStream is = GameDataLoader.class.getResourceAsStream(path)) {
            if (is == null) throw new IllegalStateException("Missing resource: " + path);
            T result = GSON.fromJson(new InputStreamReader(is, StandardCharsets.UTF_8), type);
            if (result == null) throw new IllegalStateException("Empty file: " + path);
            return result;
        } catch (JsonParseException e) {
            throw new IllegalStateException("Bad JSON in " + path + ": " + e.getMessage(), e);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed reading " + path, e);
        }
    }

    private static <T> T[] readArray(String path, Class<T[]> type) {
        return read(path, type);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String translate(String name) {
        return nameDictionary.getOrDefault(name, name);

    }

    private static SkillLoadOut loadSkills(SkillSource source, List<SkillDataDTO> dos, LoadReport report) {
        SkillLoadOut out = new SkillLoadOut(source);
        if (dos == null) return out;
        for (SkillDataDTO s : dos) {
            if (s == null || isBlank(s._name())) continue;
            addToSkillLoadOut(out, s._name(), s._power(), report);
        }
        return out;
    }

    /** The unit's default assist skill: the first entry the app supports. */
    private static vbsdmgcal.model.skill.AssistSkillInstance loadAssist(List<SkillDataDTO> dos, LoadReport report) {
        SkillLoadOut parsed = loadSkills(SkillSource.BASE, dos, report);
        for (var entry : parsed.getNormalSkills().entrySet()) {
            for (var assist : vbsdmgcal.model.skill.AssistSkill.values()) {
                if (assist.skill == entry.getKey())
                    return new vbsdmgcal.model.skill.AssistSkillInstance(assist, entry.getValue());
            }
            report.error("assist skill", String.valueOf(entry.getKey()),
                    new IllegalArgumentException("not supported as an assist skill"));
        }
        return new vbsdmgcal.model.skill.AssistSkillInstance();
    }

    private static Set<Trait> traitsFromChars(String chars) {
        Set<Trait> out = new HashSet<>();
        if (chars == null) return out;
        for (char c : chars.toCharArray()) {
            Trait trait = TraitMapper.getTraitFromChar(c);
            if (trait != null) out.add(trait);
        }
        return out;
    }
    private static Set<Race> racesFromChars(String chars) {
        Set<Race> out = EnumSet.noneOf(Race.class);
        for (Trait t : traitsFromChars(chars))
            if (t instanceof Race r && r != Race.ALL) out.add(r);
        return out;
    }
    private static final Pattern HERO_TITLE_ID = Pattern.compile("[a-z]\\d+");

    private static boolean isHeroTitleId(String id) {
        return id != null && HERO_TITLE_ID.matcher(id).matches();
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

}


