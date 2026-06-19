package seda_project.control_alt_defeat.gamebox.tetris.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import seda_project.control_alt_defeat.gamebox.tetris.network.*;

public class TetrisLobbyController {
    @FXML
    private TextField playerNameField;
    @FXML
    private TextField player2NameField;
    @FXML
    private ListView<NetworkDiscovery.HostInfo> hostListView;
    @FXML
    private Label statusLabel;

    @FXML
    private VBox discoveryBox;
    @FXML
    private VBox roomBox;
    @FXML
    private Label roomStatusLabel;
    @FXML
    private Button startMatchBtn;

    @FXML
    private RadioButton localModeRadio;
    @FXML
    private CheckBox dualBlockCheckBox;

    @FXML
    private ToggleGroup modeGroup;
    @FXML
    private ToggleGroup speedGroup;
    @FXML
    private ToggleGroup orientationGroup;
    @FXML
    private RadioButton speedSlowRadio;
    @FXML
    private RadioButton speedNormalRadio;
    @FXML
    private RadioButton speedFastRadio;
    @FXML
    private RadioButton horizontalModeRadio;
    @FXML
    private Button playLocalBtn;
    @FXML
    private Button hostLanBtn;
    @FXML
    private Button scanGamesBtn;
    @FXML
    private Button joinSelectedBtn;

    private NetworkDiscovery discovery;
    private TetrisNetworkManager net;
    private boolean isHost = false;
    private String playerName;
    private String remoteName = "Opponent";
    private boolean remoteHorizontal = false;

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
        if (localModeRadio == null)
            return;
        boolean isLocal = localModeRadio.isSelected();

