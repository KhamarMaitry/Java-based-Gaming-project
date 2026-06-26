package seda_project.control_alt_defeat.gamebox.hexchess.model;

public record HexMove(
        HexCoord from,
        HexCoord to,
        boolean isCapture,
        HexPiece capturedPiece,
        boolean isPromotion,
        HexPiece.PieceType promotionType,
        boolean isEnPassant) {

    public HexMove(HexCoord from, HexCoord to) {
        this(from, to, false, null, false, null, false);
    }

    public HexMove(HexCoord from, HexCoord to, HexPiece capturedPiece) {
        this(from, to, true, capturedPiece, false, null, false);
    }

    public HexMove(HexCoord from, HexCoord to, boolean isCapture, HexPiece capturedPiece,
            HexPiece.PieceType promotionType) {
        this(from, to, isCapture, capturedPiece, true, promotionType, false);
    }

    public HexMove(HexCoord from, HexCoord to, HexPiece capturedPiece, boolean isEnPassant) {
        this(from, to, true, capturedPiece, false, null, isEnPassant);
    }
}
