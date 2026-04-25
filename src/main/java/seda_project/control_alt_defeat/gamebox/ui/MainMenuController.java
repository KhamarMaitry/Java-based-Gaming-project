package seda_project.control_alt_defeat.gamebox.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainMenuController {

    @FXML private RadioButton localModeRadio;
    @FXML private RadioButton networkModeRadio;
    @FXML private VBox networkConfigBox;
    @FXML private RadioButton hostRadio;
    @FXML private RadioButton joinRadio;
    @FXML private TextField ipAddressField;
    @FXML private VBox gameConfigBox;
    @FXML private ComboBox<Integer> deckSizeCombo;
    @FXML private ComboBox<Integer> matchSizeCombo;
    @FXML private Button startBtn;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        networkModeRadio.selectedProperty().addListener((obs, oldVal, newVal) -> {
            networkConfigBox.setDisable(!newVal);
        });

        joinRadio.selectedProperty().addListener((obs, oldVal, newVal) -> {
            ipAddressField.setDisable(!newVal);
            gameConfigBox.setDisable(newVal); // Client doesn't configure game rules
            startBtn.setText(newVal ? "Join Game" : "Start Game");
        });

        deckSizeCombo.getItems().addAll(15, 30, 45);
        deckSizeCombo.getSelectionModel().select(1); // Select 30 by default

        deckSizeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            updateMatchSizeOptions(newVal);
        });

        // Initialize K options based on 30
        updateMatchSizeOptions(30);
    }

    private void updateMatchSizeOptions(Integer deckSize) {
        if (deckSize == null) return;
        
        Integer currentSelected = matchSizeCombo.getValue();
        matchSizeCombo.getItems().clear();
        
        List<Integer> validK = new ArrayList<>();
        for (int k = 2; k <= 6; k++) {
            if (deckSize % k == 0) {
                validK.add(k);
            }
        }
        
        matchSizeCombo.getItems().addAll(validK);
        if (currentSelected != null && validK.contains(currentSelected)) {
            matchSizeCombo.getSelectionModel().select(currentSelected);
        } else if (!validK.isEmpty()) {
            matchSizeCombo.getSelectionModel().select(0);
        }
    }

    @FXML
    protected void onStartClick() {
        boolean isLocal = localModeRadio.isSelected();
        boolean isHost = hostRadio.isSelected();
        String ip = ipAddressField.getText();
        Integer deckSize = deckSizeCombo.getValue();
        Integer matchSizeK = matchSizeCombo.getValue();

        if (deckSize == null || matchSizeK == null) {
            statusLabel.setText("Please select deck size and K value.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/GameBoard.fxml"));
            Parent root = loader.load();
            GameBoardController boardController = loader.getController();

            boardController.initGame(isLocal, isHost, ip, deckSize, matchSizeK);

            Stage stage = (Stage) startBtn.getScene().getWindow();
            stage.setScene(new Scene(root, 1024, 768));
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
            statusLabel.setText("Error loading game board: " + e.getMessage());
        }
    }
}
