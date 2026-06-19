package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public class HexBoard {
    private final Map<HexCoord, HexPiece> pieces = new HashMap<>();
    private final Set<HexCoord> validCells = new HashSet<>();

    public HexBoard() {
        // Initialize the 91 valid cells
        for (int q = -5; q <= 5; q++) {
            for (int r = -5; r <= 5; r++) {
                HexCoord c = new HexCoord(q, r);
                if (c.isValid()) {
                    validCells.add(c);
                }
            }
        }
    }

    public void setupStandardGame() {
        pieces.clear();

        placeWhiteSetup();

        placeBlackSetup();
    }

    private void placeWhiteSetup() {
        HexPiece.Color w = HexPiece.Color.WHITE;

        // King & Queen
        pieces.put(new HexCoord(1, -5), new HexPiece(HexPiece.PieceType.KING, w)); // g1
        pieces.put(new HexCoord(-1, -4), new HexPiece(HexPiece.PieceType.QUEEN, w)); // e1

        // Rooks
        pieces.put(new HexCoord(-3, -2), new HexPiece(HexPiece.PieceType.ROOK, w)); // c1
        pieces.put(new HexCoord(3, -5), new HexPiece(HexPiece.PieceType.ROOK, w)); // i1

        // Knights
        pieces.put(new HexCoord(-2, -3), new HexPiece(HexPiece.PieceType.KNIGHT, w)); // d1
        pieces.put(new HexCoord(2, -5), new HexPiece(HexPiece.PieceType.KNIGHT, w)); // h1

        // Bishops
        pieces.put(new HexCoord(0, -5), new HexPiece(HexPiece.PieceType.BISHOP, w)); // f1
        pieces.put(new HexCoord(0, -4), new HexPiece(HexPiece.PieceType.BISHOP, w)); // f2
        pieces.put(new HexCoord(0, -3), new HexPiece(HexPiece.PieceType.BISHOP, w)); // f3

        // Pawns
        pieces.put(new HexCoord(-4, -1), new HexPiece(HexPiece.PieceType.PAWN, w)); // b1
        pieces.put(new HexCoord(-3, -1), new HexPiece(HexPiece.PieceType.PAWN, w)); // c2
        pieces.put(new HexCoord(-2, -1), new HexPiece(HexPiece.PieceType.PAWN, w)); // d3
        pieces.put(new HexCoord(-1, -1), new HexPiece(HexPiece.PieceType.PAWN, w)); // e4
        pieces.put(new HexCoord(0, -1), new HexPiece(HexPiece.PieceType.PAWN, w)); // f5
        pieces.put(new HexCoord(1, -2), new HexPiece(HexPiece.PieceType.PAWN, w)); // g4
        pieces.put(new HexCoord(2, -3), new HexPiece(HexPiece.PieceType.PAWN, w)); // h3
        pieces.put(new HexCoord(3, -4), new HexPiece(HexPiece.PieceType.PAWN, w)); // i2
        pieces.put(new HexCoord(4, -5), new HexPiece(HexPiece.PieceType.PAWN, w)); // k1
    }

    private void placeBlackSetup() {
        HexPiece.Color b = HexPiece.Color.BLACK;

        // King & Queen
        pieces.put(new HexCoord(1, 4), new HexPiece(HexPiece.PieceType.KING, b)); // g10
        pieces.put(new HexCoord(-1, 5), new HexPiece(HexPiece.PieceType.QUEEN, b)); // e10

        // Rooks
        pieces.put(new HexCoord(-3, 5), new HexPiece(HexPiece.PieceType.ROOK, b)); // c8
        pieces.put(new HexCoord(3, 2), new HexPiece(HexPiece.PieceType.ROOK, b)); // i8

        // Knights
        pieces.put(new HexCoord(-2, 5), new HexPiece(HexPiece.PieceType.KNIGHT, b)); // d9
        pieces.put(new HexCoord(2, 3), new HexPiece(HexPiece.PieceType.KNIGHT, b)); // h9

        // Bishops
        pieces.put(new HexCoord(0, 3), new HexPiece(HexPiece.PieceType.BISHOP, b)); // f9
        pieces.put(new HexCoord(0, 4), new HexPiece(HexPiece.PieceType.BISHOP, b)); // f10
        pieces.put(new HexCoord(0, 5), new HexPiece(HexPiece.PieceType.BISHOP, b)); // f11

        // Pawns
        pieces.put(new HexCoord(-4, 5), new HexPiece(HexPiece.PieceType.PAWN, b)); // b7
        pieces.put(new HexCoord(-3, 4), new HexPiece(HexPiece.PieceType.PAWN, b)); // c7
        pieces.put(new HexCoord(-2, 3), new HexPiece(HexPiece.PieceType.PAWN, b)); // d7
        pieces.put(new HexCoord(-1, 2), new HexPiece(HexPiece.PieceType.PAWN, b)); // e7
        pieces.put(new HexCoord(0, 1), new HexPiece(HexPiece.PieceType.PAWN, b)); // f7
        pieces.put(new HexCoord(1, 1), new HexPiece(HexPiece.PieceType.PAWN, b)); // g7
        pieces.put(new HexCoord(2, 1), new HexPiece(HexPiece.PieceType.PAWN, b)); // h7
        pieces.put(new HexCoord(3, 1), new HexPiece(HexPiece.PieceType.PAWN, b)); // i7
        pieces.put(new HexCoord(4, 1), new HexPiece(HexPiece.PieceType.PAWN, b)); // k7
    }

    public HexPiece getPiece(HexCoord coord) {
        return pieces.get(coord);
    }

    public void setPiece(HexCoord coord, HexPiece piece) {
        if (piece == null) {
            pieces.remove(coord);
        } else {
            pieces.put(coord, piece);
        }
    }

    public void removePiece(HexCoord coord) {
        pieces.remove(coord);
    }

    public boolean isValidCell(HexCoord coord) {
        return validCells.contains(coord);
    }

    public boolean isEmpty(HexCoord coord) {
        return isValidCell(coord) && !pieces.containsKey(coord);
    }

    public Map<HexCoord, HexPiece> getPieces() {
        return pieces;
    }

    public Set<HexCoord> getValidCells() {
        return validCells;
    }

    public HexCoord findKing(HexPiece.Color color) {
        for (Map.Entry<HexCoord, HexPiece> entry : pieces.entrySet()) {
            if (entry.getValue().type() == HexPiece.PieceType.KING && entry.getValue().color() == color) {
                return entry.getKey();
            }
        }
        return null;
    }

    public HexBoard copy() {
        HexBoard b = new HexBoard();
        b.pieces.putAll(this.pieces);
        return b;
    }

    public String boardStateKey() {
        StringBuilder sb = new StringBuilder();
        pieces.entrySet().stream()
                .sorted(java.util.Comparator.comparingInt((Map.Entry<HexCoord, HexPiece> e) -> e.getKey().q())
                        .thenComparingInt(e -> e.getKey().r()))
                .forEach(e -> {
                    HexCoord c = e.getKey();
                    HexPiece p = e.getValue();
                    sb.append(c.q()).append(',').append(c.r()).append(':')
                            .append(p.color().name().charAt(0)).append(p.type().name().charAt(0)).append(';');
                });
        return sb.toString();
    }
}
