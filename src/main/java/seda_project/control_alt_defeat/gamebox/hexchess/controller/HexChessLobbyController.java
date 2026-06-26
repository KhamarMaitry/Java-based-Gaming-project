package seda_project.control_alt_defeat.gamebox.hexchess.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import seda_project.control_alt_defeat.gamebox.hexchess.model.HexChessBot;
import seda_project.control_alt_defeat.gamebox.hexchess.network.ChessNetworkDiscovery;
import seda_project.control_alt_defeat.gamebox.hexchess.network.ChessNetworkManager;
import seda_project.control_alt_defeat.gamebox.hexchess.network.ChessNetworkMessages;

import java.io.IOException;

public class HexChessLobbyController {

    @FXML
    private TextField player1Name;
    @FXML
    private TextField player2Name;

    @FXML
    private RadioButton localModeRadio;
    @FXML
    private ToggleGroup modeGroup;

    @FXML
    private VBox discoveryBox;
    @FXML
    private TextField playerNameField;
    @FXML
    private Button playLocalBtn;
    @FXML
    private Button playBotBtn;
    @FXML
    private Button customModeBtn;
    @FXML
    private Button customBotModeBtn;
    @FXML
    private Button hostLanBtn;
    @FXML
    private Button scanGamesBtn;
    @FXML
    private Button joinSelectedBtn;
    @FXML
    private ListView<ChessNetworkDiscovery.HostInfo> hostListView;
    @FXML
    private Label statusLabel;

    @FXML
    private RadioButton easyRadio;
    @FXML
    private RadioButton mediumRadio;
    @FXML
    private RadioButton hardRadio;
    @FXML
    private ToggleGroup difficultyGroup;

    @FXML
    private VBox botDifficultyBox;
    @FXML
    private VBox roomBox;
    @FXML
    private Label roomStatusLabel;
    @FXML
    private Button startMatchBtn;

    private ChessNetworkDiscovery discovery;
    private ChessNetworkManager net;
    private boolean isHost = false;
    private String playerName = "Player";
    private String remoteName = "Opponent";

    public void initialize() {
        discovery = new ChessNetworkDiscovery();
        if (modeGroup != null) {
            modeGroup.selectedToggleProperty().addListener((obs, o, n) -> updateModeSettings());
            updateModeSettings();
        }
    }

    private void updateModeSettings() {
        if (localModeRadio == null)
            return;
        boolean isLocal = localModeRadio.isSelected();

        if (player1Name != null)
            player1Name.setDisable(!isLocal);
        if (player2Name != null)
            player2Name.setDisable(!isLocal);

        if (playerNameField != null)
            playerNameField.setDisable(isLocal);
        if (playLocalBtn != null)
            playLocalBtn.setDisable(!isLocal);
        if (playBotBtn != null)
            playBotBtn.setDisable(!isLocal);
        if (customModeBtn != null)
            customModeBtn.setDisable(!isLocal);
        if (customBotModeBtn != null)
            customBotModeBtn.setDisable(!isLocal);
        if (botDifficultyBox != null)
            botDifficultyBox.setDisable(!isLocal);

        if (hostLanBtn != null) {
            hostLanBtn.setDisable(isLocal || (scanGamesBtn != null && "Stop Scanning".equals(scanGamesBtn.getText())));
        }
        if (scanGamesBtn != null) {
            scanGamesBtn.setDisable(isLocal || (hostLanBtn != null && "Stop Hosting".equals(hostLanBtn.getText())));
        }
        if (joinSelectedBtn != null)
            joinSelectedBtn.setDisable(isLocal);
        if (hostListView != null)
            hostListView.setDisable(isLocal);
    }

    @FXML
    public void onStartClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessBoard.fxml"));
            Parent root = loader.load();
            HexChessController controller = loader.getController();

            String p1 = (player1Name != null && !player1Name.getText().isBlank())
                    ? player1Name.getText()
                    : "White";
            String p2 = (player2Name != null && !player2Name.getText().isBlank())
                    ? player2Name.getText()
                    : "Black";

