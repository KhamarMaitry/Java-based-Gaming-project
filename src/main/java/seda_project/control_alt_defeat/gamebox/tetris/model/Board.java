package seda_project.control_alt_defeat.gamebox.tetris.model;

import javafx.scene.paint.Color;

public class Board {
    public static final int WIDTH = 10;
    public static final int MAX_HEIGHT = 40;
    public int height = 20;
    private Color[][] grid = new Color[MAX_HEIGHT][WIDTH];

    public Color[][] getGrid() { return grid; }

    public boolean isValid(Piece piece, int newX, int newY) {
        for (Piece.Point p : piece.blocks) {
            int x = newX + p.x();
            int y = newY + p.y();
            if (x < 0 || x >= WIDTH || y >= height) return false;
            if (y >= 0 && grid[y][x] != null) return false;
        }
        return true;
    }

    public void place(Piece piece) {
        for (Piece.Point p : piece.blocks) {
            int x = piece.x + p.x();
            int y = piece.y + p.y();
            if (y >= 0 && y < height && x >= 0 && x < WIDTH) {
                grid[y][x] = piece.shapeData.color;
            }
        }
    }

    public int clearLines() {
        int linesCleared = 0;
        for (int y = height - 1; y >= 0; y--) {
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

    public void growBoard() {
        if (height < MAX_HEIGHT) {
            height++;
            // Shift all blocks down by 1 so they stay at the bottom
            for (int y = height - 1; y > 0; y--) {
                System.arraycopy(grid[y - 1], 0, grid[y], 0, WIDTH);
            }
            for (int x = 0; x < WIDTH; x++) {
                grid[0][x] = null;
            }
        }
    }

    public void shrinkBoard() {
        if (height > 5) {
            // Shift all blocks up by 1
            for (int y = 0; y < height - 1; y++) {
                System.arraycopy(grid[y + 1], 0, grid[y], 0, WIDTH);
            }
            for (int x = 0; x < WIDTH; x++) {
                grid[height - 1][x] = null;
            }
            height--;
        }
    }
}

