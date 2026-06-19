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

    public int piecesSpawnedCount = 0;
    public Piece currentPiece2 = null;
    public boolean dualBlockMode = false;

    public Piece forcedNextPiece = null;

    public String lastStatusMessage = null;

    public long speedUpOpponentUntil = 0;
    public long slowDownSelfUntil = 0;
    public long delaySelfRotationUntil = 0;

    public volatile boolean delayedRotationPending = false;
    public volatile boolean delayedRotation2Pending = false;

    public Runnable onStateChanged;
    private TetrisGame opponentGame;
    private Random random = new Random();

    private static final PowerUp.Type[] SURVIVOR_TYPES = {
        PowerUp.Type.SLOW_DOWN_PLAYER,
        PowerUp.Type.DELAY_PLAYER_ROTATION
    };

    public TetrisGame() {
        this(false);
    }

    public TetrisGame(boolean dualBlockMode) {
        this.dualBlockMode = dualBlockMode;
        board = new Board();
        spawnPiece();
    }

    public void setOpponent(TetrisGame opponent) {
        this.opponentGame = opponent;
    }

    public void spawnPiece() {
        // Only spawn if both pieces are null in dual mode
        if (currentPiece != null || (dualBlockMode && currentPiece2 != null)) return;
        
        // Spawn Piece 1
        if (forcedNextPiece != null) {
            currentPiece = forcedNextPiece;
            forcedNextPiece = null;
            currentPiece.x = dualBlockMode ? Board.WIDTH / 3 : Board.WIDTH / 2;
            currentPiece.y = 0;
            piecesSpawnedCount++;
        } else {
            currentPiece = generateRandomPiece();
            currentPiece.x = dualBlockMode ? Board.WIDTH / 3 : Board.WIDTH / 2;
            currentPiece.y = 0;
        }

        if (dualBlockMode) {
            currentPiece2 = generateRandomPiece();
            currentPiece2.x = Board.WIDTH * 2 / 3;
            currentPiece2.y = 0;
        }

        if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y) || 
            (dualBlockMode && !board.isValid(currentPiece2, currentPiece2.x, currentPiece2.y))) {
            gameOver = true;
        }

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
            activePowerUps.removeIf(pu ->
                pu.getType() != PowerUp.Type.SLOW_DOWN_PLAYER &&
                pu.getType() != PowerUp.Type.DELAY_PLAYER_ROTATION
            );
        }
    }

    private Piece generateRandomPiece() {
        piecesSpawnedCount++;
        // 25% chance for special block after 10 pieces spawned
        if (piecesSpawnedCount > 10 && random.nextDouble() < 0.25) {
            Piece p;
            if (random.nextBoolean()) {
                p = new Piece(Piece.PieceShape.BOMB_SHAPE);
                p.specialType = Piece.SpecialType.BOMB;
            } else {
                p = new Piece(Piece.PieceShape.LINE_CLEARER_SHAPE);
                p.specialType = Piece.SpecialType.LINE_CLEARER;
            }
            return p;
        }
        List<Piece.PieceShape> pool = new ArrayList<>(Piece.PieceShape.STANDARD_SHAPES);
        pool.addAll(Piece.PieceShape.CUSTOM_SHAPES);
        return new Piece(pool.get(random.nextInt(pool.size())));
    }

    public void checkPowerUp() {
        checkPowerUpForPiece(currentPiece);
        if (dualBlockMode) checkPowerUpForPiece(currentPiece2);
    }

    private void checkPowerUpForPiece(Piece piece) {
        if (piece != null) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < activePowerUps.size(); i++) {
                PowerUp powerUp = activePowerUps.get(i);
                for (Piece.Point p : piece.blocks) {
                    if (piece.x + p.x() == powerUp.getX() &&
                            piece.y + p.y() == powerUp.getY()) {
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

    private boolean collideWith(Piece p1, int dx, int dy, Piece p2) {
        if (p1 == null || p2 == null) return false;
        for (Piece.Point b1 : p1.blocks) {
            int x1 = p1.x + b1.x() + dx;
            int y1 = p1.y + b1.y() + dy;
            for (Piece.Point b2 : p2.blocks) {
                int x2 = p2.x + b2.x();
                int y2 = p2.y + b2.y();
                if (x1 == x2 && y1 == y2) return true;
            }
        }
        return false;
    }

    private void explodePiece(Piece p) {
        if (p.specialType == Piece.SpecialType.BOMB) {
            int[][] directions = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1}, 
                {1, 1}, {-1, -1}, {1, -1}, {-1, 1}
            };
            if (p.y >= 0 && p.y < board.height && p.x >= 0 && p.x < Board.WIDTH) {
                board.getGrid()[p.y][p.x] = null;
            }
            for (int[] dir : directions) {
                for (int d = 1; d <= 3; d++) {
                    int nx = p.x + dir[0] * d;
                    int ny = p.y + dir[1] * d;
                    if (ny >= 0 && ny < board.height && nx >= 0 && nx < Board.WIDTH) {
                        board.getGrid()[ny][nx] = null;
                    }
                }
            }
        } else if (p.specialType == Piece.SpecialType.LINE_CLEARER) {
            for (int y = p.y; y < board.height; y++) {
                if (p.x >= 0 && p.x < Board.WIDTH) {
                    board.getGrid()[y][p.x] = null;
                }
            }
        }
    }

    public void update() {
        if (gameOver) return;
        
        boolean p1Landed = false;
        boolean p2Landed = false;

        if (currentPiece != null) {
            if (board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
                currentPiece.y++;
                checkPowerUpForPiece(currentPiece);
            } else {
                p1Landed = true;
            }
        }

        if (dualBlockMode && currentPiece2 != null) {
            if (board.isValid(currentPiece2, currentPiece2.x, currentPiece2.y + 1)) {
                currentPiece2.y++;
                checkPowerUpForPiece(currentPiece2);
            } else {
                p2Landed = true;
            }
        }

        boolean anyLanded = p1Landed || p2Landed;

        if (p1Landed) {
            if (currentPiece.specialType != Piece.SpecialType.NORMAL) {
                explodePiece(currentPiece);
            } else {
                board.place(currentPiece);
            }
            checkPowerUpForPiece(currentPiece);
            currentPiece = null;
        }

        if (p2Landed) {
            if (currentPiece2.specialType != Piece.SpecialType.NORMAL) {
                explodePiece(currentPiece2);
            } else {
                board.place(currentPiece2);
            }
            checkPowerUpForPiece(currentPiece2);
            currentPiece2 = null;
        }

        if (anyLanded) {
            int lines = board.clearLines();
            if (lines > 0) {
                linesClearedTotal += lines;
                score += lines * 100;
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
        }
        
        if (currentPiece == null && (!dualBlockMode || currentPiece2 == null)) {
            spawnPiece();
            checkPowerUp();
        }
    }

    public void moveLeft() {
        if (!gameOver && currentPiece != null && board.isValid(currentPiece, currentPiece.x - 1, currentPiece.y) && !collideWith(currentPiece, -1, 0, currentPiece2)) {
            currentPiece.x--;
            checkPowerUpForPiece(currentPiece);
        }
    }

    public void moveRight() {
        if (!gameOver && currentPiece != null && board.isValid(currentPiece, currentPiece.x + 1, currentPiece.y) && !collideWith(currentPiece, 1, 0, currentPiece2)) {
            currentPiece.x++;
            checkPowerUpForPiece(currentPiece);
        }
    }

    public void rotate() {
        if (!gameOver && currentPiece != null) {
            currentPiece.rotate();
            if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y) || collideWith(currentPiece, 0, 0, currentPiece2)) {
                currentPiece.rotateBack();
            } else {
                checkPowerUpForPiece(currentPiece);
            }
        }
    }

    public void rotateWithDelay(long delayMs) {
        // Ignore if a delayed rotation is already queued (key held down)
        if (delayedRotationPending) return;
        delayedRotationPending = true;
        new Thread(() -> {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {}
            javafx.application.Platform.runLater(() -> {
                delayedRotationPending = false;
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
        if (gameOver || currentPiece == null) return;
        while (board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
            checkPowerUpForPiece(currentPiece);
        }
        update();
    }

    public void moveLeft2() {
        if (!gameOver && currentPiece2 != null && board.isValid(currentPiece2, currentPiece2.x - 1, currentPiece2.y) && !collideWith(currentPiece2, -1, 0, currentPiece)) {
            currentPiece2.x--;
            checkPowerUpForPiece(currentPiece2);
        }
    }

    public void moveRight2() {
        if (!gameOver && currentPiece2 != null && board.isValid(currentPiece2, currentPiece2.x + 1, currentPiece2.y) && !collideWith(currentPiece2, 1, 0, currentPiece)) {
            currentPiece2.x++;
            checkPowerUpForPiece(currentPiece2);
        }
    }

    public void rotate2() {
        if (!gameOver && currentPiece2 != null) {
            currentPiece2.rotate();
            if (!board.isValid(currentPiece2, currentPiece2.x, currentPiece2.y) || collideWith(currentPiece2, 0, 0, currentPiece)) {
                currentPiece2.rotateBack();
            } else {
                checkPowerUpForPiece(currentPiece2);
            }
        }
    }

    public void rotateWithDelay2(long delayMs) {
        // Ignore if a delayed rotation is already queued (key held down)
        if (delayedRotation2Pending) return;
        delayedRotation2Pending = true;
        new Thread(() -> {
            try { Thread.sleep(delayMs); } catch (InterruptedException e) {}
            javafx.application.Platform.runLater(() -> {
                delayedRotation2Pending = false;
                if (!gameOver) {
                    rotate2();
                    if (onStateChanged != null) onStateChanged.run();
                }
            });
        }).start();
    }

    public void drop2() {
        if (gameOver || currentPiece2 == null) return;
        while (board.isValid(currentPiece2, currentPiece2.x, currentPiece2.y + 1)) {
            currentPiece2.y++;
            checkPowerUpForPiece(currentPiece2);
        }
        update();
    }
}
