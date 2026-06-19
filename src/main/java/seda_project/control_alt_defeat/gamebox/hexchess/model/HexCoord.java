package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.Objects;

public record HexCoord(int q, int r) {

    public static final int[][] ROOK_DIRS = {
        { 1,  0}, {-1,  0},
        { 0,  1}, { 0, -1},
        { 1, -1}, {-1,  1}
    };

    public static final int[][] BISHOP_DIRS = {
        { 1,  1}, {-1, -1},
        { 2, -1}, {-2,  1},
        { 1, -2}, {-1,  2}
    };

    public static final int[][] KNIGHT_JUMPS = {
        { 2,  1}, { 3, -1},
        { 1,  2}, {-1,  3},
        {-2,  3}, {-3,  2},
        {-3,  1}, {-2, -1},
        {-1, -2}, { 1, -3},
        { 2, -3}, { 3, -2}
    };

    public HexCoord add(int dq, int dr) {
        return new HexCoord(q + dq, r + dr);
    }

    public boolean isValid() {
        return Math.abs(q) <= 5 && Math.abs(r) <= 5 && Math.abs(q + r) <= 5;
    }

    public int cellColor() {
        return ((q - r) % 3 + 3) % 3;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HexCoord c)) return false;
        return q == c.q && r == c.r;
    }

    @Override
    public int hashCode() {
        return Objects.hash(q, r);
    }

    @Override
    public String toString() {
        return "(" + q + "," + r + ")";
    }
}
