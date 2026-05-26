package seda_project.control_alt_defeat.gamebox.tetris.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import seda_project.control_alt_defeat.gamebox.tetris.network.*;

public class TetrisLobbyController {
    @FXML private TextField playerNameField;
    @FXML private TextField player2NameField;
    @FXML private ListView<NetworkDiscovery.HostInfo> hostListView;
    @FXML private Label statusLabel;

    @FXML private VBox discoveryBox;
    @FXML private VBox roomBox;
    @FXML private Label roomStatusLabel;
    @FXML private Button startMatchBtn;

    @FXML private RadioButton localModeRadio;

    @FXML private ToggleGroup modeGroup;
    @FXML private Button playLocalBtn;
    @FXML private Button hostLanBtn;
    @FXML private Button scanGamesBtn;
    @FXML private Button joinSelectedBtn;

    private NetworkDiscovery discovery;
    private TetrisNetworkManager net;
    private boolean isHost = false;
    private String playerName;
    private String remoteName = "Opponent";

    public void initialize() {
        discovery = new NetworkDiscovery();
        if (modeGroup != null) {
            modeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
                updateModeSettings();
            });
            updateModeSettings();
        }
    }

    private void updateModeSettings() {
        if (localModeRadio == null) return;
        boolean isLocal = localModeRadio.isSelected();

        if (player2NameField != null) player2NameField.setDisable(!isLocal);
        if (playLocalBtn != null) playLocalBtn.setDisable(!isLocal);

        if (hostLanBtn != null) {
            hostLanBtn.setDisable(isLocal || (scanGamesBtn != null && "Stop Scanning".equals(scanGamesBtn.getText())));
        }
        if (scanGamesBtn != null) {
            scanGamesBtn.setDisable(isLocal || (hostLanBtn != null && "Stop Hosting".equals(hostLanBtn.getText())));
        }
        if (joinSelectedBtn != null) joinSelectedBtn.setDisable(isLocal);
        if (hostListView != null) hostListView.setDisable(isLocal);
    }

    @FXML
    public void onLocalPlay() {
        startGameScene(false, false);
    }

    @FXML
    public void onHostGame() {
        if ("Stop Hosting".equals(hostLanBtn.getText())) {
            if (discovery != null) discovery.stopBroadcasting();
            if (net != null) {
                net.close();
                net = null;
            }
            hostLanBtn.setText("Host LAN");
            updateModeSettings();
            statusLabel.setText("Hosting stopped.");
            return;
        }

        hostLanBtn.setText("Stop Hosting");
        updateModeSettings();

        playerName = playerNameField.getText();
        String hostIp = "127.0.0.1";
        try {
            hostIp = java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {}
        try {
            net = new TetrisNetworkManager();
            int actualPort = net.startHosting();
            statusLabel.setText("Hosting on " + hostIp + ":" + actualPort + "...");
            new Thread(() -> {
                try {
                    net.waitForConnection();
                    javafx.application.Platform.runLater(() -> {
                        discovery.stopBroadcasting();
                        enterRoom(true);
                    });
                } catch (Exception e) {}
            }).start();
            discovery.startBroadcasting(playerName, actualPort);
        } catch (Exception e) {
            statusLabel.setText("Failed to host: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    public void onScanGames() {
        if ("Stop Scanning".equals(scanGamesBtn.getText())) {
            if (discovery != null) discovery.stopListening();
            scanGamesBtn.setText("Scan Games");
            updateModeSettings();
            statusLabel.setText("Scanning stopped.");
            hostListView.getItems().clear();
            return;
        }

        scanGamesBtn.setText("Stop Scanning");
        updateModeSettings();

        hostListView.getItems().clear();
        statusLabel.setText("Scanning for local hosts...");

        java.util.Set<String> myIps = new java.util.HashSet<>();
        try {
            java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;
                java.util.Enumeration<java.net.InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress addr = addresses.nextElement();
                    myIps.add(addr.getHostAddress());
                }
            }
            myIps.add(java.net.InetAddress.getLocalHost().getHostAddress());
        } catch (Exception e) {}

        discovery.startListening(info -> {
            javafx.application.Platform.runLater(() -> {
                boolean exists = false;
                for (NetworkDiscovery.HostInfo item : hostListView.getItems()) {
                    if (item.ipAddress.equals(info.ipAddress)) exists = true;
                }
                if (!exists) hostListView.getItems().add(info);
            });
        });
    }

    @FXML
    public void onJoinSelected() {
        NetworkDiscovery.HostInfo selected = hostListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        playerName = playerNameField.getText();
        discovery.stopListening();
        scanGamesBtn.setText("Scan Games");
        updateModeSettings();
        discovery.stopBroadcasting();

        if (net != null) {
            net.close();
            net = null;
        }

        statusLabel.setText("Connecting to " + selected.hostName + "...");
        net = new TetrisNetworkManager();
        new Thread(() -> {
            try {
                net.joinGame(selected.ipAddress, selected.tcpPort);
                javafx.application.Platform.runLater(() -> enterRoom(false));
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> statusLabel.setText("Connection failed: " + e.getMessage()));
            }
        }).start();
    }

    private void enterRoom(boolean host) {
        this.isHost = host;
        discoveryBox.setVisible(false);
        discoveryBox.setManaged(false);
        roomBox.setVisible(true);
        roomBox.setManaged(true);
        statusLabel.setText("Connected!");

        startMatchBtn.setDisable(!isHost);
        if (isHost) roomStatusLabel.setText("You are the Host. Start when ready!");
        else roomStatusLabel.setText("Waiting for Host to start...");

        // Send our name immediately
        net.send(new TetrisNetworkMessages.SystemMessage(TetrisNetworkMessages.SystemMessage.Type.SET_NAME, playerName));

        net.onMessageReceived = msg -> {
            if (msg instanceof TetrisNetworkMessages.SystemMessage sysMsg) {
                if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.SET_NAME) {
                    remoteName = sysMsg.payload;
                } else if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.START_GAME) {
                    startGameScene(true, false);
                }
            }
        };

        net.onDisconnect = msg -> {
            javafx.application.Platform.runLater(() -> {
                statusLabel.setText("Opponent disconnected.");
                roomBox.setVisible(false); roomBox.setManaged(false);
                discoveryBox.setVisible(true); discoveryBox.setManaged(true);
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Connection Lost");
                alert.setHeaderText(null);
                alert.setContentText("The LAN connection is lost go back to Main Menu");
                alert.showAndWait();
                onBack();
            });
        };
    }

    @FXML
    public void onStartMatch() {
        if (isHost) {
            net.send(new TetrisNetworkMessages.SystemMessage(TetrisNetworkMessages.SystemMessage.Type.START_GAME, ""));
            startGameScene(true, true);
        }
    }

    @FXML
    public void onBack() {
        if (discovery != null) {
            discovery.stopBroadcasting();
            discovery.stopListening();
        }
        if (net != null) net.close();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            statusLabel.getScene().setRoot(root);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void startGameScene(boolean networked, boolean host) {
        if (discovery != null) {
            discovery.stopBroadcasting();
            discovery.stopListening();
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/TetrisBoard.fxml"));
            Parent root = loader.load();
            TetrisBoardController controller = loader.getController();

            if (networked) {
                controller.setNetworkSettings(networked, host, net, playerName, remoteName);
            } else {
                String p1 = (playerNameField != null && playerNameField.getText() != null && !playerNameField.getText().trim().isEmpty()) ? playerNameField.getText() : "Player 1";
                String p2 = (player2NameField != null && player2NameField.getText() != null && !player2NameField.getText().trim().isEmpty()) ? player2NameField.getText() : "Player 2";
                controller.setNetworkSettings(false, false, null, p1, p2);
            }

            statusLabel.getScene().setRoot(root);

            controller.startGame();
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Error starting game.");
        }
    }
}