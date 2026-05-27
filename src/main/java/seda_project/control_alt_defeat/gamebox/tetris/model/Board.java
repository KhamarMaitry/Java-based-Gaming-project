package seda_project.control_alt_defeat.gamebox.tetris.model;

import javafx.scene.paint.Color;

public class Board {
    public static final int WIDTH = 10;
    public static final int HEIGHT = 20;
    private Color[][] grid = new Color[HEIGHT][WIDTH];

    public Color[][] getGrid() { return grid; }

    public boolean isValid(Piece piece, int newX, int newY) {
        for (Piece.Point p : piece.blocks) {
            int x = newX + p.x();
            int y = newY + p.y();
            if (x < 0 || x >= WIDTH || y >= HEIGHT) return false;
            if (y >= 0 && grid[y][x] != null) return false;
        }
        return true;
    }

    public void place(Piece piece) {
        for (Piece.Point p : piece.blocks) {
            int x = piece.x + p.x();
            int y = piece.y + p.y();
            if (y >= 0 && y < HEIGHT && x >= 0 && x < WIDTH) {
                grid[y][x] = piece.shapeData.color;
            }
        }
    }

    public int clearLines() {
        int linesCleared = 0;
        for (int y = HEIGHT - 1; y >= 0; y--) {
            boolean full = true;
            for (int x = 0; x < WIDTH; x++) {
                if (grid[y][x] == null) {
                    full = false;
                    break;
                }
            }
            if (full) {
                linesCleared++;
                for (int yy = y; yy > 0; yy--) {
                    System.arraycopy(grid[yy - 1], 0, grid[yy], 0, WIDTH);
                }
                for (int x = 0; x < WIDTH; x++) {
                    grid[0][x] = null;
                }
                y++; // check same line again
            }
        }
        return linesCleared;
    }

    public void addGarbageLine() {
        // Shift all rows up by 1 (row 0 is the top, row HEIGHT-1 is the bottom)
        for (int y = 0; y < HEIGHT - 1; y++) {
            System.arraycopy(grid[y + 1], 0, grid[y], 0, WIDTH);
        }
        
        // Create the new bottom row with exactly one hole
        java.util.Random rand = new java.util.Random();
        int holeCol = rand.nextInt(WIDTH);
        for (int x = 0; x < WIDTH; x++) {
            if (x == holeCol) {
                grid[HEIGHT - 1][x] = null;
            } else {
                grid[HEIGHT - 1][x] = Color.GRAY; // Classic gray garbage block
            }
        }
    }
}

