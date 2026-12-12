package vbsdmgcal.io;

import vbsdmgcal.model.equipment.Equipment;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.unit.GenericUnit;
import vbsdmgcal.model.unit.HeroUnit;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.model.unit.UnitTemplate;

import java.util.*;
import java.util.function.Function;

public final class Catalog {
    private final Map<String, UnitTemplate> templates;
    private final Map<String, Equipment> equipByKey;
    private final Map<String, GenericTitle> prefixByName;
    private final Map<String, GenericTitle> suffixByName;

    public Catalog(List<UnitTemplate> units, List<Equipment> equips,
                   List<GenericTitle> prefixes, List<GenericTitle> suffixes,
                   LoadReport report) {
        this.templates    = index(units,    UnitTemplate::id,      "unit",      report);
        this.equipByKey   = index(equips,   Equipment::key,        "equipment", report);
        this.prefixByName = index(prefixes, GenericTitle::getName, "prefix",    report);
        this.suffixByName = index(suffixes, GenericTitle::getName, "suffix",    report);
    }

    public UnitTemplate template(String id) {
        UnitTemplate t = templates.get(id);
        if (t == null) throw new NoSuchElementException("Unknown unit id: " + id);
        return t;
    }

    /** Fresh instance every call, built from the template. */
    public Unit newUnit(String id) {
        UnitTemplate t = template(id);
        return t.isHero() ? new HeroUnit(t) : new GenericUnit(t);
    }

    public Equipment equipment(String key)  { return equipByKey.get(key); }
    public GenericTitle prefix(String name) { return prefixByName.get(name); }
    public GenericTitle suffix(String name) { return suffixByName.get(name); }

    public NavigableSet<HeroTitle> titlesFor(String unitId) {
        return HeroTitle.getHeroTitles(unitId);
    }
    private static <T> Map<String, T> index(List<T> items, Function<T, String> keyOf,
                                            String label, LoadReport report) {
        Map<String, T> map = new HashMap<>();
        for (T item : items) {
            if (map.putIfAbsent(keyOf.apply(item), item) != null)
                report.note(label + ": duplicate '" + keyOf.apply(item) + "' (second one ignored)");
        }
        return Collections.unmodifiableMap(map);
    }
}