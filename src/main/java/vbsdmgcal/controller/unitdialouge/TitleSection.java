package vbsdmgcal.controller.unitdialouge;

import vbsdmgcal.model.Medal;
import vbsdmgcal.model.trait.MoonCycle;
import vbsdmgcal.ui.InfoTooltips;
import org.controlsfx.control.SearchableComboBox;
import vbsdmgcal.io.GameDataLoader;
import vbsdmgcal.model.title.GenericTitle;
import vbsdmgcal.model.title.HeroTitle;
import vbsdmgcal.model.unit.GenericUnit;
import vbsdmgcal.model.unit.HeroUnit;
import vbsdmgcal.model.unit.Unit;
import vbsdmgcal.util.ComboUtil;

import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

final class TitleSection {
    private final SearchableComboBox<HeroTitle> heroCombo;
    private final SearchableComboBox<GenericTitle> prefixCombo, suffixCombo;
    private final Runnable onChanged;
    private Unit unit;
    private boolean populating;

    TitleSection(SearchableComboBox<HeroTitle> hero,
                 SearchableComboBox<GenericTitle> prefix,
                 SearchableComboBox<GenericTitle> suffix,
                 Runnable onChanged) {
        this.heroCombo = hero; this.prefixCombo = prefix; this.suffixCombo = suffix;
        this.onChanged = onChanged;

        for (var c : List.of(hero, prefix, suffix))
            c.managedProperty().bind(c.visibleProperty());

        InfoTooltips.install(hero, HeroTitle::getName, HeroTitle::getSkills,
                t -> InfoTooltips.describe(t.getStats(), t.getSkills()));
        for (var c : List.of(prefix, suffix)) {
            InfoTooltips.install(c, GenericTitle::getName, GenericTitle::getSkills, TitleSection::describe);
        }

        bind(hero,   HeroUnit.class,    HeroUnit::setTitle);
        bind(prefix, GenericUnit.class, GenericUnit::setPrefix);
        bind(suffix, GenericUnit.class, GenericUnit::setSuffix);
    }
    private static String describe(GenericTitle t) {
        String gives = InfoTooltips.describe(t.getStats(), t.getSkills());
        MoonCycle moon = t.getMoonCycle();
        if (moon != MoonCycle.NONE)
            gives = (gives + "\n" + InfoTooltips.MOON_PREFIX + moon.name()).strip();
        Medal medal = t.getMedal(); // null for the "Prefix" and "Suffix" placeholders
        return medal == null ? gives : "Medal: " + medal.name() + "\n" + gives;
    }
    private <T, U extends Unit> void bind(SearchableComboBox<T> combo, Class<U> type,
                                          BiConsumer<U, T> setter) {
        combo.valueProperty().addListener((_, _, v) -> {
            if (populating || v == null || !type.isInstance(unit)) return;
            setter.accept(type.cast(unit), v);
            onChanged.run();
        });
        ComboUtil.keepValueOnFilter(combo, () -> populating);
    }

    void populate(Unit unit) {
        this.unit = unit;
        populating = true;
        try {
            boolean hero = unit instanceof HeroUnit;
            heroCombo.setVisible(hero);
            prefixCombo.setVisible(!hero);
            suffixCombo.setVisible(!hero);

            if (unit instanceof HeroUnit h) {
                setItems(heroCombo, HeroTitle.getHeroTitles(h.getTemplateId()), h.getTitle());
                clear(prefixCombo);
                clear(suffixCombo);
            } else if (unit instanceof GenericUnit g) {
                int maxRank = Medal.getMaxTitleRank(g.getGrowth());
                clear(heroCombo);
                setItems(prefixCombo, filter(GameDataLoader.getGenericPrefixDatabase(), maxRank), g.getPrefix());
                setItems(suffixCombo, filter(GameDataLoader.getGenericSuffixDatabase(), maxRank), g.getSuffix());
            }
        } finally {
            populating = false;
        }
    }

    private static List<GenericTitle> filter(Collection<GenericTitle> db, int maxRank) {
        return db.stream().filter(t -> t.getRank() <= maxRank).toList();
    }

    private static <T> void setItems(SearchableComboBox<T> c, Collection<T> items, T selected) {
        c.setValue(null);
        c.getItems().setAll(items);
        c.setValue(items.contains(selected) ? selected : null);
    }

    private static <T> void clear(SearchableComboBox<T> c) {
        c.setValue(null);
        c.getItems().clear();
    }
}