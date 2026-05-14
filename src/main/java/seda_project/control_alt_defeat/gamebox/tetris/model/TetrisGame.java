package seda_project.control_alt_defeat.gamebox.tetris.model;

import java.util.Random;

public class TetrisGame {
    public Board board;
    public Piece currentPiece;
    public int score;
    public boolean gameOver;
    public boolean swapTriggered = false;
    public boolean opponentGameOver = false;
    public int linesClearedTotal = 0;
    public Piece.Point swapPowerUp = null;
    private Random random = new Random();

    public TetrisGame() {
        board = new Board();
        spawnPiece();
    }

    public void spawnPiece() {
        java.util.List<Piece.PieceShape> pool = new java.util.ArrayList<>(Piece.PieceShape.STANDARD_SHAPES);
        pool.addAll(Piece.PieceShape.CUSTOM_SHAPES);
        currentPiece = new Piece(pool.get(random.nextInt(pool.size())));
        currentPiece.x = Board.WIDTH / 2;
        currentPiece.y = 0;
        if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
            gameOver = true;
        }
        
        if (!opponentGameOver && swapPowerUp == null && random.nextDouble() < 0.1) {
            int px = random.nextInt(Board.WIDTH);
            int py = random.nextInt(Board.HEIGHT / 2) + 5;
            if (board.getGrid()[py][px] == null) {
                swapPowerUp = new Piece.Point(px, py);
            }
        }
    }

    public void setOpponentGameOver(boolean over) {
        this.opponentGameOver = over;
        if (over) {
            this.swapPowerUp = null;
        }
    }

    public void checkPowerUp() {
        if (swapPowerUp != null && currentPiece != null) {
            for (Piece.Point p : currentPiece.blocks) {
                if (currentPiece.x + p.x() == swapPowerUp.x() && currentPiece.y + p.y() == swapPowerUp.y()) {
                    swapTriggered = true;
                    swapPowerUp = null;
                    return;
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
            linesClearedTotal += lines;
            score += lines * 100;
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
    
    public void drop() {
        if (gameOver) return;
        while(board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
            checkPowerUp();
        }
        update();
    }
}
