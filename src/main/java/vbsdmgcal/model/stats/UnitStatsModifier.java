package vbsdmgcal.model.stats;

public class UnitStatsModifier {
    private int hp,atk,def,spd,wis;

    public UnitStatsModifier() {}

    public UnitStatsModifier(int hp, int atk, int def, int spd) {
        this.hp=hp;
        this.atk=atk;
        this.def=def;
        this.spd=spd;
    }

    public int getWis() {
        return wis;
    }

    public void setWis(int wis) {
        this.wis = wis;
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }

    public int getAtk() {
        return atk;
    }

    public void setAtk(int atk) {
        this.atk = atk;
    }

    public int getDef() {
        return def;
    }

    public void setDef(int def) {
        this.def = def;
    }

    public int getSpd() {
        return spd;
    }

    public void setSpd(int spd) {
        this.spd = spd;
    }
}
