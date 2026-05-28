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
    public boolean portalTriggered = false;
    public boolean opponentGameOver = false;
    public int linesClearedTotal = 0;
    public List<PowerUp> activePowerUps = new ArrayList<>();

    /** When non-null, the next spawnPiece() call will use this piece instead of a random one. */
    public Piece forcedNextPiece = null;

    /** Set by applyPowerUpEffect to signal what event just occurred (read & cleared by controller). */
    public String lastStatusMessage = null;

    // Status effects expiration timestamps
    public long speedUpOpponentUntil = 0;
    public long slowDownSelfUntil = 0;
    public long delaySelfRotationUntil = 0;

    public Runnable onStateChanged;
    private TetrisGame opponentGame;
    private Random random = new Random();

    // Power-up types that continue spawning for the surviving player after the opponent's game ends
    private static final PowerUp.Type[] SURVIVOR_TYPES = {
        PowerUp.Type.SLOW_DOWN_PLAYER,
        PowerUp.Type.DELAY_PLAYER_ROTATION
    };

    public TetrisGame() {
        board = new Board();
        spawnPiece();
    }

    public void setOpponent(TetrisGame opponent) {
        this.opponentGame = opponent;
    }

    public void spawnPiece() {
        // Use the piece sent through a portal if one is queued
        if (forcedNextPiece != null) {
            currentPiece = forcedNextPiece;
            forcedNextPiece = null;
            currentPiece.x = Board.WIDTH / 2;
            currentPiece.y = 0;
        } else {
            List<Piece.PieceShape> pool = new ArrayList<>(Piece.PieceShape.STANDARD_SHAPES);
            pool.addAll(Piece.PieceShape.CUSTOM_SHAPES);
            currentPiece = new Piece(pool.get(random.nextInt(pool.size())));
            currentPiece.x = Board.WIDTH / 2;
            currentPiece.y = 0;
        }

        if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
            gameOver = true;
        }

        // Clean up buried power-ups so they don't count towards the limit
        activePowerUps.removeIf(p -> p.getY() < board.height && board.getGrid()[p.getY()][p.getX()] != null);

        // Spawn power-ups
        if (activePowerUps.size() < 5 && random.nextDouble() < 0.5) {
            int px = random.nextInt(Board.WIDTH);
            int py = random.nextInt(board.height / 2) + 5;
            if (py < board.height && board.getGrid()[py][px] == null) {
                boolean exists = false;
                for (PowerUp p : activePowerUps) {
                    if (p.getX() == px && p.getY() == py) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    PowerUp.Type type;
                    if (opponentGameOver) {
                        // After opponent's game ends, only spawn survivor-friendly power-ups
                        type = SURVIVOR_TYPES[random.nextInt(SURVIVOR_TYPES.length)];
                    } else {
                        type = PowerUp.Type.values()[random.nextInt(PowerUp.Type.values().length)];
                    }
                    activePowerUps.add(new PowerUp(type, px, py));
                }
            }
        }
    }

    public void setOpponentGameOver(boolean over) {
        this.opponentGameOver = over;
        if (over) {
            // Remove power-ups irrelevant to single-player continuation;
            // keep only the ones that affect the surviving player's own speed/rotation
            activePowerUps.removeIf(pu ->
                pu.getType() != PowerUp.Type.SLOW_DOWN_PLAYER &&
                pu.getType() != PowerUp.Type.DELAY_PLAYER_ROTATION
            );
        }
    }

    public void checkPowerUp() {
        if (currentPiece != null) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < activePowerUps.size(); i++) {
                PowerUp powerUp = activePowerUps.get(i);
                for (Piece.Point p : currentPiece.blocks) {
                    if (currentPiece.x + p.x() == powerUp.getX() &&
                            currentPiece.y + p.y() == powerUp.getY()) {
                        applyPowerUpEffect(powerUp.getType(), now);
                        activePowerUps.remove(i);
                        // If the portal consumed this piece, immediately spawn a replacement
                        if (portalTriggered) {
                            portalTriggered = false;
                            spawnPiece();
                        }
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
                lastStatusMessage = "SPEED_UP_OPPONENT";
            }
            case SLOW_DOWN_PLAYER -> {
                this.slowDownSelfUntil = now + 10000;
                lastStatusMessage = "SLOW_DOWN_PLAYER";
            }
            case DELAY_OPPONENT_ROTATION -> {
                if (opponentGame != null) {
                    opponentGame.delaySelfRotationUntil = now + 10000;
                }
                lastStatusMessage = "DELAY_OPPONENT_ROTATION";
            }
            case DELAY_PLAYER_ROTATION -> {
                this.delaySelfRotationUntil = now + 10000;
                lastStatusMessage = "DELAY_PLAYER_ROTATION";
            }
            case SLOW_DOWN_OPPONENT -> {
                if (opponentGame != null) {
                    opponentGame.slowDownSelfUntil = now + 10000;
                }
                lastStatusMessage = "SLOW_DOWN_OPPONENT";
            }
            case PORTAL -> {
                // Send the current piece to the opponent as their forced next piece
                if (opponentGame != null && !opponentGame.gameOver) {
                    Piece sentPiece = this.currentPiece;
                    sentPiece.x = Board.WIDTH / 2;
                    sentPiece.y = 0;
                    opponentGame.forcedNextPiece = sentPiece;
                }
                this.currentPiece = null; // Will be replaced by spawnPiece after portalTriggered
                portalTriggered = true;
                lastStatusMessage = "PORTAL";
            }
            case TELEPORTER -> {
                // Swap the current falling pieces of both players
                if (opponentGame != null && !opponentGame.gameOver) {
                    Piece temp = this.currentPiece;
                    this.currentPiece = opponentGame.currentPiece;
                    opponentGame.currentPiece = temp;
                    // Re-center both pieces safely near the top
                    if (this.currentPiece != null) {
                        this.currentPiece.x = Board.WIDTH / 2;
                        this.currentPiece.y = 0;
                    }
                    if (opponentGame.currentPiece != null) {
                        opponentGame.currentPiece.x = Board.WIDTH / 2;
                        opponentGame.currentPiece.y = 0;
                    }
                    lastStatusMessage = "TELEPORTER";
                    opponentGame.lastStatusMessage = "TELEPORTER_RECEIVED";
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
        while (board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
            checkPowerUp();
        }
        update();
    }
}
