package vbsdmgcal.model.stats;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

//Stats clamping per step is not bug
public class MutableUnitStats {
    private int hp, atk, def, spd, wis;
    private boolean deferred;

    /** Stops clamping ATK, DEF, SPD and WIS until {@link #settle()}, so flat changes can be summed. */
    public void defer() {
        deferred = true;
    }

    /** Clamps the summed ATK, DEF, SPD and WIS once and turns clamping back on. */
    public void settle() {
        deferred = false;
        setAtk(atk);
        setDef(def);
        setSpd(spd);
        setWis(wis);
    }

    private int limit(int value) {
        return deferred ? value : Math.clamp(value, UnitStats.MIN_STATS, UnitStats.MAX_STATS);
    }

    public MutableUnitStats(@NotNull UnitStats unitStats) {
        Objects.requireNonNull(unitStats);
        set(unitStats);
    }

    public MutableUnitStats(int hp, int atk, int def, int spd, int wis) {
        setHp(hp);
        setAtk(atk);
        setDef(def);
        setSpd(spd);
        setWis(wis);
    }
    public MutableUnitStats copy() {
        return new MutableUnitStats(hp, atk, def, spd, wis);
    }
    public void set(int hp, int atk, int def, int spd) {
        setHp(hp);
        setAtk(atk);
        setDef(def);
        setSpd(spd);
    }

    public void set(int atk, int def, int spd) {
        set(hp, atk, def, spd);
    }
    public void add(int dHp, int dAtk, int dDef, int dSpd) {
        setHp(hp + dHp);
        setAtk(atk + dAtk);
        setDef(def + dDef);
        setSpd(spd + dSpd);
    }
    public void add(int dAtk, int dDef, int dSpd) {
        add(0, dAtk, dDef, dSpd);
    }

    public void add(@NotNull UnitStatsModifier modifier) {
        Objects.requireNonNull(modifier);
        add(modifier.getHp(), modifier.getAtk(), modifier.getDef(), modifier.getSpd());
        addWis(modifier.getWis());
    }

    public void add(@NotNull NonUnitStats other) {
        Objects.requireNonNull(other);
        setAtk(atk + other.atk());
        setDef(def + other.def());
        setSpd(spd + other.spd());
        addWis(other.wis());
    }

    public int getWis() {
        return wis;
    }

    public void setWis(int wis) {
        this.wis = limit(wis);
    }

    public void addWis(int amount) {
        setWis(wis + amount);
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = Math.clamp(hp, 0, UnitStats.MAX_STATS);
    }

    public int getAtk() {
        return atk;
    }

    public void setAtk(int atk) {
        this.atk = limit(atk);
    }

    public int getDef() {
        return def;
    }

    public void setDef(int def) {
        this.def = limit(def);
    }

    public int getSpd() {
        return spd;
    }

    public void setSpd(int spd) {
        this.spd = limit(spd);
    }

    public void set(@NotNull UnitStats stats) {
        Objects.requireNonNull(stats);
        setHp(stats.hp());
        setAtk(stats.atk());
        setDef(stats.def());
        setSpd(stats.spd());
        setWis(stats.wis());
    }
    public void ex(double ex){
        addWis((int) (this.wis * ex / 4));
        this.add(
                (int) (this.atk * ex),
                (int) (this.def * ex),
                (int) (this.spd * ex));
    }
    public UnitStats toUnitStats() {
        return new UnitStats(Math.max(hp, 1), atk, def, spd, wis);
    }
}
