package vbsdmgcal.ui;

import vbsdmgcal.model.skill.SkillSource;

import java.util.Locale;

public final class SourceStyle {
    private SourceStyle() {}

    public static String of(SkillSource source) {
        return "source-" + source.name().toLowerCase(Locale.ROOT);
    }
}