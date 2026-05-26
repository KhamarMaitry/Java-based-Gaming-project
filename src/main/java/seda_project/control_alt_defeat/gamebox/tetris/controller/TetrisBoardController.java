package seda_project.control_alt_defeat.gamebox.tetris.controller;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import seda_project.control_alt_defeat.gamebox.tetris.model.Board;
import seda_project.control_alt_defeat.gamebox.tetris.model.Piece;
import seda_project.control_alt_defeat.gamebox.tetris.model.TetrisGame;

public class TetrisBoardController {
    @FXML private Canvas p1Canvas;
    @FXML private Canvas p2Canvas;
    @FXML private Label p1NameLabel;
    @FXML private Label p2NameLabel;
    @FXML private Label p1ScoreLabel;
    @FXML private Label p2ScoreLabel;
    @FXML private Label statusLabel;

    private TetrisGame p1Game;
    private TetrisGame p2Game;
    private AnimationTimer timer;
    private long lastUpdate = 0;

    private final int TILE_SIZE = 15;

    private boolean isNetworked = false;
    private boolean isHost = false;
    private seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkManager net;
    private String localName = "Player 1";
    private String remoteName = "Player 2";

    private String getP1Name() {
        if (!isNetworked) return localName;
        return isHost ? localName : remoteName;
    }

    private String getP2Name() {
        if (!isNetworked) return remoteName;
        return isHost ? remoteName : localName;
    }

    public void setNetworkSettings(boolean networked, boolean host, seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkManager netManager, String local, String remote) {
        this.isNetworked = networked;
        this.isHost = host;
        this.net = netManager;
        this.localName = (local != null && !local.trim().isEmpty()) ? local : "Player 1";
        this.remoteName = (remote != null && !remote.trim().isEmpty()) ? remote : "Player 2";

        if (isNetworked) {
            if (isHost) {
                if (p1NameLabel != null) p1NameLabel.setText(this.localName + " (W/A/S/D)");
                if (p2NameLabel != null) p2NameLabel.setText(this.remoteName + " (Arrows)");
            } else {
                if (p1NameLabel != null) p1NameLabel.setText(this.remoteName + " (W/A/S/D)");
                if (p2NameLabel != null) p2NameLabel.setText(this.localName + " (Arrows)");
            }

            net.onDisconnect = (msg) -> {
                javafx.application.Platform.runLater(() -> {
                    if (timer != null) timer.stop();
                    statusLabel.setText("Network Error: " + msg);
                    javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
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
            if (p1NameLabel != null) p1NameLabel.setText(this.localName + " (W/A/S/D)");
            if (p2NameLabel != null) p2NameLabel.setText(this.remoteName + " (Arrows)");
        }
    }

    public void initialize() {
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (isNetworked && !isHost) return;
                long delay = Math.max(100_000_000L, 500_000_000L - (Math.max(p1Game.linesClearedTotal, p2Game.linesClearedTotal) * 15_000_000L));
                if (now - lastUpdate >= delay) { // dynamic tick
                    p1Game.update();
                    p2Game.update();
                    lastUpdate = now;
                    checkSwaps();
                    checkGameOver();
                    if (isNetworked && isHost) broadcastState();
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
                case W -> p1Game.rotate();
                case A -> p1Game.moveLeft();
                case D -> p1Game.moveRight();
                case S -> p1Game.drop();

                case UP -> p2Game.rotate();
                case LEFT -> p2Game.moveLeft();
                case RIGHT -> p2Game.moveRight();
                case DOWN -> p2Game.drop();
                default -> {}
            }
            checkSwaps();
            checkGameOver();
            draw();
        } else {
            if (isHost) {
                switch (event.getCode()) {
                    case W -> p1Game.rotate();
                    case A -> p1Game.moveLeft();
                    case D -> p1Game.moveRight();
                    case S -> p1Game.drop();
                    default -> {}
                }
                checkSwaps();
                checkGameOver();
                broadcastState();
                draw();
            } else {
                seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action action = null;
                switch (event.getCode()) {
                    case UP -> action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.ROTATE;
                    case LEFT -> action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.LEFT;
                    case RIGHT -> action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.RIGHT;
                    case DOWN -> action = seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action.DROP;
                    default -> {}
                }
                if (action != null) net.send(new seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage(action));
            }
        }
    }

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
        } else if (p1Game.gameOver) {
            p2Game.setOpponentGameOver(true);
            statusLabel.setText(getP1Name() + " Game Over - " + getP2Name() + " continues");
        } else if (p2Game.gameOver) {
            p1Game.setOpponentGameOver(true);
            statusLabel.setText(getP2Name() + " Game Over - " + getP1Name() + " continues");
        }
    }

