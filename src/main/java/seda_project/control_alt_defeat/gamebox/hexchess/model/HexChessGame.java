package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.List;

public class HexChessGame {
    private HexBoard board;
    private HexPiece.Color currentTurn;
    private List<HexMove> moveHistory;
    
    public Runnable onStateChanged;

    public HexChessGame() {
        board = new HexBoard();
        board.setupStandardGame();
        currentTurn = HexPiece.Color.WHITE;
        moveHistory = new ArrayList<>();
    }

    public HexBoard getBoard() {
        return board;
    }

    public HexPiece.Color getCurrentTurn() {
        return currentTurn;
    }

    public List<HexMove> getLegalMoves(HexCoord from) {
        List<HexMove> pseudoLegalMoves = MoveGenerator.generatePseudoLegalMoves(board, from);
        List<HexMove> legalMoves = new ArrayList<>();

        HexPiece piece = board.getPiece(from);
        if (piece == null || piece.color() != currentTurn) {
            return legalMoves;
        }

        for (HexMove move : pseudoLegalMoves) {
            if (!leavesKingInCheck(move)) {
                legalMoves.add(move);
            }
        }
        return legalMoves;
    }

    public boolean makeMove(HexMove move) {
        HexPiece piece = board.getPiece(move.from());
        if (piece == null || piece.color() != currentTurn) {
            return false;
        }

        // Apply move
        board.removePiece(move.from());
        if (move.isPromotion()) {
            board.setPiece(move.to(), new HexPiece(move.promotionType(), currentTurn));
        } else {
            board.setPiece(move.to(), piece);
        }

        moveHistory.add(move);
        currentTurn = currentTurn.opposite();
        
        if (onStateChanged != null) {
            onStateChanged.run();
        }
        
        return true;
    }

    public boolean isInCheck(HexPiece.Color color) {
        HexCoord kingPos = board.findKing(color);
        if (kingPos == null) return false;

        HexPiece.Color oppColor = color.opposite();
        for (HexCoord coord : board.getValidCells()) {
            HexPiece p = board.getPiece(coord);
            if (p != null && p.color() == oppColor) {
                List<HexMove> pseudoMoves = MoveGenerator.generatePseudoLegalMoves(board, coord);
                for (HexMove m : pseudoMoves) {
                    if (m.to().equals(kingPos)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isCheckmate(HexPiece.Color color) {
        if (!isInCheck(color)) return false;
        return !hasAnyLegalMove(color);
    }

    public boolean isStalemate(HexPiece.Color color) {
        if (isInCheck(color)) return false;
        return !hasAnyLegalMove(color);
    }

    private boolean hasAnyLegalMove(HexPiece.Color color) {
        for (HexCoord coord : board.getValidCells()) {
            HexPiece p = board.getPiece(coord);
            if (p != null && p.color() == color) {
                if (!getLegalMoves(coord).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean leavesKingInCheck(HexMove move) {
        HexPiece.Color color = currentTurn;
        HexPiece movedPiece = board.getPiece(move.from());
        HexPiece capturedPiece = board.getPiece(move.to());

        // Apply temporarily
        board.removePiece(move.from());
        board.setPiece(move.to(), movedPiece);

        boolean inCheck = isInCheck(color);

        // Revert
        board.setPiece(move.from(), movedPiece);
        board.setPiece(move.to(), capturedPiece); // might be null

        return inCheck;
    }
}