            controller.initData(p1, p2);
            player1Name.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onPlayBotClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessBoard.fxml"));
            Parent root = loader.load();
            HexChessController controller = loader.getController();

            String humanName = (player1Name != null && !player1Name.getText().isBlank())
                    ? player1Name.getText()
                    : "Player";

            controller.initBotData(humanName, getSelectedDifficulty());

            javafx.scene.Node ref = player1Name != null ? player1Name : player2Name;
            if (ref != null)
                ref.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private HexChessBot.Difficulty getSelectedDifficulty() {
        if (easyRadio != null && easyRadio.isSelected())
            return HexChessBot.Difficulty.EASY;
        if (hardRadio != null && hardRadio.isSelected())
            return HexChessBot.Difficulty.HARD;
        return HexChessBot.Difficulty.MEDIUM;
    }

    @FXML
    public void onCustomBotModeClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessSetup.fxml"));
            Parent root = loader.load();
            HexChessSetupController ctrl = loader.getController();

            String p1 = (player1Name != null && !player1Name.getText().isBlank())
                    ? player1Name.getText() : "White";

            ctrl.initSetup(p1, getSelectedDifficulty());

            javafx.scene.Node ref = player1Name != null ? player1Name : player2Name;
            if (ref != null)
                ref.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onCustomModeClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessSetup.fxml"));
            Parent root = loader.load();
            HexChessSetupController ctrl = loader.getController();

            String p1 = (player1Name != null && !player1Name.getText().isBlank())
                    ? player1Name.getText() : "White";
            String p2 = (player2Name != null && !player2Name.getText().isBlank())
                    ? player2Name.getText() : "Black";

            ctrl.initSetup(p1, p2);

            javafx.scene.Node ref = player1Name != null ? player1Name : player2Name;
            if (ref != null)
                ref.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onHostGame() {
        if ("Stop Hosting".equals(hostLanBtn.getText())) {
            if (discovery != null)
                discovery.stopBroadcasting();
            if (net != null) {
                net.close();
                net = null;
            }
            hostLanBtn.setText("Host LAN Game");
            updateModeSettings();
            if (statusLabel != null)
                statusLabel.setText("Hosting stopped.");
            return;
        }

        hostLanBtn.setText("Stop Hosting");
        updateModeSettings();

        playerName = getNetworkName();
        String hostIp = "127.0.0.1";
        try {
            hostIp = java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ignored) {
        }

        try {
            net = new ChessNetworkManager();
            int port = net.startHosting();
            if (statusLabel != null)
                statusLabel.setText("Hosting on " + hostIp + ":" + port + "...");

            new Thread(() -> {
                try {
                    net.waitForConnection();
                    javafx.application.Platform.runLater(() -> {
                        discovery.stopBroadcasting();
                        enterRoom(true);
                    });
                } catch (Exception ignored) {
                }
            }).start();

            discovery.startBroadcasting(playerName, port);
        } catch (Exception e) {
            if (statusLabel != null)
                statusLabel.setText("Failed to host: " + e.getMessage());
        }
    }

    @FXML
    public void onScanGames() {
        if ("Stop Scanning".equals(scanGamesBtn.getText())) {
            if (discovery != null)
                discovery.stopListening();
            scanGamesBtn.setText("Scan for Games");
            updateModeSettings();
            if (statusLabel != null)
                statusLabel.setText("Scanning stopped.");
            if (hostListView != null)
                hostListView.getItems().clear();
            return;
        }

        scanGamesBtn.setText("Stop Scanning");
        updateModeSettings();
        if (hostListView != null)
            hostListView.getItems().clear();
        if (statusLabel != null)
            statusLabel.setText("Scanning for Chess games...");

        discovery.startListening(info -> javafx.application.Platform.runLater(() -> {
            if (hostListView != null) {
                boolean exists = hostListView.getItems().stream()
                        .anyMatch(i -> i.ipAddress.equals(info.ipAddress));
                if (!exists)
                    hostListView.getItems().add(info);
            }
        }));
    }

