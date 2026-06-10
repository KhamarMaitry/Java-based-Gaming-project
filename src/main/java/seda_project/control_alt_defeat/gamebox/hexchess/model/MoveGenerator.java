package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.List;

public class MoveGenerator {

    /** Generate pseudo-legal moves for a piece at the given coordinate. */
    public static List<HexMove> generatePseudoLegalMoves(HexBoard board, HexCoord from) {
        List<HexMove> moves = new ArrayList<>();
        HexPiece piece = board.getPiece(from);
        if (piece == null) return moves;

        switch (piece.type()) {
            case KING -> generateKingMoves(board, from, piece, moves);
            case QUEEN -> {
                generateSlidingMoves(board, from, piece, HexCoord.ROOK_DIRS, moves);
                generateSlidingMoves(board, from, piece, HexCoord.BISHOP_DIRS, moves);
            }
            case ROOK -> generateSlidingMoves(board, from, piece, HexCoord.ROOK_DIRS, moves);
            case BISHOP -> generateSlidingMoves(board, from, piece, HexCoord.BISHOP_DIRS, moves);
            case KNIGHT -> generateKnightMoves(board, from, piece, moves);
            case PAWN -> generatePawnMoves(board, from, piece, moves);
        }

        return moves;
    }

    private static void generateSlidingMoves(HexBoard board, HexCoord from, HexPiece piece, int[][] dirs, List<HexMove> moves) {
        for (int[] dir : dirs) {
            HexCoord curr = from.add(dir[0], dir[1]);
            while (board.isValidCell(curr)) {
                HexPiece target = board.getPiece(curr);
                if (target == null) {
                    moves.add(new HexMove(from, curr));
                } else {
                    if (target.color() != piece.color()) {
                        moves.add(new HexMove(from, curr, target));
                    }
                    break; // Blocked
                }
                curr = curr.add(dir[0], dir[1]);
            }
        }
    }

    private static void generateKingMoves(HexBoard board, HexCoord from, HexPiece piece, List<HexMove> moves) {
        int[][] allDirs = new int[12][2];
        System.arraycopy(HexCoord.ROOK_DIRS, 0, allDirs, 0, 6);
        System.arraycopy(HexCoord.BISHOP_DIRS, 0, allDirs, 6, 6);

        for (int[] dir : allDirs) {
            HexCoord curr = from.add(dir[0], dir[1]);
            if (board.isValidCell(curr)) {
                HexPiece target = board.getPiece(curr);
                if (target == null) {
                    moves.add(new HexMove(from, curr));
                } else if (target.color() != piece.color()) {
                    moves.add(new HexMove(from, curr, target));
                }
            }
        }
    }

    private static void generateKnightMoves(HexBoard board, HexCoord from, HexPiece piece, List<HexMove> moves) {
        for (int[] jump : HexCoord.KNIGHT_JUMPS) {
            HexCoord curr = from.add(jump[0], jump[1]);
            if (board.isValidCell(curr)) {
                HexPiece target = board.getPiece(curr);
                if (target == null) {
                    moves.add(new HexMove(from, curr));
                } else if (target.color() != piece.color()) {
                    moves.add(new HexMove(from, curr, target));
                }
            }
        }
    }

