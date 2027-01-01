package vbsdmgcal.controller.unitdialouge;

import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import vbsdmgcal.model.stats.UnitStats;
import vbsdmgcal.model.unit.Unit;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

final class StatsSection {
    private final List<TextField> derived;
    private final Map<TextField, Supplier<Integer>> modelValue = new LinkedHashMap<>();
    private final List<Runnable> commits = new ArrayList<>();
    private Unit unit;
    private boolean populating;

    StatsSection(TextField hp, TextField atk, TextField def, TextField spd, TextField wis,
                 TextField exp, TextField level, TextField magnitude,
                 TextField valor, TextField cost) {
        derived = List.of(hp, atk, def, spd, wis, exp, level);

        bind(hp,  UnitStats.MIN_STATS, UnitStats.MAX_STATS, stat(0), () -> unit.totalStats().hp());
        bind(atk, 1, 99999, stat(1), () -> unit.totalStats().atk());
        bind(def, 1, 99999, stat(2), () -> unit.totalStats().def());
        bind(spd, 1, 99999, stat(3), () -> unit.totalStats().spd());
        bind(wis, UnitStats.MIN_STATS, UnitStats.MAX_STATS, Unit::setDesiredWis, () -> unit.totalStats().wis());
        bind(exp,       0, 9_999_999, Unit::setExp,       () -> unit.getExp());
        // setLevel resets EXP to the level's minimum, so only call it on a real change
        bind(level, 1, 317,       (u, v) -> { if (v != u.getLevel()) u.setLevel(v); }, () -> unit.getLevel());
        bind(magnitude, 0, 100,       Unit::setMagnitude, () -> unit.getMagnitude());
        bind(valor,     0, 100,       Unit::setValor,     () -> unit.getValor());
        bind(cost,      1, 99,        Unit::setCost,      () -> unit.getCost());
    }

    private static BiConsumer<Unit, Integer> stat(int idx) {
        return (u, v) -> {
            UnitStats s = u.totalStats();
            int[] a = { s.hp(), s.atk(), s.def(), s.spd() };
            a[idx] = v;
            u.setDesiredStats(a[0], a[1], a[2], a[3]);
        };
    }

    private void bind(TextField tf, int min, int max,
                      BiConsumer<Unit, Integer> apply, Supplier<Integer> read) {
        modelValue.put(tf, read);

        // digits only, max 7 digits, so parseInt can never overflow
        tf.setTextFormatter(new TextFormatter<String>(
                c -> c.getControlNewText().matches("\\d{0,7}") ? c : null));

        tf.textProperty().addListener((_, _, t) -> {
            if (populating || unit == null || t.isEmpty()) return;   // empty is allowed mid-edit
            apply.accept(unit, Math.clamp(Integer.parseInt(t), min, max));
            write(tf, read.get());      // show what the model actually holds
            refreshStats();             // and update the other stat fields
        });

        Runnable commit = () -> {
            if (unit == null) return;
            String t = tf.getText();
            apply.accept(unit, Math.clamp(t.isEmpty() ? min : Integer.parseInt(t), min, max));
            write(tf, read.get());
            refreshStats();
        };
        commits.add(commit);
        tf.focusedProperty().addListener((_, _, focused) -> { if (!focused) commit.run(); });
        tf.setOnAction(_ -> commit.run());
    }

    void populate(Unit unit) {
        this.unit = unit;
        modelValue.forEach((tf, read) -> write(tf, read.get()));
    }

    /** Re-reads hp/atk/def/spd from the model, including the focused field. */
    void refreshStats() {
        if (unit == null) return;
        for (TextField tf : derived) write(tf, modelValue.get(tf).get());
    }

    /** Applies every field; call before OK. */
    void commitAll() {
        commits.forEach(Runnable::run);
    }

    private void write(TextField tf, int value) {
        String s = String.valueOf(value);
        if (s.equals(tf.getText())) return;
        boolean was = populating;
        populating = true;
        try {
            tf.setText(s);
            tf.positionCaret(s.length());
        } finally {
            populating = was;
        }
    }
}