    @FXML
    public void onJoinSelected() {
        if (hostListView == null)
            return;
        ChessNetworkDiscovery.HostInfo selected = hostListView.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;

        playerName = getNetworkName();
        discovery.stopListening();
        if (scanGamesBtn != null)
            scanGamesBtn.setText("Scan for Games");
        updateModeSettings();
        discovery.stopBroadcasting();

        if (net != null) {
            net.close();
            net = null;
        }

        if (statusLabel != null)
            statusLabel.setText("Connecting to " + selected.hostName + "...");
        net = new ChessNetworkManager();
        new Thread(() -> {
            try {
                net.joinGame(selected.ipAddress, selected.tcpPort);
                javafx.application.Platform.runLater(() -> enterRoom(false));
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    if (statusLabel != null)
                        statusLabel.setText("Connection failed: " + e.getMessage());
                });
            }
        }).start();
    }

    private void enterRoom(boolean host) {
        this.isHost = host;
        if (discoveryBox != null) {
            discoveryBox.setVisible(false);
            discoveryBox.setManaged(false);
        }
        if (roomBox != null) {
            roomBox.setVisible(true);
            roomBox.setManaged(true);
        }
        if (statusLabel != null)
            statusLabel.setText("Connected!");

        if (startMatchBtn != null)
            startMatchBtn.setDisable(!isHost);
        if (roomStatusLabel != null) {
            roomStatusLabel.setText(isHost
                    ? "You are the Host (White). Start when ready!"
                    : "Waiting for Host to start...");
        }

        net.send(new ChessNetworkMessages.SystemMessage(
                ChessNetworkMessages.SystemMessage.Type.SET_NAME, playerName));

        net.onMessageReceived = msg -> {
            if (msg instanceof ChessNetworkMessages.SystemMessage sm) {
                if (sm.type == ChessNetworkMessages.SystemMessage.Type.SET_NAME) {
                    remoteName = sm.payload;
                } else if (sm.type == ChessNetworkMessages.SystemMessage.Type.START_GAME) {
                    launchNetworkGame();
                }
            }
        };

        net.onDisconnect = reason -> javafx.application.Platform.runLater(() -> {
            if (statusLabel != null)
                statusLabel.setText("Opponent disconnected.");
            if (roomBox != null) {
                roomBox.setVisible(false);
                roomBox.setManaged(false);
            }
            if (discoveryBox != null) {
                discoveryBox.setVisible(true);
                discoveryBox.setManaged(true);
            }
            Alert a = new Alert(Alert.AlertType.INFORMATION,
                    "The LAN connection was lost. Returning to menu.", ButtonType.OK);
            a.setTitle("Connection Lost");
            a.showAndWait();
            onBackClick();
        });
    }

    @FXML
    public void onStartMatch() {
        if (!isHost)
            return;
        net.send(new ChessNetworkMessages.SystemMessage(
                ChessNetworkMessages.SystemMessage.Type.START_GAME, ""));
        launchNetworkGame();
    }

    private void launchNetworkGame() {
        cleanup();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessBoard.fxml"));
            Parent root = loader.load();
            HexChessController ctrl = loader.getController();
            ctrl.initNetworkData(playerName, remoteName, isHost, net);
            javafx.scene.Node ref = (statusLabel != null) ? statusLabel
                    : (hostLanBtn != null ? hostLanBtn : null);
            if (ref != null)
                ref.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onBackClick() {
        cleanup();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            javafx.scene.Node ref = player1Name != null ? player1Name
                    : (statusLabel != null ? statusLabel : hostLanBtn);
            if (ref != null)
                ref.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void cleanup() {
        if (discovery != null) {
            discovery.stopBroadcasting();
            discovery.stopListening();
        }
    }

    private String getNetworkName() {
        if (playerNameField != null && !playerNameField.getText().isBlank())
            return playerNameField.getText();
        if (player1Name != null && !player1Name.getText().isBlank())
            return player1Name.getText();
        return "Player";
    }
}
