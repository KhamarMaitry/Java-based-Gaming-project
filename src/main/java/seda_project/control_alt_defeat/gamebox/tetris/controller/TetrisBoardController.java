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
    
    private final int TILE_SIZE = 30;

    public void initialize() {
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (now - lastUpdate >= 500_000_000) { // 0.5 sec tick
                    p1Game.update();
                    p2Game.update();
                    lastUpdate = now;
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

    private void draw() {
        drawGame(p1Game, p1Canvas.getGraphicsContext2D());
        drawGame(p2Game, p2Canvas.getGraphicsContext2D());
        p1ScoreLabel.setText("P1 Score: " + p1Game.score);
        p2ScoreLabel.setText("P2 Score: " + p2Game.score);
    }

    private void drawGame(TetrisGame game, GraphicsContext gc) {
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, Board.HEIGHT * TILE_SIZE);

        Color[][] grid = game.board.getGrid();
        for (int y = 0; y < Board.HEIGHT; y++) {
            for (int x = 0; x < Board.WIDTH; x++) {
                if (grid[y][x] != null) {
                    gc.setFill(grid[y][x]);
                    gc.fillRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                }
            }
        }

        if (game.currentPiece != null && !game.gameOver) {
            gc.setFill(game.currentPiece.type.getColor());
            for (Point p : game.currentPiece.blocks) {
                int px = game.currentPiece.x + p.x();
                int py = game.currentPiece.y + p.y();
                if (py >= 0) {
                    gc.fillRect(px * TILE_SIZE, py * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRect(px * TILE_SIZE, py * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                }
            }
        }
        
        if (game.gameOver) {
            gc.setFill(Color.color(1, 0, 0, 0.5));
            gc.fillRect(0, 0, Board.WIDTH * TILE_SIZE, Board.HEIGHT * TILE_SIZE);
        }
    }
    
    @FXML
    public void onRestartClick() {
        p1Game = new TetrisGame();
        p2Game = new TetrisGame();
        statusLabel.setText("Tetris Masters - Version 1");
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
}
