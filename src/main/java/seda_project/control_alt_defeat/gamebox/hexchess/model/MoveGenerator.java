package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.List;

public class MoveGenerator {

    public static List<HexMove> generatePseudoLegalMoves(HexBoard board, HexCoord from, HexMove lastMove) {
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
            case PAWN -> generatePawnMoves(board, from, piece, moves, lastMove);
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

    private static void generatePawnMoves(HexBoard board, HexCoord from, HexPiece piece, List<HexMove> moves, HexMove lastMove) {
        int forwardR = piece.color() == HexPiece.Color.WHITE ? 1 : -1;

        HexCoord forward1 = from.add(0, forwardR);
        if (board.isEmpty(forward1)) {
            addPawnMoveOrPromotion(from, forward1, false, null, moves);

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

        HexCoord cap1 = piece.color() == HexPiece.Color.WHITE ? from.add(-1, 1) : from.add(1, -1);
        HexCoord cap2 = piece.color() == HexPiece.Color.WHITE ? from.add(1, 0) : from.add(-1, 0);

        checkPawnCapture(board, from, cap1, piece, moves);
        checkPawnCapture(board, from, cap2, piece, moves);

        // En Passant check
        if (lastMove != null) {
            HexPiece lastMovedPiece = board.getPiece(lastMove.to());
            if (lastMovedPiece != null && lastMovedPiece.type() == HexPiece.PieceType.PAWN && lastMovedPiece.color() != piece.color()) {
                if (lastMove.from().q() == lastMove.to().q() && Math.abs(lastMove.from().r() - lastMove.to().r()) == 2) {
                    HexCoord passedSquare = new HexCoord(lastMove.from().q(), (lastMove.from().r() + lastMove.to().r()) / 2);

                    if (passedSquare.equals(cap1) || passedSquare.equals(cap2)) {
                        moves.add(new HexMove(from, passedSquare, lastMovedPiece, true));
                    }
                }
            }
        }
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
        HexPiece.Color color = isCapture ? (target != null ? target.color().opposite() : HexPiece.Color.WHITE) : HexPiece.Color.WHITE;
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
