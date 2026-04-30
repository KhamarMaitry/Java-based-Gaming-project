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
    @FXML private TextField matchSizeField;
    @FXML private Button startBtn;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        // Centralized state update method to prevent bugs when switching modes
        javafx.beans.value.ChangeListener<Boolean> modeListener = (obs, oldVal, newVal) -> updateUIState();
        
        networkModeRadio.selectedProperty().addListener(modeListener);
        localModeRadio.selectedProperty().addListener(modeListener);
        joinRadio.selectedProperty().addListener(modeListener);
        hostRadio.selectedProperty().addListener(modeListener);

        matchSizeField.textProperty().addListener((obs, oldVal, newVal) -> {
            updateDeckSizeOptions(newVal);
        });

        // Initial setup
        updateUIState();

        // Initialize default
        matchSizeField.setText("2");
    }

    private void updateUIState() {
        boolean isNetwork = networkModeRadio.isSelected();
        boolean isJoin = joinRadio.isSelected();
        
        networkConfigBox.setDisable(!isNetwork);
        
        if (isNetwork && isJoin) {
            gameConfigBox.setDisable(true);
            startBtn.setText("Join Game");
            ipAddressField.setDisable(false);
        } else {
            gameConfigBox.setDisable(false);
            startBtn.setText("Start Game");
            ipAddressField.setDisable(!isJoin); 
        }
    }

    private void updateDeckSizeOptions(String kStr) {
        try {
            int k = Integer.parseInt(kStr);
            if (k < 1 || k > 45) {
                return;
            }
            
            Integer currentSelected = deckSizeCombo.getValue();
            deckSizeCombo.getItems().clear();
            
            List<Integer> validDeckSizes = new ArrayList<>();
            int maxI = 45 / k;
            if (maxI >= 1) {
                validDeckSizes.add(k * 1); // Lowest multiple
                if (maxI >= 2) {
                    if (maxI >= 3) {
                        int midI = (1 + maxI) / 2;
                        validDeckSizes.add(k * midI); // Average multiple
                    }
                    validDeckSizes.add(k * maxI); // Highest multiple
                }
            }
            
            deckSizeCombo.getItems().addAll(validDeckSizes);
            if (currentSelected != null && validDeckSizes.contains(currentSelected)) {
                deckSizeCombo.getSelectionModel().select(currentSelected);
            } else if (!validDeckSizes.isEmpty()) {
                deckSizeCombo.getSelectionModel().select(0);
            }
        } catch (NumberFormatException e) {
            // ignore invalid input
        }
    }

    @FXML
    protected void onStartClick() {
        boolean isLocal = localModeRadio.isSelected();
        boolean isHost = hostRadio.isSelected();
        String ip = ipAddressField.getText();
        Integer deckSize = deckSizeCombo.getValue();
        Integer matchSizeK = null;
        try {
            matchSizeK = Integer.parseInt(matchSizeField.getText());
        } catch (NumberFormatException e) {
            // Handled below
        }

        if (deckSize == null || matchSizeK == null || matchSizeK < 1 || matchSizeK > 45) {
            statusLabel.setText("Please select valid deck size and K value (1-45).");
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
