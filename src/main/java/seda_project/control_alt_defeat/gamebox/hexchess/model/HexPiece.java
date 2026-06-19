package seda_project.control_alt_defeat.gamebox.hexchess.model;

public record HexPiece(PieceType type, Color color) {

    public enum PieceType {
        KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN
    }

    public enum Color {
        WHITE, BLACK;

        public Color opposite() {
            return this == WHITE ? BLACK : WHITE;
        }
    }

    @Override
    public String toString() {
        return color.name() + "_" + type.name();
    }
}
