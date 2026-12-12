package vbsdmgcal.model.skill;

public class AssistSkillInstance {
    private AssistSkill skill;
    private int level;
    public AssistSkillInstance() {
            this.skill = AssistSkill.NONE;
    }
    public AssistSkillInstance(AssistSkill skill, int level) {
        this.skill = skill;
        setLevel(level);
    }
    public AssistSkillInstance copy(){
        return new AssistSkillInstance(skill, level);}
    public Skill getSkill() { return skill.toSkill(); }
    public void setSkill(AssistSkill assistSkill) {
        this.skill = assistSkill;
        setLevel(level);
    }

    public int getLevel() {
        return level;
    }
    public int getCap() {
        return skill.isNone() ? 0 : Math.min(skill.toSkill().cap, AssistSkill.ASSIST_SKILL_CAP);
    }
    public void setLevel(int level) {
        this.level = skill.isNone() ? 0 : Math.clamp(level, 1,getCap());
    }
    public boolean isNone() { return skill.isNone(); }

}
