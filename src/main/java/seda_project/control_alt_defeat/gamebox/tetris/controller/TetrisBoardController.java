package seda_project.control_alt_defeat.gamebox.tetris.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import seda_project.control_alt_defeat.gamebox.tetris.model.*;

public class TetrisBoardController {
    public static double GAME_SPEED_MULTIPLIER = 1.0;

    @FXML
    private Canvas p1Canvas;
    @FXML
    private Canvas p2Canvas;
    @FXML
    private Label p1NameLabel;
    @FXML
    private Label p2NameLabel;
    @FXML
    private Label p1ScoreLabel;
    @FXML
    private Label p2ScoreLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private javafx.scene.layout.HBox mainContainer;
    @FXML
    private javafx.scene.layout.VBox boardsContainer;
    @FXML
    private javafx.scene.layout.HBox p1Box;
    @FXML
    private javafx.scene.layout.HBox p2Box;

    private TetrisGame p1Game;
    private TetrisGame p2Game;
    private AnimationTimer timer;
    private long lastUpdateP1 = 0;
    private long lastUpdateP2 = 0;

    private final int TILE_SIZE = 15;

    private boolean isNetworked = false;
    private boolean isHost = false;
    private seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkManager net;
    private String localName = "Player 1";
    private String remoteName = "Player 2";

    private boolean isHorizontal = false;
    private boolean isDualBlockMode = false;

    public void setHorizontal(boolean horizontal) {
        this.isHorizontal = horizontal;
        if (horizontal && boardsContainer != null && mainContainer != null) {
            javafx.scene.layout.HBox horizontalBoardsContainer = new javafx.scene.layout.HBox(20);
            horizontalBoardsContainer.setAlignment(javafx.geometry.Pos.CENTER);
            
            javafx.scene.layout.VBox newP2Box = new javafx.scene.layout.VBox(20);
            newP2Box.setAlignment(javafx.geometry.Pos.CENTER);
            newP2Box.getChildren().addAll(p2Box.getChildren());
            p2NameLabel.setStyle("-fx-alignment: center;");
            p2ScoreLabel.setStyle("-fx-alignment: center;");
            
            javafx.scene.layout.VBox newP1Box = new javafx.scene.layout.VBox(20);
            newP1Box.setAlignment(javafx.geometry.Pos.CENTER);
            newP1Box.getChildren().addAll(p1Box.getChildren());
            p1NameLabel.setStyle("-fx-alignment: center;");
            p1ScoreLabel.setStyle("-fx-alignment: center;");
            
            horizontalBoardsContainer.getChildren().addAll(newP2Box, newP1Box);
            
            int index = mainContainer.getChildren().indexOf(boardsContainer);
            if (index != -1) {
                mainContainer.getChildren().set(index, horizontalBoardsContainer);
            }
        }
    }

    public void setDualBlockMode(boolean dualBlockMode) {
        this.isDualBlockMode = dualBlockMode;
        p1Game.dualBlockMode = dualBlockMode;
        p2Game.dualBlockMode = dualBlockMode;
        if (dualBlockMode) {

            p1Game.currentPiece = null;
            p1Game.currentPiece2 = null;
            p1Game.spawnPiece();
            p2Game.currentPiece = null;
            p2Game.currentPiece2 = null;
            p2Game.spawnPiece();
        }
    }

    private String getP1Name() {
        if (!isNetworked)
            return localName;
        return isHost ? localName : remoteName;
    }

    private String getP2Name() {
        if (!isNetworked)
            return remoteName;
        return isHost ? remoteName : localName;
    }

