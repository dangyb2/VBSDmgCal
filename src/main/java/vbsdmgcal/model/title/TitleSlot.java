package vbsdmgcal.model.title;

public enum TitleSlot {
    ANY(0),
    PREFIX(1),
    SUFFIX(2),
    COMBINED(-1),
    HERO(99);

    private final int pos;

    TitleSlot(int pos) {
        this.pos = pos;
    }

    public int pos() {
        return pos;
    }

    public boolean isPrefix() {
        return this == PREFIX || this == ANY;
    }

    public boolean isSuffix() {
        return this == SUFFIX || this == ANY;
    }

    public static TitleSlot fromPos(int pos) {
        return switch (pos) {
            case 0 -> ANY;
            case 1 -> PREFIX;
            case 2 -> SUFFIX;
            default -> throw new IllegalArgumentException("Unknown TitleSlot pos: " + pos);
        };
    }
}