        if (player2NameField != null)
            player2NameField.setDisable(!isLocal);
        if (playLocalBtn != null)
            playLocalBtn.setDisable(!isLocal);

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
        if (dualBlockCheckBox != null) {
            dualBlockCheckBox.setDisable(isLocal);
            if (isLocal)
                dualBlockCheckBox.setSelected(false);
        }
    }

    private double getSelectedSpeedMultiplier() {
        if (speedSlowRadio != null && speedSlowRadio.isSelected())
            return 0.5;
        if (speedFastRadio != null && speedFastRadio.isSelected())
            return 1.5;
        return 1.0;
    }

    private boolean isHorizontalSelected() {
        return horizontalModeRadio != null && horizontalModeRadio.isSelected();
    }

    @FXML
    public void onLocalPlay() {
        TetrisBoardController.GAME_SPEED_MULTIPLIER = getSelectedSpeedMultiplier();
        startGameScene(false, false, isHorizontalSelected(), false);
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
        } catch (Exception e) {
        }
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
                } catch (Exception e) {
                }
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
            if (discovery != null)
                discovery.stopListening();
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
            java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface
                    .getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp())
                    continue;
                java.util.Enumeration<java.net.InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress addr = addresses.nextElement();
                    myIps.add(addr.getHostAddress());
                }
            }
            myIps.add(java.net.InetAddress.getLocalHost().getHostAddress());
        } catch (Exception e) {
        }

        discovery.startListening(info -> {
            javafx.application.Platform.runLater(() -> {
                boolean exists = false;
                for (NetworkDiscovery.HostInfo item : hostListView.getItems()) {
                    if (item.ipAddress.equals(info.ipAddress))
                        exists = true;
                }
                if (!exists)
                    hostListView.getItems().add(info);
            });
        });
    }

    @FXML
    public void onJoinSelected() {
        NetworkDiscovery.HostInfo selected = hostListView.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;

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
        if (isHost)
            roomStatusLabel.setText("You are the Host. Start when ready!");
        else
            roomStatusLabel.setText("Waiting for Host to start...");

        // Send our name immediately
        net.send(
                new TetrisNetworkMessages.SystemMessage(TetrisNetworkMessages.SystemMessage.Type.SET_NAME, playerName));

        net.onMessageReceived = msg -> {
            if (msg instanceof TetrisNetworkMessages.SystemMessage sysMsg) {
                if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.SET_NAME) {
                    remoteName = sysMsg.payload;
                } else if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.SET_ORIENTATION) {
                    remoteHorizontal = Boolean.parseBoolean(sysMsg.payload);
                } else if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.START_GAME) {
                    try {
                        TetrisBoardController.GAME_SPEED_MULTIPLIER = Double.parseDouble(sysMsg.payload);
                    } catch (Exception e) {
                        TetrisBoardController.GAME_SPEED_MULTIPLIER = 1.0;
                    }
                    // Use host's orientation, not the client's local toggle.
                    startGameScene(true, false, remoteHorizontal, false);
                } else if (sysMsg.type == TetrisNetworkMessages.SystemMessage.Type.START_GAME_DUAL) {
                    try {
                        TetrisBoardController.GAME_SPEED_MULTIPLIER = Double.parseDouble(sysMsg.payload);
                    } catch (Exception e) {
                        TetrisBoardController.GAME_SPEED_MULTIPLIER = 1.0;
                    }
                    // Use host's orientation, not the client's local toggle.
                    startGameScene(true, false, remoteHorizontal, true);
                }
            }
        };

        net.onDisconnect = msg -> {
            javafx.application.Platform.runLater(() -> {
                statusLabel.setText("Opponent disconnected.");
                roomBox.setVisible(false);
                roomBox.setManaged(false);
                discoveryBox.setVisible(true);
                discoveryBox.setManaged(true);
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
            double speed = getSelectedSpeedMultiplier();
            boolean dualBlock = dualBlockCheckBox != null && dualBlockCheckBox.isSelected();
            boolean horizontal = isHorizontalSelected();
            TetrisBoardController.GAME_SPEED_MULTIPLIER = speed;
            // Send orientation to client BEFORE the start message so they have it ready.
            net.send(new TetrisNetworkMessages.SystemMessage(
                    TetrisNetworkMessages.SystemMessage.Type.SET_ORIENTATION,
                    String.valueOf(horizontal)));
            TetrisNetworkMessages.SystemMessage.Type msgType = dualBlock
                    ? TetrisNetworkMessages.SystemMessage.Type.START_GAME_DUAL
                    : TetrisNetworkMessages.SystemMessage.Type.START_GAME;
            net.send(new TetrisNetworkMessages.SystemMessage(msgType, String.valueOf(speed)));
            startGameScene(true, true, horizontal, dualBlock);
        }
    }

    @FXML
    public void onBack() {
        if (discovery != null) {
            discovery.stopBroadcasting();
            discovery.stopListening();
        }
        if (net != null)
            net.close();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            statusLabel.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onHowToPlay() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("How to Play");
        DialogPane dialogPane = dialog.getDialogPane();
        try {
            dialogPane.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        } catch (Exception e) {
        }
        dialogPane.setStyle("-fx-background-color: #1a1a3a; -fx-padding: 20px;");

        Label titleLabel = new Label("TETRIS MASTERS RULES");
        titleLabel.setStyle(
                "-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: linear-gradient(to right, #4facfe, #00f2fe); -fx-padding: 0 0 15 0;");

        VBox contentBox = new VBox(15);
        contentBox.setStyle("-fx-background-color: transparent;");

        // ── Game Rules ────────────────────────────────────────────────────────────
        VBox rulesBox = new VBox(8);
        Label rulesHeader = new Label("Game Rules");
        rulesHeader.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #00f2fe;");
        Label rule1 = new Label(
                "• Objective: Arrange falling blocks to form complete horizontal lines. Completed lines are cleared and earn score.");
        Label rule2 = new Label(
                "• Game Over: The game ends when block pile-ups reach the top of the grid and no new block can spawn.");
        Label rule3 = new Label(
                "• Swap Mechanic: Colliding your block with a Power-Up (White/Magenta square) triggers an instant board swap!");
        rule1.setWrapText(true);
        rule2.setWrapText(true);
        rule3.setWrapText(true);
        rulesBox.getChildren().addAll(rulesHeader, rule1, rule2, rule3);

        GridPane keysGrid = new GridPane();
        keysGrid.setHgap(25);
        keysGrid.setVgap(10);
        keysGrid.setStyle("-fx-padding: 10 0 0 0;");

        Label p1Header = new Label("Player 1 / Host");
        p1Header.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #ff0844;");
        keysGrid.add(p1Header, 0, 0, 2, 1);

        keysGrid.add(new Label("W:"), 0, 1);
        keysGrid.add(new Label("Rotate Piece"), 1, 1);
        keysGrid.add(new Label("A / D:"), 0, 2);
        keysGrid.add(new Label("Move Left / Right"), 1, 2);
        keysGrid.add(new Label("S:"), 0, 3);
        keysGrid.add(new Label("Hard Drop"), 1, 3);

        Label p2Header = new Label("Player 2 / Client");
        p2Header.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #84fab0;");
        keysGrid.add(p2Header, 2, 0, 2, 1);

        keysGrid.add(new Label("UP Arrow:"), 2, 1);
        keysGrid.add(new Label("Rotate Piece"), 3, 1);
        keysGrid.add(new Label("LEFT / RIGHT Arrow:"), 2, 2);
        keysGrid.add(new Label("Move Left / Right"), 3, 2);
        keysGrid.add(new Label("DOWN Arrow:"), 2, 3);
        keysGrid.add(new Label("Hard Drop"), 3, 3);

        // ── Horizontal Mode ───────────────────────────────────────────────────────
        VBox horizontalBox = new VBox(6);
        Label horizontalHeader = new Label("Horizontal Mode");
        horizontalHeader.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #f7971e;");
        Label horizontalDesc = new Label(
                "• In Horizontal mode the board is rotated 90°. Gravity pulls blocks to the right for Player 1 " +
                "and to the left for Player 2.\n" +
                "• The key layout stays the same, A/D (or LEFT/RIGHT arrows) move the piece along the " +
                "gravity axis, and W/UP arrow rotates it.");
        horizontalDesc.setWrapText(true);
        horizontalBox.getChildren().addAll(horizontalHeader, horizontalDesc);

        // ── Dual Block Mode ───────────────────────────────────────────────────────
        VBox dualBox = new VBox(6);
        Label dualHeader = new Label("Dual Block Mode");
        dualHeader.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #a18cd1;");
        Label dualDesc = new Label(
                "• In Dual Block Mode each player controls two independent falling pieces at the same time.\n" +
                "• Player 1 / Host:   WASD → Piece 1  |  Arrow keys → Piece 2\n" +
                "• Player 2 / Client: WASD → Piece 1  |  Arrow keys → Piece 2");
        dualDesc.setWrapText(true);
        dualBox.getChildren().addAll(dualHeader, dualDesc);

        VBox hostNoteBox = new VBox(4);
        Label hostNoteHeader = new Label("Orientation & Dual Block Mode");
        hostNoteHeader.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #fda085;");
        Label hostNoteDesc = new Label(
                "• The game orientation (Vertical / Horizontal) and whether Dual Block Mode is enabled " +
                "are chosen exclusively by the Host before starting the match. " +
                "These settings are applied automatically to both players.");
        hostNoteDesc.setWrapText(true);
        hostNoteBox.getChildren().addAll(hostNoteHeader, hostNoteDesc);

        contentBox.getChildren().addAll(titleLabel, rulesBox, keysGrid, horizontalBox, dualBox, hostNoteBox);

        ScrollPane scroll = new ScrollPane(contentBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #1a1a3a; -fx-background-color: #1a1a3a;");
        scroll.setPrefHeight(520);

        dialogPane.setContent(scroll);
        dialogPane.getButtonTypes().add(ButtonType.CLOSE);

        contentBox.getChildren().forEach(node -> {
            if (node instanceof Label lbl) {
                lbl.setStyle(lbl.getStyle() + "-fx-text-fill: #e0e0f0;");
            }
        });

        javafx.scene.Node closeBtn = dialogPane.lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setStyle(
                    "-fx-background-color: linear-gradient(to right, #4facfe, #00f2fe); -fx-text-fill: white; -fx-font-weight: bold;");
        }

        dialog.showAndWait();
    }

    private void startGameScene(boolean networked, boolean host, boolean horizontal, boolean dualBlockMode) {
        if (discovery != null) {
            discovery.stopBroadcasting();
            discovery.stopListening();
        }
        seda_project.control_alt_defeat.gamebox.tetris.model.Piece.PieceShape.CUSTOM_SHAPES.clear();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/TetrisBoard.fxml"));
            Parent root = loader.load();
            TetrisBoardController controller = loader.getController();

            controller.setHorizontal(horizontal);
            controller.setDualBlockMode(dualBlockMode);

            if (networked) {
                controller.setNetworkSettings(networked, host, net, playerName, remoteName);
            } else {
                String p1 = (playerNameField != null && playerNameField.getText() != null
                        && !playerNameField.getText().trim().isEmpty()) ? playerNameField.getText() : "Player 1";
                String p2 = (player2NameField != null && player2NameField.getText() != null
                        && !player2NameField.getText().trim().isEmpty()) ? player2NameField.getText() : "Player 2";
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