    public void setNetworkSettings(boolean networked, boolean host,
            seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkManager netManager, String local,
            String remote) {
        this.isNetworked = networked;
        this.isHost = host;
        this.net = netManager;
        this.localName = (local != null && !local.trim().isEmpty()) ? local : "Player 1";
        this.remoteName = (remote != null && !remote.trim().isEmpty()) ? remote : "Player 2";

        if (isNetworked) {
            if (isHost) {
                if (p1NameLabel != null)
                    p1NameLabel.setText(this.localName);
                if (p2NameLabel != null)
                    p2NameLabel.setText(this.remoteName);
            } else {
                if (p1NameLabel != null)
                    p1NameLabel.setText(this.remoteName);
                if (p2NameLabel != null)
                    p2NameLabel.setText(this.localName);
            }

            net.onDisconnect = (msg) -> {
                javafx.application.Platform.runLater(() -> {
                    if (timer != null)
                        timer.stop();
                    statusLabel.setText("Network Error: " + msg);
                    javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                            javafx.scene.control.Alert.AlertType.INFORMATION);
                    alert.setTitle("Connection Lost");
                    alert.setHeaderText(null);
                    alert.setContentText("The LAN connection is lost go back to Main Menu");
                    alert.showAndWait();
                    onMainMenuClick();
                });
            };

            if (isHost) {
                net.onMessageReceived = (msg) -> {
                    if (msg instanceof seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage actionMsg) {
                        applyActionToP2(actionMsg.action);
                    }
                };
            } else {
                net.onMessageReceived = (msg) -> {
                    if (msg instanceof seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage syncMsg) {
                        applySyncMessage(syncMsg);
                    }
                };
            }
        } else {
            if (p1NameLabel != null)
                p1NameLabel.setText(this.localName + " (W/A/S/D)");
            if (p2NameLabel != null)
                p2NameLabel.setText(this.remoteName + " (Arrows)");
        }
    }

    public void initialize() {
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();
        p1Game.setOpponent(p2Game);
        p2Game.setOpponent(p1Game);

        p1Game.onStateChanged = () -> {
            checkSwaps();
            checkGameOver();
            processStatusMessages();
            if (isNetworked && isHost)
                broadcastState();
            draw();
        };

        p2Game.onStateChanged = () -> {
            checkSwaps();
            checkGameOver();
            processStatusMessages();
            if (isNetworked && isHost)
                broadcastState();
            draw();
        };

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (isNetworked && !isHost)
                    return;

                long curTime = System.currentTimeMillis();

                // Compute Player 1 update delay
                long p1ProgressDelay = Math.max(100_000_000L, 500_000_000L - (p1Game.linesClearedTotal * 15_000_000L));
                long p1Delay = (long) (p1ProgressDelay / GAME_SPEED_MULTIPLIER);
                if (p1Game.slowDownSelfUntil > curTime)
                    p1Delay *= 2;
                if (p1Game.speedUpOpponentUntil > curTime)
                    p1Delay /= 2;

                // Compute Player 2 update delay
                long p2ProgressDelay = Math.max(100_000_000L, 500_000_000L - (p2Game.linesClearedTotal * 15_000_000L));
                long p2Delay = (long) (p2ProgressDelay / GAME_SPEED_MULTIPLIER);
                if (p2Game.slowDownSelfUntil > curTime)
                    p2Delay *= 2;
                if (p2Game.speedUpOpponentUntil > curTime)
                    p2Delay /= 2;

                boolean updated = false;
                if (now - lastUpdateP1 >= p1Delay) {
                    p1Game.update();
                    lastUpdateP1 = now;
                    updated = true;
                }
                if (now - lastUpdateP2 >= p2Delay) {
                    p2Game.update();
                    lastUpdateP2 = now;
                    updated = true;
                }

                if (updated) {
                    checkSwaps();
                    checkGameOver();
                    processStatusMessages();
                    if (isNetworked && isHost)
                        broadcastState();
                    draw();
                }
            }
        };
    }

    public void startGame() {
        p1Canvas.getScene().setOnKeyPressed(this::handleKeyPress);
        p1Canvas.setFocusTraversable(true);
        p1Canvas.requestFocus();
        timer.start();
        draw();
    }

    private void handleKeyPress(KeyEvent event) {
        if (!isNetworked) {
            switch (event.getCode()) {
                case W -> {
                    if (p1Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                        p1Game.rotateWithDelay(1000);
                    } else {
                        p1Game.rotate();
                    }
                }
                case A -> p1Game.moveLeft();
                case D -> p1Game.moveRight();
                case S -> p1Game.drop();

                case UP -> {
                    if (p2Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                        p2Game.rotateWithDelay(1000);
                    } else {
                        p2Game.rotate();
                    }
                }
                case LEFT -> p2Game.moveLeft();
                case RIGHT -> p2Game.moveRight();
                case DOWN -> p2Game.drop();
                default -> {
                }
            }
            checkSwaps();
            checkGameOver();
            processStatusMessages();
            draw();
        } else {
            if (isHost) {
                switch (event.getCode()) {
                    case W -> {
                        if (p1Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                            p1Game.rotateWithDelay(1000);
                        } else {
                            p1Game.rotate();
                        }
                    }
                    case A -> p1Game.moveLeft();
                    case D -> p1Game.moveRight();
                    case S -> p1Game.drop();

                    case UP -> {
                        if (p1Game.dualBlockMode) {
                            if (p1Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                                p1Game.rotateWithDelay2(1000);
                            } else {
                                p1Game.rotate2();
                            }
                        }
                    }
                    case LEFT -> { if (p1Game.dualBlockMode) p1Game.moveLeft2(); }
                    case RIGHT -> { if (p1Game.dualBlockMode) p1Game.moveRight2(); }
                    case DOWN -> { if (p1Game.dualBlockMode) p1Game.drop2(); }
                    default -> {}
                }
                checkSwaps();
                checkGameOver();
                processStatusMessages();
                broadcastState();
                draw();
            } else {
                seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action action = null;
                switch (event.getCode()) {
                    case W -> { if (p2Game.dualBlockMode) action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.ROTATE; }
                    case A -> { if (p2Game.dualBlockMode) action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.LEFT; }
                    case D -> { if (p2Game.dualBlockMode) action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.RIGHT; }
                    case S -> { if (p2Game.dualBlockMode) action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.DROP; }
                    case UP -> action = p2Game.dualBlockMode ? seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.ROTATE2 : seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.ROTATE;
                    case LEFT -> action = p2Game.dualBlockMode ? seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.LEFT2 : seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.LEFT;
                    case RIGHT -> action = p2Game.dualBlockMode ? seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.RIGHT2 : seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.RIGHT;
                    case DOWN -> action = p2Game.dualBlockMode ? seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.DROP2 : seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.DROP;
                    default -> {}
                }
                if (action != null)
                    net.send(
                            new seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage(
                                    action));
            }
        }
    }

    private void processStatusMessages() {
        String msg = null;

        if (p1Game.lastStatusMessage != null) {
            msg = buildStatusMessage(p1Game.lastStatusMessage, getP1Name(), getP2Name());
            p1Game.lastStatusMessage = null;
        }
        if (p2Game.lastStatusMessage != null) {
            String p2msg = buildStatusMessage(p2Game.lastStatusMessage, getP2Name(), getP1Name());
            p2Game.lastStatusMessage = null;
            if (p2msg != null)
                msg = p2msg;
        }

        if (msg != null) {
            showStatusMessage(msg);
        }
    }

    private String buildStatusMessage(String key, String actor, String target) {
        return switch (key) {
            case "SLOW_DOWN_PLAYER" -> actor + "'s speed was slowed!";
            case "SLOW_DOWN_OPPONENT" -> target + "'s speed was slowed!";
            case "SPEED_UP_OPPONENT" -> target + "'s speed was increased!";
            case "DELAY_PLAYER_ROTATION" -> actor + "'s rotation was delayed!";
            case "DELAY_OPPONENT_ROTATION" -> target + "'s rotation was delayed!";
            case "PORTAL" -> actor + "'s block was sent through the portal!";
            case "TELEPORTER", "TELEPORTER_RECEIVED" ->
                "Teleporter: " + getP1Name() + " & " + getP2Name() + "'s blocks swapped!";
            default -> null;
        };
    }

    private void showStatusMessage(String message) {
        javafx.application.Platform.runLater(() -> {
            statusLabel.setText(message);
        });
    }


    private boolean p1GameOverReported = false;
    private boolean p2GameOverReported = false;

    private void checkGameOver() {
        if (p1Game.gameOver && p2Game.gameOver) {
            if (p1Game.score > p2Game.score) {
                statusLabel.setText(getP1Name() + " Wins!");
            } else if (p2Game.score > p1Game.score) {
                statusLabel.setText(getP2Name() + " Wins!");
            } else {
                statusLabel.setText("Draw!");
            }
            timer.stop();
            Piece.PieceShape.CUSTOM_SHAPES.clear();
        } else if (p1Game.gameOver && !p1GameOverReported) {
            p2Game.setOpponentGameOver(true);
            statusLabel.setText(getP1Name() + " Game Over - " + getP2Name() + " continues");
            p1GameOverReported = true;
        } else if (p2Game.gameOver && !p2GameOverReported) {
            p1Game.setOpponentGameOver(true);
            statusLabel.setText(getP2Name() + " Game Over - " + getP1Name() + " continues");
            p2GameOverReported = true;
        }
    }

    private void checkSwaps() {
        if (p1Game.swapTriggered || p2Game.swapTriggered) {
            p1Game.swapTriggered = false;
            p2Game.swapTriggered = false;

            if (p1Game.gameOver || p2Game.gameOver)
                return;

            TetrisGame temp = p1Game;
            p1Game = p2Game;
            p2Game = temp;

            p1Game.setOpponent(p2Game);
            p2Game.setOpponent(p1Game);

            p1Game.onStateChanged = () -> {
                checkSwaps();
                checkGameOver();
                processStatusMessages();
                if (isNetworked && isHost)
                    broadcastState();
                draw();
            };
            p2Game.onStateChanged = () -> {
                checkSwaps();
                checkGameOver();
                processStatusMessages();
                if (isNetworked && isHost)
                    broadcastState();
                draw();
            };

            int tempScore = p1Game.score;
            p1Game.score = p2Game.score;
            p2Game.score = tempScore;

            int tempLines = p1Game.linesClearedTotal;
            p1Game.linesClearedTotal = p2Game.linesClearedTotal;
            p2Game.linesClearedTotal = tempLines;

            showStatusMessage("Boards Swapped!");
        }
    }

    // ─── Rendering ───────────────────────────────────────────────────────────────

    private void draw() {
        drawGame(p1Game, p1Canvas.getGraphicsContext2D(), false);
        drawGame(p2Game, p2Canvas.getGraphicsContext2D(), true);
        javafx.application.Platform.runLater(() -> {
            if (p1ScoreLabel != null)
                p1ScoreLabel.setText("Score: " + p1Game.score);
            if (p2ScoreLabel != null)
                p2ScoreLabel.setText("Score: " + p2Game.score);
        });
    }

    private void drawGame(TetrisGame game, GraphicsContext gc, boolean inverted) {
        if (isHorizontal) {
            drawGameHorizontal(game, gc, inverted);
        } else {
            drawGameVertical(game, gc, inverted);
        }
    }

    private void drawGameVertical(TetrisGame game, GraphicsContext gc, boolean inverted) {
        gc.getCanvas().setWidth(Board.WIDTH * TILE_SIZE);
        gc.getCanvas().setHeight(game.board.height * TILE_SIZE);
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, game.board.height * TILE_SIZE);

        Color[][] grid = game.board.getGrid();
        for (int y = 0; y < game.board.height; y++) {
            for (int x = 0; x < Board.WIDTH; x++) {
                if (grid[y][x] != null) {
                    drawTileVertical(gc, x, y, grid[y][x], inverted, game.board.height);
                }
            }
        }

        if (game.currentPiece != null && !game.gameOver) {
            for (Piece.Point p : game.currentPiece.blocks) {
                int px = game.currentPiece.x + p.x();
                int py = game.currentPiece.y + p.y();
                if (py >= 0 && py < game.board.height) {
                    drawTileVertical(gc, px, py, game.currentPiece.shapeData.color, inverted, game.board.height);
                    if (game.currentPiece.specialType != Piece.SpecialType.NORMAL) {
                        drawSpecialTextVertical(gc, px, py, game.currentPiece.specialType, inverted, game.board.height);
                    }
                }
            }
        }

        if (game.dualBlockMode && game.currentPiece2 != null && !game.gameOver) {
            for (Piece.Point p : game.currentPiece2.blocks) {
                int px = game.currentPiece2.x + p.x();
                int py = game.currentPiece2.y + p.y();
                if (py >= 0 && py < game.board.height) {
                    drawTileVertical(gc, px, py, game.currentPiece2.shapeData.color, inverted, game.board.height);
                    if (game.currentPiece2.specialType != Piece.SpecialType.NORMAL) {
                        drawSpecialTextVertical(gc, px, py, game.currentPiece2.specialType, inverted, game.board.height);
                    }
                }
            }
        }

        drawPowerUpsVertical(game, gc, inverted);

        if (game.gameOver) {
            gc.setFill(Color.color(1, 0, 0, 0.5));
            gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, game.board.height * TILE_SIZE);
        }
    }

    private void drawGameHorizontal(TetrisGame game, GraphicsContext gc, boolean inverted) {
        // Canvas: wide = board.height tiles, tall = Board.WIDTH tiles
        double canvasW = game.board.height * TILE_SIZE;
        double canvasH = Board.WIDTH * TILE_SIZE;
        gc.getCanvas().setWidth(canvasW);
        gc.getCanvas().setHeight(canvasH);
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvasW, canvasH);

        Color[][] grid = game.board.getGrid();
        for (int modelY = 0; modelY < game.board.height; modelY++) {
            for (int modelX = 0; modelX < Board.WIDTH; modelX++) {
                if (grid[modelY][modelX] != null) {
                    drawTileHorizontal(gc, modelX, modelY, grid[modelY][modelX], inverted, game.board.height);
                }
            }
        }

        if (game.currentPiece != null && !game.gameOver) {
            for (Piece.Point p : game.currentPiece.blocks) {
                int modelX = game.currentPiece.x + p.x();
                int modelY = game.currentPiece.y + p.y();
                if (modelY >= 0 && modelY < game.board.height && modelX >= 0 && modelX < Board.WIDTH) {
                    drawTileHorizontal(gc, modelX, modelY, game.currentPiece.shapeData.color, inverted, game.board.height);
                    if (game.currentPiece.specialType != Piece.SpecialType.NORMAL) {
                        drawSpecialTextHorizontal(gc, modelX, modelY, game.currentPiece.specialType, inverted, game.board.height);
                    }
                }
            }
        }

        if (game.dualBlockMode && game.currentPiece2 != null && !game.gameOver) {
            for (Piece.Point p : game.currentPiece2.blocks) {
                int modelX = game.currentPiece2.x + p.x();
                int modelY = game.currentPiece2.y + p.y();
                if (modelY >= 0 && modelY < game.board.height && modelX >= 0 && modelX < Board.WIDTH) {
                    drawTileHorizontal(gc, modelX, modelY, game.currentPiece2.shapeData.color, inverted, game.board.height);
                    if (game.currentPiece2.specialType != Piece.SpecialType.NORMAL) {
                        drawSpecialTextHorizontal(gc, modelX, modelY, game.currentPiece2.specialType, inverted, game.board.height);
                    }
                }
            }
        }

        drawPowerUpsHorizontal(game, gc, inverted);

        if (game.gameOver) {
            gc.setFill(Color.color(1, 0, 0, 0.5));
            gc.fillRect(0, 0, canvasW, canvasH);
        }
    }

    private void drawTileHorizontal(GraphicsContext gc, int modelX, int modelY, Color color, boolean inverted,
            int boardHeight) {
        int screenCol;
        int screenRow;
        if (inverted) {
            screenCol = boardHeight - 1 - modelY;
            screenRow = Board.WIDTH - 1 - modelX;
        } else {
            screenCol = modelY;
            screenRow = modelX;
        }
        gc.setFill(color);
        gc.fillRect(screenCol * TILE_SIZE, screenRow * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        gc.setStroke(Color.WHITE);
        gc.strokeRect(screenCol * TILE_SIZE, screenRow * TILE_SIZE, TILE_SIZE, TILE_SIZE);
    }

    private void drawPowerUpsVertical(TetrisGame game, GraphicsContext gc, boolean inverted) {
        if (game.activePowerUps == null)
            return;
        for (PowerUp pu : game.activePowerUps) {
            Color[] colors = getPowerUpColors(pu.getType());
            drawTileVertical(gc, pu.getX(), pu.getY(), colors[0], inverted, game.board.height);
            int drawY = inverted ? (game.board.height - 1 - pu.getY()) : pu.getY();
            gc.setFill(colors[1]);
            gc.fillRect(pu.getX() * TILE_SIZE + 4, drawY * TILE_SIZE + 4, TILE_SIZE - 8, TILE_SIZE - 8);
        }
    }

    private void drawPowerUpsHorizontal(TetrisGame game, GraphicsContext gc, boolean inverted) {
        if (game.activePowerUps == null)
            return;
        for (PowerUp pu : game.activePowerUps) {
            Color[] colors = getPowerUpColors(pu.getType());
            drawTileHorizontal(gc, pu.getX(), pu.getY(), colors[0], inverted, game.board.height);
            // Inner highlight
            int screenCol = inverted ? (game.board.height - 1 - pu.getY()) : pu.getY();
            int screenRow = inverted ? (Board.WIDTH - 1 - pu.getX()) : pu.getX();
            gc.setFill(colors[1]);
            gc.fillRect(screenCol * TILE_SIZE + 4, screenRow * TILE_SIZE + 4, TILE_SIZE - 8, TILE_SIZE - 8);
        }
    }

    private Color[] getPowerUpColors(PowerUp.Type type) {
        return switch (type) {
            case SWAP -> new Color[] { Color.MAGENTA, Color.WHITE };
            case SPEED_UP_OPPONENT -> new Color[] { Color.RED, Color.ORANGE };
            case SLOW_DOWN_PLAYER -> new Color[] { Color.GREEN, Color.CYAN };
            case DELAY_OPPONENT_ROTATION -> new Color[] { Color.PURPLE, Color.YELLOW };
            case DELAY_PLAYER_ROTATION -> new Color[] { Color.YELLOW, Color.PURPLE };
            case SLOW_DOWN_OPPONENT -> new Color[] { Color.BLUE, Color.CYAN };
            case PORTAL -> new Color[] { Color.web("#FF6600"), Color.web("#FFD700") };
            case TELEPORTER -> new Color[] { Color.web("#00CED1"), Color.web("#7FFFD4") };
        };
    }

    private void drawTileVertical(GraphicsContext gc, int x, int y, Color color, boolean inverted, int boardHeight) {
        int drawY = inverted ? (boardHeight - 1 - y) : y;
        gc.setFill(color);
        gc.fillRect(x * TILE_SIZE, drawY * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        gc.setStroke(Color.WHITE);
        gc.strokeRect(x * TILE_SIZE, drawY * TILE_SIZE, TILE_SIZE, TILE_SIZE);
    }

    private void drawSpecialTextVertical(GraphicsContext gc, int x, int y, Piece.SpecialType specialType, boolean inverted, int boardHeight) {
        int drawY = inverted ? (boardHeight - 1 - y) : y;
        gc.setFill(Color.WHITE);
        String text = specialType == Piece.SpecialType.BOMB ? "B" : "↓";
        gc.fillText(text, x * TILE_SIZE + 6, drawY * TILE_SIZE + 16);
    }

    private void drawSpecialTextHorizontal(GraphicsContext gc, int modelX, int modelY, Piece.SpecialType specialType, boolean inverted, int boardHeight) {
        int screenCol;
        int screenRow;
        if (inverted) {
            screenCol = boardHeight - 1 - modelY;
            screenRow = Board.WIDTH - 1 - modelX;
        } else {
            screenCol = modelY;
            screenRow = modelX;
        }
        gc.setFill(Color.WHITE);
        String text = specialType == Piece.SpecialType.BOMB ? "B" : (inverted ? "←" : "→");
        gc.fillText(text, screenCol * TILE_SIZE + 6, screenRow * TILE_SIZE + 16);
    }

    // ─── Buttons ─────────────────────────────────────────────────────────────────

    @FXML
    public void onRestartClick() {
        if (isNetworked && !isHost)
            return;
        p1GameOverReported = false;
        p2GameOverReported = false;
        Piece.PieceShape.CUSTOM_SHAPES.clear();
        p1Game = new TetrisGame(this.isDualBlockMode);
        p2Game = new TetrisGame(this.isDualBlockMode);
        p1Game.setOpponent(p2Game);
        p2Game.setOpponent(p1Game);

        p1Game.onStateChanged = () -> {
            checkSwaps();
            checkGameOver();
            processStatusMessages();
            if (isNetworked && isHost)
                broadcastState();
            draw();
        };
        p2Game.onStateChanged = () -> {
            checkSwaps();
            checkGameOver();
            processStatusMessages();
            if (isNetworked && isHost)
                broadcastState();
            draw();
        };

        statusLabel.setText("Tetris Masters");
        p1Canvas.requestFocus();
        lastUpdateP1 = 0;
        lastUpdateP2 = 0;
        timer.start();
        draw();
    }

    @FXML
    public void onMainMenuClick() {
        if (timer != null)
            timer.stop();
        if (net != null)
            net.close();
        Piece.PieceShape.CUSTOM_SHAPES.clear();
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            javafx.scene.Parent root = loader.load();
            p1Canvas.getScene().setRoot(root);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onDesignBlockClick() {
        if (isNetworked && !isHost) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.INFORMATION);
            alert.setTitle("Custom Block Designer");
            alert.setHeaderText(null);
            alert.setContentText("Only host can create custom block.");
            alert.showAndWait();
            p1Canvas.requestFocus();
            return;
        }
        javafx.scene.control.Dialog<Piece.PieceShape> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Custom Block Designer");
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        javafx.scene.control.ToggleButton[][] buttons = new javafx.scene.control.ToggleButton[4][4];
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                buttons[y][x] = new javafx.scene.control.ToggleButton();
                buttons[y][x].setPrefSize(40, 40);
                grid.add(buttons[y][x], x, y);
            }
        }
        javafx.scene.control.ColorPicker colorPicker = new javafx.scene.control.ColorPicker(Color.WHITE);
        javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10, grid, colorPicker);
        dialog.getDialogPane().setContent(vbox);
        dialog.getDialogPane().getButtonTypes().addAll(javafx.scene.control.ButtonType.OK,
                javafx.scene.control.ButtonType.CANCEL);

        javafx.scene.Node okButton = dialog.getDialogPane().lookupButton(javafx.scene.control.ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            java.util.List<Piece.Point> pts = new java.util.ArrayList<>();
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    if (buttons[y][x].isSelected())
                        pts.add(new Piece.Point(x - 1, y - 1));
                }
            }
            if (pts.isEmpty()) {
                event.consume();
                return;
            }

            java.util.Set<Piece.Point> allPts = new java.util.HashSet<>(pts);
            java.util.Set<Piece.Point> visited = new java.util.HashSet<>();
            java.util.Queue<Piece.Point> queue = new java.util.LinkedList<>();
            queue.add(pts.get(0));
            visited.add(pts.get(0));
            while (!queue.isEmpty()) {
                Piece.Point p = queue.poll();
                Piece.Point[] neighbors = {
                        new Piece.Point(p.x() - 1, p.y()), new Piece.Point(p.x() + 1, p.y()),
                        new Piece.Point(p.x(), p.y() - 1), new Piece.Point(p.x(), p.y() + 1)
                };
                for (Piece.Point n : neighbors) {
                    if (allPts.contains(n) && !visited.contains(n)) {
                        visited.add(n);
                        queue.add(n);
                    }
                }
            }
            if (visited.size() != allPts.size()) {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Invalid Shape");
                alert.setHeaderText(null);
                alert.setContentText("Blocks must be connected!");
                alert.showAndWait();
                event.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn == javafx.scene.control.ButtonType.OK) {
                java.util.List<Piece.Point> pts = new java.util.ArrayList<>();
                for (int y = 0; y < 4; y++) {
                    for (int x = 0; x < 4; x++) {
                        if (buttons[y][x].isSelected())
                            pts.add(new Piece.Point(x - 1, y - 1));
                    }
                }
                return new Piece.PieceShape(pts.toArray(new Piece.Point[0]), colorPicker.getValue(), true);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(shape -> Piece.PieceShape.CUSTOM_SHAPES.add(shape));
        p1Canvas.requestFocus();
    }

    private void applyActionToP2(
            seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action action) {
        switch (action) {
            case ROTATE -> {
                if (p2Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                    p2Game.rotateWithDelay(1000);
                } else {
                    p2Game.rotate();
                }
            }
            case LEFT -> p2Game.moveLeft();
            case RIGHT -> p2Game.moveRight();
            case DROP -> p2Game.drop();

            case ROTATE2 -> {
                if (p2Game.dualBlockMode) {
                    if (p2Game.delaySelfRotationUntil > System.currentTimeMillis()) {
                        p2Game.rotateWithDelay2(1000);
                    } else {
                        p2Game.rotate2();
                    }
                }
            }
            case LEFT2 -> { if (p2Game.dualBlockMode) p2Game.moveLeft2(); }
            case RIGHT2 -> { if (p2Game.dualBlockMode) p2Game.moveRight2(); }
            case DROP2 -> { if (p2Game.dualBlockMode) p2Game.drop2(); }
        }
        checkSwaps();
        checkGameOver();
        processStatusMessages();
        broadcastState();
        draw();
    }

    private void broadcastState() {
        seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage msg = new seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage();
        msg.p1Grid = serializeGrid(p1Game.board);
        msg.p2Grid = serializeGrid(p2Game.board);
        msg.p1Score = p1Game.score;
        msg.p2Score = p2Game.score;
        msg.p1GameOver = p1Game.gameOver;
        msg.p2GameOver = p2Game.gameOver;
        if (p1Game.currentPiece != null) {
            msg.p1Px = p1Game.currentPiece.x;
            msg.p1Py = p1Game.currentPiece.y;
            msg.p1Blocks = serializeBlocks(p1Game.currentPiece.blocks);
            msg.p1Color = p1Game.currentPiece.shapeData.color.toString();
            msg.p1SpecialType = p1Game.currentPiece.specialType.name();
        }
        if (p1Game.currentPiece2 != null) {
            msg.p1Px2 = p1Game.currentPiece2.x;
            msg.p1Py2 = p1Game.currentPiece2.y;
            msg.p1Blocks2 = serializeBlocks(p1Game.currentPiece2.blocks);
            msg.p1Color2 = p1Game.currentPiece2.shapeData.color.toString();
            msg.p1SpecialType2 = p1Game.currentPiece2.specialType.name();
        }
        if (p2Game.currentPiece != null) {
            msg.p2Px = p2Game.currentPiece.x;
            msg.p2Py = p2Game.currentPiece.y;
            msg.p2Blocks = serializeBlocks(p2Game.currentPiece.blocks);
            msg.p2Color = p2Game.currentPiece.shapeData.color.toString();
            msg.p2SpecialType = p2Game.currentPiece.specialType.name();
        }
        if (p2Game.currentPiece2 != null) {
            msg.p2Px2 = p2Game.currentPiece2.x;
            msg.p2Py2 = p2Game.currentPiece2.y;
            msg.p2Blocks2 = serializeBlocks(p2Game.currentPiece2.blocks);
            msg.p2Color2 = p2Game.currentPiece2.shapeData.color.toString();
            msg.p2SpecialType2 = p2Game.currentPiece2.specialType.name();
        }
        msg.p1PowerUpXs = serializePowerUpXs(p1Game.activePowerUps);
        msg.p1PowerUpYs = serializePowerUpYs(p1Game.activePowerUps);
        msg.p1PowerUpTypes = serializePowerUpTypes(p1Game.activePowerUps);
        msg.p2PowerUpXs = serializePowerUpXs(p2Game.activePowerUps);
        msg.p2PowerUpYs = serializePowerUpYs(p2Game.activePowerUps);
        msg.p2PowerUpTypes = serializePowerUpTypes(p2Game.activePowerUps);
        msg.statusText = statusLabel.getText();
        net.send(msg);
    }

    private int[] serializePowerUpXs(java.util.List<PowerUp> list) {
        if (list == null)
            return new int[0];
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++)
            arr[i] = list.get(i).getX();
        return arr;
    }

    private int[] serializePowerUpYs(java.util.List<PowerUp> list) {
        if (list == null)
            return new int[0];
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++)
            arr[i] = list.get(i).getY();
        return arr;
    }

    private int[] serializePowerUpTypes(java.util.List<PowerUp> list) {
        if (list == null)
            return new int[0];
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++)
            arr[i] = list.get(i).getType().ordinal();
        return arr;
    }

    private String[][] serializeGrid(Board board) {
        Color[][] grid = board.getGrid();
        String[][] sGrid = new String[board.height][Board.WIDTH];
        for (int y = 0; y < board.height; y++) {
            for (int x = 0; x < Board.WIDTH; x++) {
                if (grid[y][x] != null)
                    sGrid[y][x] = grid[y][x].toString();
            }
        }
        return sGrid;
    }

    private int[] serializeBlocks(Piece.Point[] blocks) {
        int[] arr = new int[blocks.length * 2];
        for (int i = 0; i < blocks.length; i++) {
            arr[i * 2] = blocks[i].x();
            arr[i * 2 + 1] = blocks[i].y();
        }
        return arr;
    }

    private void applySyncMessage(
            seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage msg) {
        parseGrid(msg.p1Grid, p1Game.board);
        parseGrid(msg.p2Grid, p2Game.board);
        p1Game.score = msg.p1Score;
        p2Game.score = msg.p2Score;
        p1Game.gameOver = msg.p1GameOver;
        p2Game.gameOver = msg.p2GameOver;
        if (msg.p1Blocks != null) {
            p1Game.currentPiece = createDummyPiece(msg.p1Px, msg.p1Py, msg.p1Blocks, msg.p1Color);
            p1Game.currentPiece.specialType = Piece.SpecialType.valueOf(msg.p1SpecialType);
        } else {
            p1Game.currentPiece = null;
        }
        if (msg.p1Blocks2 != null) {
            p1Game.currentPiece2 = createDummyPiece(msg.p1Px2, msg.p1Py2, msg.p1Blocks2, msg.p1Color2);
            p1Game.currentPiece2.specialType = Piece.SpecialType.valueOf(msg.p1SpecialType2);
        } else {
            p1Game.currentPiece2 = null;
        }
        if (msg.p2Blocks != null) {
            p2Game.currentPiece = createDummyPiece(msg.p2Px, msg.p2Py, msg.p2Blocks, msg.p2Color);
            p2Game.currentPiece.specialType = Piece.SpecialType.valueOf(msg.p2SpecialType);
        } else {
            p2Game.currentPiece = null;
        }
        if (msg.p2Blocks2 != null) {
            p2Game.currentPiece2 = createDummyPiece(msg.p2Px2, msg.p2Py2, msg.p2Blocks2, msg.p2Color2);
            p2Game.currentPiece2.specialType = Piece.SpecialType.valueOf(msg.p2SpecialType2);
        } else {
            p2Game.currentPiece2 = null;
        }
        p1Game.activePowerUps = parsePowerUps(msg.p1PowerUpXs, msg.p1PowerUpYs, msg.p1PowerUpTypes);
        p2Game.activePowerUps = parsePowerUps(msg.p2PowerUpXs, msg.p2PowerUpYs, msg.p2PowerUpTypes);
        if (msg.statusText != null && !msg.statusText.isBlank()) {
            statusLabel.setText(msg.statusText);
        }
        draw();
    }

    private java.util.List<PowerUp> parsePowerUps(int[] xs, int[] ys, int[] types) {
        java.util.List<PowerUp> list = new java.util.ArrayList<>();
        if (xs == null || ys == null || types == null)
            return list;
        for (int i = 0; i < xs.length; i++) {
            PowerUp.Type type = PowerUp.Type.values()[types[i]];
            list.add(new PowerUp(type, xs[i], ys[i]));
        }
        return list;
    }

    private void parseGrid(String[][] gridStrings, Board board) {
        if (gridStrings != null) {
            board.height = gridStrings.length;
            Color[][] grid = board.getGrid();
            for (int y = 0; y < Board.MAX_HEIGHT; y++) {
                for (int x = 0; x < Board.WIDTH; x++)
                    grid[y][x] = null;
            }
            for (int y = 0; y < gridStrings.length; y++) {
                for (int x = 0; x < gridStrings[y].length; x++) {
                    grid[y][x] = gridStrings[y][x] != null ? Color.valueOf(gridStrings[y][x]) : null;
                }
            }
        }
    }

    private Piece createDummyPiece(int px, int py, int[] blocks, String colorStr) {
        Piece.Point[] pts = new Piece.Point[blocks.length / 2];
        for (int i = 0; i < pts.length; i++)
            pts[i] = new Piece.Point(blocks[i * 2], blocks[i * 2 + 1]);
        Piece.PieceShape shape = new Piece.PieceShape(pts, Color.valueOf(colorStr), false);
        Piece piece = new Piece(shape);
        piece.x = px;
        piece.y = py;
        return piece;
    }
}