    private void checkSwaps() {
        if (p1Game.swapTriggered || p2Game.swapTriggered) {
            p1Game.swapTriggered = false;
            p2Game.swapTriggered = false;

            if (p1Game.gameOver || p2Game.gameOver) {
                return;
            }

            // Swap the game objects
            TetrisGame temp = p1Game;
            p1Game = p2Game;
            p2Game = temp;

            // Keep scores and lines cleared with the respective players
            int tempScore = p1Game.score;
            p1Game.score = p2Game.score;
            p2Game.score = tempScore;

            int tempLines = p1Game.linesClearedTotal;
            p1Game.linesClearedTotal = p2Game.linesClearedTotal;
            p2Game.linesClearedTotal = tempLines;

            statusLabel.setText("Boards Swapped!");
        }
    }

    private void draw() {
        drawGame(p1Game, p1Canvas.getGraphicsContext2D(), false);
        drawGame(p2Game, p2Canvas.getGraphicsContext2D(), true);
        javafx.application.Platform.runLater(() -> {
            if (p1ScoreLabel != null) p1ScoreLabel.setText("Score: " + p1Game.score);
            if (p2ScoreLabel != null) p2ScoreLabel.setText("Score: " + p2Game.score);
        });
    }

    private void drawGame(TetrisGame game, GraphicsContext gc, boolean inverted) {
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, Board.HEIGHT * TILE_SIZE);

        Color[][] grid = game.board.getGrid();
        for (int y = 0; y < Board.HEIGHT; y++) {
            for (int x = 0; x < Board.WIDTH; x++) {
                if (grid[y][x] != null) {
                    drawTile(gc, x, y, grid[y][x], inverted);
                }
            }
        }

        if (game.currentPiece != null && !game.gameOver) {
            for (Piece.Point p : game.currentPiece.blocks) {
                int px = game.currentPiece.x + p.x();
                int py = game.currentPiece.y + p.y();
                if (py >= 0 && py < Board.HEIGHT) {
                    drawTile(gc, px, py, game.currentPiece.shapeData.color, inverted);
                }
            }
        }

        if (game.swapPowerUp != null) {
            drawTile(gc, game.swapPowerUp.x(), game.swapPowerUp.y(), Color.MAGENTA, inverted);
            int drawY = inverted ? (Board.HEIGHT - 1 - game.swapPowerUp.y()) : game.swapPowerUp.y();
            gc.setFill(Color.WHITE);
            gc.fillRect(game.swapPowerUp.x() * TILE_SIZE + 3, drawY * TILE_SIZE + 3, TILE_SIZE - 6, TILE_SIZE - 6);
        }

