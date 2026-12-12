package vbsdmgcal.util;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
public class DamagePotential {

    private final StringProperty attackerName = new SimpleStringProperty();
    private final StringProperty defenderName = new SimpleStringProperty();
    private final DoubleProperty hitChance = new SimpleDoubleProperty();
    private final DoubleProperty critChance = new SimpleDoubleProperty();
    private final DoubleProperty avgDamage = new SimpleDoubleProperty();
    private final DoubleProperty avgDamageTaken = new SimpleDoubleProperty();

    public DamagePotential(String attackerName,
                           String defenderName,
                           double hitChance,
                           double critChance,
                           double avgDamage, double avgDamageTaken) {

        this.attackerName.set(attackerName);
        this.hitChance.set(hitChance);
        this.defenderName.set(defenderName);
        this.critChance.set(critChance);
        this.avgDamage.set(avgDamage);
        this.avgDamageTaken.set(avgDamageTaken);
    }
    public String getAttackerName() { return attackerName.get(); }
    public String getDefenderName() { return defenderName.get(); }

    public double getAvgDamage() { return avgDamage.get(); }
    public double getCritChance() {
        return critChance.get();
    }
    public StringProperty attackerNameProperty() { return attackerName; }
    public StringProperty defenderNameProperty() { return defenderName; }
    public DoubleProperty critChanceProperty() { return critChance; }
    public DoubleProperty avgDamageProperty() { return avgDamage; }

    public double getAvgDamageTaken() {
        return avgDamageTaken.get();
    }

    public DoubleProperty avgDamageTakenProperty() {
        return avgDamageTaken;
    }

    public double getHitChance() {
        return hitChance.get();
    }

    public DoubleProperty hitChanceProperty() {
        return hitChance;
    }

    public void setHitChance(double hitChance) {
        this.hitChance.set(hitChance);
    }
}
