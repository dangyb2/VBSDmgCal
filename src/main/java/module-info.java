module vbsdmgcal {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.google.gson;
    requires org.jetbrains.annotations;
    requires org.controlsfx.controls;
    requires java.sql;
    // These allow Gson to see your loading logic and mappers
    opens vbsdmgcal.io to com.google.gson;
    opens vbsdmgcal.io.mapper to com.google.gson;

    // ADD THIS LINE: This gives Gson reflective access to your Records/DTOs
    opens vbsdmgcal.io.dto to com.google.gson;

    exports vbsdmgcal.app;
    opens vbsdmgcal.app to javafx.fxml;
    exports vbsdmgcal.model.title;
    exports vbsdmgcal.controller;
    opens vbsdmgcal.controller to javafx.fxml, org.controlsfx.controls;
    exports vbsdmgcal.model.equipment;
    exports vbsdmgcal.model.unit;
    opens vbsdmgcal.model.unit to javafx.fxml;
    exports vbsdmgcal.model.skill;
    opens vbsdmgcal.model.skill to javafx.fxml;
    exports vbsdmgcal.io;
    exports vbsdmgcal.util;
    exports vbsdmgcal.combat;
    exports vbsdmgcal.model;

    exports vbsdmgcal.model.stats;
    exports vbsdmgcal.ui;
    opens vbsdmgcal.ui to javafx.fxml;
    opens vbsdmgcal.combat to javafx.fxml;
    opens vbsdmgcal.util to javafx.fxml;
    exports vbsdmgcal.controller.unitdialouge;
    opens vbsdmgcal.controller.unitdialouge to javafx.fxml, org.controlsfx.controls;
    opens vbsdmgcal.model to javafx.fxml;
}