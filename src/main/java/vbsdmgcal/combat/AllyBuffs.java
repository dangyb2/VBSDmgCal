package vbsdmgcal.combat;

import org.jetbrains.annotations.NotNull;
import vbsdmgcal.model.skill.Skill;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.unit.Unit;

import java.util.ArrayList;
import java.util.List;

/** A unit's stats with its own, division and legion buffs, without needing an opponent. */
public final class AllyBuffs {

    private AllyBuffs() {}

    /**
     * Includes assist skills, the division's Equipment Boost, Formation, Dominate, Boost, Command,
     * Dragon Song, Dragon Resonance and Berserk. Leaves out moon cycle, time of day and enemy debuffs.
     */
    public static UnitStats stats(@NotNull Unit unit) {
        List<List<Unit>> divisions = new ArrayList<>();
        divisions.add(Assists.division(unit, unit.getTeammates()));
        divisions.addAll(unit.getOtherDivisions());
        divisions = Assists.apply(divisions);

        List<Unit> own = divisions.getFirst();
        Combatant self = new Combatant(own.getFirst(), true);
        self.setAllies(own.subList(1, own.size()));
        self.setOtherDivisions(divisions.subList(1, divisions.size()));

        StatBuilder.addFlatAllyBuffs(self);
        StatBuilder.addDragonBuffs(self);
        StatBuilder.applyBerserk(self);
        StatBuilder.addCommandBuffs(self);
        StatBuilder.applyResonancePercent(self);
        if (self.hasSkill(Skill.BERSERK))
            self.getCombatStats().setWis(1);
        return self.getCombatStats().toUnitStats();
    }
}