    private static void generatePawnMoves(HexBoard board, HexCoord from, HexPiece piece, List<HexMove> moves) {
        int forwardR = piece.color() == HexPiece.Color.WHITE ? 1 : -1;
        
        // 1. Forward step
        HexCoord forward1 = from.add(0, forwardR);
        if (board.isEmpty(forward1)) {
            addPawnMoveOrPromotion(from, forward1, false, null, moves);
            
            // 2. Initial double step
            // For White, starting r is roughly -3, -2, -1. Instead of strict rank check, 
            // we will allow double step if it hasn't moved. We can estimate this based on starting setup, 
            // or we could add 'hasMoved' to piece. For simplicity, we check if it is on its starting rank.
            boolean isStartingRank = false;
            if (piece.color() == HexPiece.Color.WHITE) {
                isStartingRank = (from.q() <= 0 && from.r() == -1) || (from.q() > 0 && from.q() + from.r() == -1);
            } else {
                isStartingRank = (from.q() <= 0 && from.q() + from.r() == 1) || (from.q() > 0 && from.r() == 1);
            }

            if (isStartingRank) {
                HexCoord forward2 = forward1.add(0, forwardR);
                if (board.isEmpty(forward2)) {
                    moves.add(new HexMove(from, forward2));
                }
            }
        }

        // 3. Captures
        // Pawn captures are diagonally forward.
        // In axial, forward-left is (-1, forwardR) and forward-right is (1, forwardR - 1) for white?
        // Wait, orthogonal forward is (0, 1). 
        // The adjacent cells to (0,1) that are "forward" are (-1, 1) and (1, 0).
        // Let's verify: for white, forward is +r. 
        // The two diagonal forwards from (q, r) are (q-1, r+1) and (q+1, r).
        // Let's check: 
        // If forward is (0,1), its neighbors are (-1,1), (1,0) (Rook dirs). 
        // Wait, pawn captures are orthogonal in Hex chess? 
        // "Pawns capture one space obliquely forward (diagonally)" -> Wait!
        // In Hex chess, pawn forward is orthogonal (0, 1).
        // Diagonals in hex are Bishop directions.
        // Forward diagonals for white (towards +r):
        // (-1, 2) ? No, bishop dirs are (+1, +1), (-1, -1), (+2, -1), (-2, +1), (+1, -2), (-1, +2).
        // Which bishop directions go "forward"?
        // Wait, pawn captures to adjacent cells that are "forward-left" and "forward-right".
        // In a flat-top hex grid, moving +r goes down-right visually if we don't adjust axes.
        // Let's use the visual adjacency: the 2 cells adjacent to the forward cell.
        // Forward is (0, forwardR). Adjacent to it, maintaining forward progress, are:
        // (-1, forwardR) and (1, forwardR > 0 ? 0 : 0) ?
        // If White forward is +r (0, 1). Adjacent forward cells are (-1, 1) and (1, 0).
        // If Black forward is -r (0, -1). Adjacent forward cells are (1, -1) and (-1, 0).
        
        HexCoord cap1 = piece.color() == HexPiece.Color.WHITE ? from.add(-1, 1) : from.add(1, -1);
        HexCoord cap2 = piece.color() == HexPiece.Color.WHITE ? from.add(1, 0) : from.add(-1, 0);

        checkPawnCapture(board, from, cap1, piece, moves);
        checkPawnCapture(board, from, cap2, piece, moves);
        
        // En passant is complex, skipping for initial implementation
    }

    private static void checkPawnCapture(HexBoard board, HexCoord from, HexCoord target, HexPiece piece, List<HexMove> moves) {
        if (board.isValidCell(target)) {
            HexPiece tp = board.getPiece(target);
            if (tp != null && tp.color() != piece.color()) {
                addPawnMoveOrPromotion(from, target, true, tp, moves);
            }
        }
    }

    private static void addPawnMoveOrPromotion(HexCoord from, HexCoord to, boolean isCapture, HexPiece target, List<HexMove> moves) {
        // Simple promotion check: reaching the opposite edge
        // In Glinski, reaching a cell where no further forward pawn move is possible.
        // i.e., to.add(0, forwardR) is invalid.
        HexPiece.Color color = isCapture ? (target != null ? target.color().opposite() : HexPiece.Color.WHITE) : HexPiece.Color.WHITE; 
        // We don't have the piece color easily here, but we can check if forward is valid.
        // Actually, we can check based on whether to is at the edge of the board.
        // For simplicity, we just check if (0,1) or (0,-1) is invalid.
        // We'll just pass color implicitly or check both.
        boolean promotion = !new HexCoord(to.q(), to.r() + 1).isValid() || !new HexCoord(to.q(), to.r() - 1).isValid();

        if (promotion) {
            moves.add(new HexMove(from, to, isCapture, target, HexPiece.PieceType.QUEEN));
            moves.add(new HexMove(from, to, isCapture, target, HexPiece.PieceType.ROOK));
            moves.add(new HexMove(from, to, isCapture, target, HexPiece.PieceType.BISHOP));
            moves.add(new HexMove(from, to, isCapture, target, HexPiece.PieceType.KNIGHT));
        } else {
            moves.add(new HexMove(from, to, isCapture, target, false, null, false));
        }
    }
}
