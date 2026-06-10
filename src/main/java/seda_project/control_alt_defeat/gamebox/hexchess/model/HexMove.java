package seda_project.control_alt_defeat.gamebox.hexchess.model;

/**
 * Represents a single move in the game.
 */
public record HexMove(
    HexCoord from,
    HexCoord to,
    boolean isCapture,
    HexPiece capturedPiece,
    boolean isPromotion,
    HexPiece.PieceType promotionType,
    boolean isEnPassant
) {
    // Convenience constructor for simple non-capture moves
    public HexMove(HexCoord from, HexCoord to) {
        this(from, to, false, null, false, null, false);
    }

    // Convenience constructor for standard captures
    public HexMove(HexCoord from, HexCoord to, HexPiece capturedPiece) {
        this(from, to, true, capturedPiece, false, null, false);
    }

    // Convenience constructor for promotions
    public HexMove(HexCoord from, HexCoord to, boolean isCapture, HexPiece capturedPiece, HexPiece.PieceType promotionType) {
        this(from, to, isCapture, capturedPiece, true, promotionType, false);
    }
}
