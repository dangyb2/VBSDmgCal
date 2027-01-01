package vbsdmgcal.app;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.stage.Modality;
import javafx.stage.Stage;
import vbsdmgcal.controller.DmgCalController;
import vbsdmgcal.io.Catalog;
import vbsdmgcal.io.GameDataLoader;

import java.io.IOException;

public class DmgCalApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        Catalog catalog;
        try {
            catalog = GameDataLoader.loadAllData();
        } catch (RuntimeException e) {          // missing or empty data file
            showAlert("Failed to load game data",
                    e.getMessage() != null ? e.getMessage() : e.toString());
            Platform.exit();
            return;
        }

        FXMLLoader fxmlLoader = new FXMLLoader(DmgCalApplication.class.getResource("/fxml/DmgCal.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        DmgCalController controller = fxmlLoader.getController();
        controller.setCatalog(catalog);

        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }

    public static Stage showDialog(Parent root, String title) {

        Stage dialogStage = new Stage();
        dialogStage.setTitle(title);
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.setResizable(false);
        return dialogStage;
    }

    public static void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        String text = String.valueOf(message);
        if (text.length() > 200 || text.lines().count() > 3) {   // long reports must scroll
            TextArea area = new TextArea(text);
            area.setEditable(false);
            area.setWrapText(true);
            alert.setHeaderText(title);
            alert.getDialogPane().setContent(area);
        } else {
            alert.setHeaderText(text);
        }
        theme(alert);
        alert.showAndWait();
    }

    /** Dialogs have their own scene, so they need the stylesheet added to them. */
    public static void theme(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(
                DmgCalApplication.class.getResource("/css/style.css").toExternalForm());
    }

}