package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.Objects;

/**
 * Axial coordinate (q, r) for the Glinski hexagonal chess board.
 * Valid cells satisfy: |q| <= 5, |r| <= 5, |q+r| <= 5  (91 cells total).
 *
 * Coordinate convention (flat-top hexagons):
 *   Screen pixel: cx = centerX + size*1.5*q
 *                 cy = centerY - size*sqrt(3)*(r + q*0.5)
 *   => White pieces start at small r (bottom of screen), Black at large r (top).
 */
public record HexCoord(int q, int r) {

    // ── 6 orthogonal (Rook) directions ──────────────────────────────────────
    public static final int[][] ROOK_DIRS = {
        { 1,  0}, {-1,  0},
        { 0,  1}, { 0, -1},
        { 1, -1}, {-1,  1}
    };

    // ── 6 diagonal (Bishop) directions ──────────────────────────────────────
    // These keep the cell colour constant (verified: (q-r) mod 3 is preserved).
    public static final int[][] BISHOP_DIRS = {
        { 1,  1}, {-1, -1},
        { 2, -1}, {-2,  1},
        { 1, -2}, {-1,  2}
    };

    // ── 12 Knight jump offsets ───────────────────────────────────────────────
    // Computed as 2*Di + D(i±1) for each rook direction Di.
    public static final int[][] KNIGHT_JUMPS = {
        { 2,  1}, { 3, -1},
        { 1,  2}, {-1,  3},
        {-2,  3}, {-3,  2},
        {-3,  1}, {-2, -1},
        {-1, -2}, { 1, -3},
        { 2, -3}, { 3, -2}
    };

    /** Returns a new coordinate offset by (dq, dr). */
    public HexCoord add(int dq, int dr) {
        return new HexCoord(q + dq, r + dr);
    }

    /** True if this cell lies within the Glinski 91-cell board. */
    public boolean isValid() {
        return Math.abs(q) <= 5 && Math.abs(r) <= 5 && Math.abs(q + r) <= 5;
    }

    /**
     * Three-coloring of the hex grid: returns 0, 1, or 2.
     * Bishops stay on one colour throughout the game.
     * Formula: ((q - r) % 3 + 3) % 3
     */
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
