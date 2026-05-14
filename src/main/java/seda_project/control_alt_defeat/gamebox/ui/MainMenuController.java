package seda_project.control_alt_defeat.gamebox.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import java.io.IOException;

public class MainMenuController {

    @FXML private Button memoryBtn;
    @FXML private Button tetrisBtn;
    @FXML private Label statusLabel;

    @FXML
    public void onMemoryMastersClick() {
        navigateTo("/MemoryLobby.fxml");
    }

    @FXML
    public void onTetrisMastersClick() {
        navigateTo("/TetrisLobby.fxml");
    }

    private void navigateTo(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();
            memoryBtn.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
            if (statusLabel != null) statusLabel.setText("Error: " + e.getMessage());
        }
    }
}
