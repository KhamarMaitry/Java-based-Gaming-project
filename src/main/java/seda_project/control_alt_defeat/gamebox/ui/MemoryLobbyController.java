package seda_project.control_alt_defeat.gamebox.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MemoryLobbyController {

    @FXML
    private TextField playerNameField;
    @FXML
    private RadioButton localModeRadio;
    @FXML
    private RadioButton networkModeRadio;
    @FXML
    private VBox networkConfigBox;
    @FXML
    private RadioButton hostRadio;
    @FXML
    private RadioButton joinRadio;
    @FXML
    private TextField ipAddressField;
    @FXML
    private HBox hostAddressBox;
    @FXML
    private Label hostAddressLabel;
    @FXML
    private HBox joinAddressBox;
    @FXML
    private ComboBox<Integer> deckSizeCombo;
    @FXML
    private TextField matchSizeField;
    @FXML
    private Button startBtn;
    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        // Mode toggle listener
        javafx.beans.value.ChangeListener<Boolean> modeListener = (obs, oldVal, newVal) -> {
            boolean isNetwork = networkModeRadio.isSelected();
            boolean isJoin = joinRadio.isSelected();
            boolean isHost = hostRadio.isSelected();

            networkConfigBox.setDisable(!isNetwork);
            if (isNetwork && isJoin) {
                startBtn.setText("Join Game");
                ipAddressField.setDisable(false);
                hostAddressBox.setVisible(false);
                hostAddressBox.setManaged(false);
                joinAddressBox.setVisible(true);
                joinAddressBox.setManaged(true);
            } else {
                startBtn.setText("Start Game");
                ipAddressField.setDisable(!isJoin);
                if (isNetwork && isHost) {
                    hostAddressLabel.setText(getLocalIpAddress());
                    hostAddressBox.setVisible(true);
                    hostAddressBox.setManaged(true);
                    joinAddressBox.setVisible(false);
                    joinAddressBox.setManaged(false);
                } else {
                    hostAddressBox.setVisible(false);
                    hostAddressBox.setManaged(false);
                    joinAddressBox.setVisible(true);
                    joinAddressBox.setManaged(true);
                }
            }
        };

        networkModeRadio.selectedProperty().addListener(modeListener);
        localModeRadio.selectedProperty().addListener(modeListener);
        joinRadio.selectedProperty().addListener(modeListener);
        hostRadio.selectedProperty().addListener(modeListener);

        matchSizeField.textProperty().addListener((obs, oldVal, newVal) -> updateDeckSizeOptions(newVal));
        matchSizeField.setText("2");
    }

    private void updateDeckSizeOptions(String kStr) {
        try {
            int k = Integer.parseInt(kStr);
            if (k < 1 || k > 45)
                return;
            Integer currentSelected = deckSizeCombo.getValue();
            deckSizeCombo.getItems().clear();
            List<Integer> validDeckSizes = new ArrayList<>();
            int maxI = 45 / k;
            if (maxI >= 1) {
                validDeckSizes.add(k);
                if (maxI >= 3)
                    validDeckSizes.add(k * ((1 + maxI) / 2));
                if (maxI >= 2)
                    validDeckSizes.add(k * maxI);
            }
            deckSizeCombo.getItems().addAll(validDeckSizes);
            if (currentSelected != null && validDeckSizes.contains(currentSelected)) {
                deckSizeCombo.getSelectionModel().select(currentSelected);
            } else if (!validDeckSizes.isEmpty()) {
                deckSizeCombo.getSelectionModel().select(0);
            }
        } catch (NumberFormatException e) {
            /* ignore */ }
    }

    @FXML
    public void onStartClick() {
        boolean isLocal = localModeRadio.isSelected();
        boolean isHost = hostRadio.isSelected();
        String ip = ipAddressField.getText();
        Integer deckSize = deckSizeCombo.getValue();
        Integer matchSizeK = null;
        try {
            matchSizeK = Integer.parseInt(matchSizeField.getText());
        } catch (NumberFormatException ignored) {
        }

        if (deckSize == null || matchSizeK == null || matchSizeK < 1 || matchSizeK > 45) {
            statusLabel.setText("Please select valid deck size and K value (1–45).");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/GameBoard.fxml"));
            Parent root = loader.load();
            GameBoardController boardController = loader.getController();
            boardController.initGame(isLocal, isHost, ip, deckSize, matchSizeK);
            startBtn.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
            statusLabel.setText("Error loading game: " + e.getMessage());
        }
    }

    @FXML
    public void onBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            startBtn.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String getLocalIpAddress() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (ni.isLoopback() || !ni.isUp())
                    continue;
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr.getHostAddress().indexOf(':') == -1)
                        return addr.getHostAddress();
                }
            }
        } catch (SocketException ignored) {
        }
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
