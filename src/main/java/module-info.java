module vbsdmgcal {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.controlsfx.controls;
    requires com.google.gson;
    requires static org.jetbrains.annotations;
    requires java.sql;   // compile-time only (@NotNull)

    // JavaFX reflectively instantiates the Application subclass.
    exports vbsdmgcal.app;

    // FXMLLoader instantiates controllers and injects @FXML fields / calls handlers.
    opens vbsdmgcal.controller to javafx.fxml;
    opens vbsdmgcal.controller.unitdialouge to javafx.fxml;

    // Gson reflects over the save/data records, and over the enums they use.
    opens vbsdmgcal.io.dto to com.google.gson;
    opens vbsdmgcal.model to com.google.gson;
    opens vbsdmgcal.model.trait to com.google.gson;
    opens vbsdmgcal.combat to com.google.gson;   // MoonCycle moved here
}