        if (game.gameOver) {
            gc.setFill(Color.color(1, 0, 0, 0.5));
            gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, Board.HEIGHT * TILE_SIZE);
        }
    }

    private void drawTile(GraphicsContext gc, int x, int y, Color color, boolean inverted) {
        int drawY = inverted ? (Board.HEIGHT - 1 - y) : y;
        gc.setFill(color);
        gc.fillRect(x * TILE_SIZE, drawY * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        gc.setStroke(Color.WHITE);
        gc.strokeRect(x * TILE_SIZE, drawY * TILE_SIZE, TILE_SIZE, TILE_SIZE);
    }

    @FXML
    public void onRestartClick() {
        if (isNetworked && !isHost) return;
        Piece.PieceShape.CUSTOM_SHAPES.clear();
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();
        statusLabel.setText("Tetris Masters");
        p1Canvas.requestFocus();
        timer.start();
        draw();
    }

    @FXML
    public void onMainMenuClick() {
        if (timer != null) timer.stop();
        if (net != null) net.close();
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
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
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
        for(int y=0; y<4; y++){
            for(int x=0; x<4; x++){
                buttons[y][x] = new javafx.scene.control.ToggleButton();
                buttons[y][x].setPrefSize(40, 40);
                grid.add(buttons[y][x], x, y);
            }
        }
        javafx.scene.control.ColorPicker colorPicker = new javafx.scene.control.ColorPicker(Color.WHITE);
        javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10, grid, colorPicker);
        dialog.getDialogPane().setContent(vbox);
        dialog.getDialogPane().getButtonTypes().addAll(javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);

        javafx.scene.Node okButton = dialog.getDialogPane().lookupButton(javafx.scene.control.ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            java.util.List<Piece.Point> pts = new java.util.ArrayList<>();
            for(int y=0; y<4; y++){
                for(int x=0; x<4; x++){
                    if(buttons[y][x].isSelected()){
                        pts.add(new Piece.Point(x-1, y-1));
                    }
                }
            }
            if (pts.isEmpty()) {
                event.consume();
                return;
            }

            // Validate connectedness
            java.util.Set<Piece.Point> allPts = new java.util.HashSet<>(pts);
            java.util.Set<Piece.Point> visited = new java.util.HashSet<>();
            java.util.Queue<Piece.Point> queue = new java.util.LinkedList<>();

            queue.add(pts.get(0));
            visited.add(pts.get(0));

            while (!queue.isEmpty()) {
                Piece.Point p = queue.poll();
                Piece.Point[] neighbors = {
                    new Piece.Point(p.x() - 1, p.y()),
                    new Piece.Point(p.x() + 1, p.y()),
                    new Piece.Point(p.x(), p.y() - 1),
                    new Piece.Point(p.x(), p.y() + 1)
                };
                for (Piece.Point n : neighbors) {
                    if (allPts.contains(n) && !visited.contains(n)) {
                        visited.add(n);
                        queue.add(n);
                    }
                }
            }

            if (visited.size() != allPts.size()) {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Invalid Shape");
                alert.setHeaderText(null);
                alert.setContentText("Blocks must be connected!");
                alert.showAndWait();
                event.consume(); // Prevent dialog from closing
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn == javafx.scene.control.ButtonType.OK) {
                java.util.List<Piece.Point> pts = new java.util.ArrayList<>();
                for(int y=0; y<4; y++){
                    for(int x=0; x<4; x++){
                        if(buttons[y][x].isSelected()){
                            pts.add(new Piece.Point(x-1, y-1));
                        }
                    }
                }
                return new Piece.PieceShape(pts.toArray(new Piece.Point[0]), colorPicker.getValue(), true);
            }
            return null;
        });

        dialog.showAndWait().ifPresent(shape -> {
            Piece.PieceShape.CUSTOM_SHAPES.add(shape);
        });
        p1Canvas.requestFocus();
    }

    private void applyActionToP2(seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.ActionMessage.Action action) {
        switch (action) {
            case ROTATE -> p2Game.rotate();
            case LEFT -> p2Game.moveLeft();
            case RIGHT -> p2Game.moveRight();
            case DROP -> p2Game.drop();
        }
        checkSwaps();
        checkGameOver();
        broadcastState();
        draw();
    }

    private void broadcastState() {
        seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage msg = new seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage();
        msg.p1Grid = serializeGrid(p1Game.board.getGrid());
        msg.p2Grid = serializeGrid(p2Game.board.getGrid());
        msg.p1Score = p1Game.score;
        msg.p2Score = p2Game.score;
        msg.p1GameOver = p1Game.gameOver;
        msg.p2GameOver = p2Game.gameOver;
        if (p1Game.currentPiece != null) {
            msg.p1Px = p1Game.currentPiece.x;
            msg.p1Py = p1Game.currentPiece.y;
            msg.p1Blocks = serializeBlocks(p1Game.currentPiece.blocks);
            msg.p1Color = p1Game.currentPiece.shapeData.color.toString();
        }
        if (p2Game.currentPiece != null) {
            msg.p2Px = p2Game.currentPiece.x;
            msg.p2Py = p2Game.currentPiece.y;
            msg.p2Blocks = serializeBlocks(p2Game.currentPiece.blocks);
            msg.p2Color = p2Game.currentPiece.shapeData.color.toString();
        }
        if (p1Game.swapPowerUp != null) {
            msg.p1PowerUpX = p1Game.swapPowerUp.x();
            msg.p1PowerUpY = p1Game.swapPowerUp.y();
        }
        if (p2Game.swapPowerUp != null) {
            msg.p2PowerUpX = p2Game.swapPowerUp.x();
            msg.p2PowerUpY = p2Game.swapPowerUp.y();
        }
        msg.statusText = statusLabel.getText();
        net.send(msg);
    }

    private String[][] serializeGrid(Color[][] grid) {
        String[][] sGrid = new String[grid.length][grid[0].length];
        for (int y=0; y<grid.length; y++) {
            for (int x=0; x<grid[y].length; x++) {
                if (grid[y][x] != null) sGrid[y][x] = grid[y][x].toString();
            }
        }
        return sGrid;
    }

    private int[] serializeBlocks(Piece.Point[] blocks) {
        int[] arr = new int[blocks.length * 2];
        for (int i=0; i<blocks.length; i++) {
            arr[i*2] = blocks[i].x();
            arr[i*2+1] = blocks[i].y();
        }
        return arr;
    }

    private void applySyncMessage(seda_project.control_alt_defeat.gamebox.tetris.network.TetrisNetworkMessages.SyncMessage msg) {
        parseGrid(msg.p1Grid, p1Game.board);
        parseGrid(msg.p2Grid, p2Game.board);
        p1Game.score = msg.p1Score;
        p2Game.score = msg.p2Score;
        p1Game.gameOver = msg.p1GameOver;
        p2Game.gameOver = msg.p2GameOver;
        if (msg.p1Blocks != null) p1Game.currentPiece = createDummyPiece(msg.p1Px, msg.p1Py, msg.p1Blocks, msg.p1Color);
        else p1Game.currentPiece = null;
        if (msg.p2Blocks != null) p2Game.currentPiece = createDummyPiece(msg.p2Px, msg.p2Py, msg.p2Blocks, msg.p2Color);
        else p2Game.currentPiece = null;
        if (msg.p1PowerUpX >= 0) {
            p1Game.swapPowerUp = new Piece.Point(msg.p1PowerUpX, msg.p1PowerUpY);
        } else {
            p1Game.swapPowerUp = null;
        }
        if (msg.p2PowerUpX >= 0) {
            p2Game.swapPowerUp = new Piece.Point(msg.p2PowerUpX, msg.p2PowerUpY);
        } else {
            p2Game.swapPowerUp = null;
        }
        statusLabel.setText(msg.statusText);
        draw();
    }

    private void parseGrid(String[][] gridStrings, Board board) {
        Color[][] grid = board.getGrid();
        for (int y = 0; y < gridStrings.length; y++) {
            for (int x = 0; x < gridStrings[y].length; x++) {
                grid[y][x] = gridStrings[y][x] != null ? Color.valueOf(gridStrings[y][x]) : null;
            }
        }
    }

    private Piece createDummyPiece(int px, int py, int[] blocks, String colorStr) {
        Piece.Point[] pts = new Piece.Point[blocks.length/2];
        for (int i=0; i<pts.length; i++) pts[i] = new Piece.Point(blocks[i*2], blocks[i*2+1]);
        Piece.PieceShape shape = new Piece.PieceShape(pts, Color.valueOf(colorStr), false);
        Piece piece = new Piece(shape);
        piece.x = px;
        piece.y = py;
        return piece;
    }
}