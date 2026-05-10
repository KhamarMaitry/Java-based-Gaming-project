package seda_project.control_alt_defeat.gamebox.tetris.model;

import java.util.Random;

public class TetrisGame {
    public Board board;
    public Piece currentPiece;
    public int score;
    public boolean gameOver;
    private Random random = new Random();

    public TetrisGame() {
        board = new Board();
        spawnPiece();
    }

    public void spawnPiece() {
        Tetromino[] types = Tetromino.values();
        currentPiece = new Piece(types[random.nextInt(types.length)]);
        currentPiece.x = Board.WIDTH / 2;
        currentPiece.y = 0;
        if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
            gameOver = true;
        }
    }

    public void update() {
        if (gameOver) return;
        if (board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
        } else {
            board.place(currentPiece);
            int lines = board.clearLines();
            score += lines * 100;
            spawnPiece();
        }
    }

    public void moveLeft() {
        if (!gameOver && board.isValid(currentPiece, currentPiece.x - 1, currentPiece.y)) {
            currentPiece.x--;
        }
    }

    public void moveRight() {
        if (!gameOver && board.isValid(currentPiece, currentPiece.x + 1, currentPiece.y)) {
            currentPiece.x++;
        }
    }

    public void rotate() {
        if (!gameOver) {
            currentPiece.rotate();
            if (!board.isValid(currentPiece, currentPiece.x, currentPiece.y)) {
                currentPiece.rotateBack();
            }
        }
    }
    
    public void drop() {
        if (gameOver) return;
        while(board.isValid(currentPiece, currentPiece.x, currentPiece.y + 1)) {
            currentPiece.y++;
        }
        update();
    }
}
