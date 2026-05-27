package seda_project.control_alt_defeat.gamebox.tetris.model;

import java.util.Random;
import java.util.ArrayList;
import java.util.List;

public class TetrisGame {
    public Board board;
    public Piece currentPiece;
    public int score;
    public boolean gameOver;
    public boolean swapTriggered = false;
    public boolean opponentGameOver = false;
    public int linesClearedTotal = 0;
    public List<PowerUp> activePowerUps = new ArrayList<>();
    
    // Status effects expiration timestamp
    public long speedUpOpponentUntil = 0;
    public long slowDownSelfUntil = 0;
    public long delaySelfRotationUntil = 0;
    
    public Runnable onStateChanged;
    private TetrisGame opponentGame;
    private Random random = new Random();

    public TetrisGame() {
        board = new Board();
        spawnPiece();
    }

    public void setOpponent(TetrisGame opponent) {
        this.opponentGame = opponent;
    }

    public void spawnPiece() {
        List<Piece.PieceShape> pool = new ArrayList<>(Piece.PieceShape.STANDARD_SHAPES);
        pool.addAll(Piece.PieceShape.CUSTOM_SHAPES);
        currentPiece = new Piece(pool.get(random.nextInt(pool.size())));
        currentPiece.x = Board.WIDTH / 2;
        currentPiece.y = 0;
        if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
            gameOver = true;
        }
        
        // Spawn powerups
        if (activePowerUps.size() < 3 && random.nextDouble() < 0.15) {
            int px = random.nextInt(Board.WIDTH);
            int py = random.nextInt(board.height / 2) + 5;
            if (board.getGrid()[py][px] == null) {
                // Check if a powerup already exists at px, py
                boolean exists = false;
                for (PowerUp p : activePowerUps) {
                    if (p.getX() == px && p.getY() == py) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    PowerUp.Type type = PowerUp.Type.values()[random.nextInt(PowerUp.Type.values().length)];
                    activePowerUps.add(new PowerUp(type, px, py));
                }
            }
        }
    }

    public void setOpponentGameOver(boolean over) {
        this.opponentGameOver = over;
        if (over) {
            this.activePowerUps.clear();
        }
    }

    public void checkPowerUp() {
        if (currentPiece != null) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < activePowerUps.size(); i++) {
                PowerUp powerUp = activePowerUps.get(i);
                for (Piece.Point p : currentPiece.blocks) {
                    if (currentPiece.x + p.x() == powerUp.getX() && currentPiece.y + p.y() == powerUp.getY()) {
                        applyPowerUpEffect(powerUp.getType(), now);
                        activePowerUps.remove(i);
                        return; // Handle one collision at a time
                    }
                }
            }
        }
    }

    private void applyPowerUpEffect(PowerUp.Type type, long now) {
        switch (type) {
            case SWAP -> {
                swapTriggered = true;
            }
            case SPEED_UP_OPPONENT -> {
                if (opponentGame != null) {
                    opponentGame.speedUpOpponentUntil = now + 10000;
                }
            }
            case SLOW_DOWN_PLAYER -> {
                this.slowDownSelfUntil = now + 10000;
            }
            case DELAY_OPPONENT_ROTATION -> {
                if (opponentGame != null) {
                    opponentGame.delaySelfRotationUntil = now + 10000;
                }
            }
            case DELAY_PLAYER_ROTATION -> {
                this.delaySelfRotationUntil = now + 10000;
            }
            case SLOW_DOWN_OPPONENT -> {
                if (opponentGame != null) {
                    opponentGame.slowDownSelfUntil = now + 10000;
                }
            }
        }
    }

    public void update() {
        if (gameOver) return;
        if (board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
            checkPowerUp();
        } else {
            board.place(currentPiece);
            checkPowerUp();
            int lines = board.clearLines();
            if (lines > 0) {
                linesClearedTotal += lines;
                score += lines * 100;
                // Only resize boards while both players are still playing
                if (!opponentGameOver) {
                    for (int i = 0; i < lines; i++) {
                        board.growBoard();
                    }
                    if (opponentGame != null && !opponentGame.gameOver) {
                        for (int i = 0; i < lines; i++) {
                            opponentGame.board.shrinkBoard();
                        }
                    }
                }
            }
            spawnPiece();
            checkPowerUp();
        }
    }

    public void moveLeft() {
        if (!gameOver && board.isValid(currentPiece, currentPiece.x - 1, currentPiece.y)) {
            currentPiece.x--;
            checkPowerUp();
        }
    }

    public void moveRight() {
        if (!gameOver && board.isValid(currentPiece, currentPiece.x + 1, currentPiece.y)) {
            currentPiece.x++;
            checkPowerUp();
        }
    }

    public void rotate() {
        if (!gameOver) {
            currentPiece.rotate();
            if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
                currentPiece.rotateBack();
            } else {
                checkPowerUp();
            }
        }
    }

    public void rotateWithDelay(long delayMs) {
        new Thread(() -> {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {}
            javafx.application.Platform.runLater(() -> {
                if (!gameOver) {
                    rotate();
                    if (onStateChanged != null) {
                        onStateChanged.run();
                    }
                }
            });
        }).start();
    }
    
    public void drop() {
        if (gameOver) return;
        while(board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
            checkPowerUp();
        }
        update();
    }
}
