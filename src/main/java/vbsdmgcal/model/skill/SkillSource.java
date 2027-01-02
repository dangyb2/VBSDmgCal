package vbsdmgcal.model.skill;

public enum SkillSource {
    BASE(8,false),
    LEADER(2,true),
    EQUIPMENT(2,true),
    TITLE(2,false),
    TOTAL(999,false);
    public final int max;
    public final boolean countSlay;
    SkillSource(int max, boolean countSlay) {
        this.max = max;
        this.countSlay = countSlay;
    }
}
