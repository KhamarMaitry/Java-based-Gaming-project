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
    @FXML private Canvas p1Canvas;
    @FXML private Canvas p2Canvas;
    @FXML private Label p1ScoreLabel;
    @FXML private Label p2ScoreLabel;
    @FXML private Label statusLabel;

    private TetrisGame p1Game;
    private TetrisGame p2Game;
    private AnimationTimer timer;
    private long lastUpdate = 0;
    
    private final int TILE_SIZE = 15;

    public void initialize() {
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                long delay = Math.max(100_000_000L, 500_000_000L - (Math.max(p1Game.linesClearedTotal, p2Game.linesClearedTotal) * 15_000_000L));
                if (now - lastUpdate >= delay) { // dynamic tick
                    p1Game.update();
                    p2Game.update();
                    lastUpdate = now;
                    checkSwaps();
                    checkGameOver();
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
    }
    
    private void checkGameOver() {
        if (p1Game.gameOver && p2Game.gameOver) {
            statusLabel.setText("Draw! Press R to restart.");
            timer.stop();
        } else if (p1Game.gameOver) {
            statusLabel.setText("Player 2 Wins! Press R to restart.");
            timer.stop();
        } else if (p2Game.gameOver) {
            statusLabel.setText("Player 1 Wins! Press R to restart.");
            timer.stop();
        }
    }

    private void checkSwaps() {
        if (p1Game.swapTriggered || p2Game.swapTriggered) {
            p1Game.swapTriggered = false;
            p2Game.swapTriggered = false;
            TetrisGame temp = p1Game;
            p1Game = p2Game;
            p2Game = temp;
            statusLabel.setText("Boards Swapped!");
        }
    }

    private void draw() {
        drawGame(p1Game, p1Canvas.getGraphicsContext2D(), false);
        drawGame(p2Game, p2Canvas.getGraphicsContext2D(), true);
        p1ScoreLabel.setText("Score: " + p1Game.score);
        p2ScoreLabel.setText("Score: " + p2Game.score);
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
            for (Point p : game.currentPiece.blocks) {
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
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = (javafx.stage.Stage) p1Canvas.getScene().getWindow();
            stage.setScene(new javafx.scene.Scene(root, 800, 600));
            stage.centerOnScreen();
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }
    @FXML
    public void onDesignBlockClick() {
        javafx.scene.control.Dialog<PieceShape> dialog = new javafx.scene.control.Dialog<>();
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
        
        dialog.setResultConverter(btn -> {
            if (btn == javafx.scene.control.ButtonType.OK) {
                java.util.List<Point> pts = new java.util.ArrayList<>();
                for(int y=0; y<4; y++){
                    for(int x=0; x<4; x++){
                        if(buttons[y][x].isSelected()){
                            pts.add(new Point(x-1, y-1));
                        }
                    }
                }
                if(pts.isEmpty()) return null;
                return new PieceShape(pts.toArray(new Point[0]), colorPicker.getValue(), true);
            }
            return null;
        });
        
        dialog.showAndWait().ifPresent(shape -> {
            PieceShape.CUSTOM_SHAPES.add(shape);
        });
        p1Canvas.requestFocus();
    }
}
