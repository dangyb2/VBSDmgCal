package vbsdmgcal.model.title;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.skill.SkillLoadOut;
import vbsdmgcal.model.skill.SkillSource;
import vbsdmgcal.model.stats.NonUnitStats;

import java.util.*;

public final class HeroTitle extends Title implements Comparable<HeroTitle> {
    private static final Map<String, TreeSet<HeroTitle>> heroTitles = new HashMap<>();
    @NotNull
    private final String heroId;
    private final int pos;
    public static final String NONE_NAME="Hero Title";
     HeroTitle(@NotNull String heroId, int pos, @NotNull String name, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills, TitleSlot slot) {
        super(name, stats, skills, slot);
        this.heroId = heroId;
        this.pos = pos;
    }

    private static HeroTitle createPrefix(@NotNull String heroId, int pos, @NotNull String name, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills) {
        return new HeroTitle(heroId, pos, name, stats, skills, TitleSlot.PREFIX);
    }

    private static HeroTitle createSuffix(@NotNull String heroId, int pos, @NotNull String name, @NotNull SkillLoadOut skills) {
        return new HeroTitle(heroId, pos, name, new NonUnitStats(), skills, TitleSlot.SUFFIX);
    }

    public static void createTitle(
            @NotNull String heroId, int pos, @NotNull String name1, @NotNull NonUnitStats stats, @NotNull SkillLoadOut skills1,
            @NotNull String name2, @NotNull SkillLoadOut skills2
    ) {
        HeroTitle prefix = createPrefix(heroId, pos, name1, stats, skills1);
        HeroTitle suffix = createSuffix(heroId, pos, name2, skills2);
        HeroTitle heroTitle =  HeroTitle.combine(prefix, suffix);
        titlesFor(heroId).add(heroTitle);

    }
    public @NotNull String getHeroId() {
        return heroId;
    }
    public int getPos() {
        return pos;
    }
    private static TreeSet<HeroTitle> titlesFor(@NotNull String heroId) {
        return heroTitles.computeIfAbsent(heroId, id -> {
            TreeSet<HeroTitle> set = new TreeSet<>();
            set.add(new HeroTitle(id, 0, NONE_NAME, new NonUnitStats(), new SkillLoadOut(SkillSource.TITLE), TitleSlot.HERO));
            return set;
        });
    }
    public static @NotNull NavigableSet<HeroTitle> getHeroTitles(@NotNull String heroId) {
        return Collections.unmodifiableNavigableSet(titlesFor(heroId));
    }
    public static @NotNull HeroTitle getNone(@NotNull String heroId) {
        return titlesFor(heroId).first();
    }
    public static void clearRegistry() {
        heroTitles.clear();
    }
    @Override
    public int compareTo(@NotNull HeroTitle o) {
        return Integer.compare(this.pos, o.pos);
    }
    @Override
    public boolean equals(Object o) {
        return o instanceof HeroTitle h && heroId.equals(h.heroId) && pos == h.pos && slot == h.slot;
    }
    @Override
    public int hashCode() {
        return Objects.hash(heroId, pos, slot);
    }

    public static HeroTitle combine(@NotNull HeroTitle prefix, @NotNull HeroTitle suffix) {
        Objects.requireNonNull(prefix);
        Objects.requireNonNull(suffix);
        if (!prefix.getSlot().isPrefix()) throw new IllegalArgumentException("First title must be a prefix: " + prefix);
        if (!suffix.getSlot().isSuffix()) throw new IllegalArgumentException("Second title must be a suffix: " + suffix);
        if (!prefix.heroId.equals(suffix.heroId) || prefix.pos != suffix.pos)
            throw new IllegalArgumentException("Titles belong to different heroes or positions");

        return new HeroTitle(prefix.heroId, prefix.pos,
                prefix.name+" "+suffix.name,   // see below
                prefix.getStats().plus(suffix.getStats()),
                SkillLoadOut.combine(List.of(prefix.skills, suffix.skills)),
                TitleSlot.HERO);
    }
}