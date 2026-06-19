package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Simple chess bot for Hexagonal Chess.
 *
 * Priority order when choosing a move:
 *  1. Play a mate-in-one (any move that immediately checkmates the opponent).
 *  2. Avoid moves that allow the opponent to reply with a mate-in-one,
 *     UNLESS there is only one legal move total (then play it regardless).
 *  3. Among the remaining safe moves, pick one at random.
 *
 * All moves returned are guaranteed to be fully legal (no illegal moves played).
 */
public class HexChessBot {

    private static final Random RNG = new Random();

    /**
     * Compute the best move for {@code botColor} given the current game state.
     *
     * @param game     the current game (not modified by this call)
     * @param botColor the side the bot is playing
     * @return the chosen legal {@link HexMove}, or {@code null} if there are none
     */
    public static HexMove chooseMove(HexChessGame game, HexPiece.Color botColor) {
        List<HexMove> allLegal = getAllLegalMoves(game, botColor);

        if (allLegal.isEmpty()) {
            return null;
        }

        // 1 – Look for a move that immediately checkmates the opponent
        HexMove mateInOne = findMateInOne(game, botColor, allLegal);
        if (mateInOne != null) {
            return mateInOne;
        }

        // 2 – If there is only one legal move, play it regardless of consequences
        if (allLegal.size() == 1) {
            return allLegal.get(0);
        }

        // 3 – Filter out moves that allow the opponent to deliver mate in one
        List<HexMove> safeMoves = filterOutMateInOneExposure(game, botColor, allLegal);

        // If every move leads to mate exposure, fall back to the full list
        List<HexMove> candidates = safeMoves.isEmpty() ? allLegal : safeMoves;

        // 4 – Pick a random move from the safe candidates
        return candidates.get(RNG.nextInt(candidates.size()));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Collect every legal move for {@code color} across the whole board.
     */
    private static List<HexMove> getAllLegalMoves(HexChessGame game, HexPiece.Color color) {
        List<HexMove> result = new ArrayList<>();
        for (HexCoord coord : game.getBoard().getValidCells()) {
            HexPiece piece = game.getBoard().getPiece(coord);
            if (piece != null && piece.color() == color) {
                result.addAll(game.getLegalMoves(coord));
            }
        }
        return result;
    }

    /**
     * Returns the first move in {@code moves} that results in the opponent being
     * checkmated, or {@code null} if none exists.
     */
    private static HexMove findMateInOne(HexChessGame game,
                                          HexPiece.Color botColor,
                                          List<HexMove> moves) {
        HexPiece.Color opponent = botColor.opposite();
        for (HexMove move : moves) {
            if (resultsInCheckmate(game, move, opponent)) {
                return move;
            }
        }
        return null;
    }

    /**
     * Simulate {@code move} on a scratch copy of the board and test whether the
     * result is checkmate for {@code colorToCheckmate}.
     */
    private static boolean resultsInCheckmate(HexChessGame game,
                                               HexMove move,
                                               HexPiece.Color colorToCheckmate) {
        HexChessGame copy = simulateMove(game, move);
        return copy.isCheckmate(colorToCheckmate);
    }

    /**
     * From the full list of legal moves, remove any move that lets the opponent
     * deliver checkmate on their next turn.
     */
    private static List<HexMove> filterOutMateInOneExposure(HexChessGame game,
                                                              HexPiece.Color botColor,
                                                              List<HexMove> moves) {
        HexPiece.Color opponent = botColor.opposite();
        List<HexMove> safe = new ArrayList<>();

        for (HexMove move : moves) {
            HexChessGame afterMove = simulateMove(game, move);
            // Check if the opponent can mate us on their next move
            if (!opponentHasMateInOne(afterMove, opponent)) {
                safe.add(move);
            }
        }
        return safe;
    }

    /**
     * After a move has been applied to {@code game}, check whether
     * {@code opponent} has at least one move that checkmates the other side.
     */
    private static boolean opponentHasMateInOne(HexChessGame game, HexPiece.Color opponent) {
        HexPiece.Color us = opponent.opposite();
        List<HexMove> opponentMoves = getAllLegalMoves(game, opponent);
        for (HexMove m : opponentMoves) {
            if (resultsInCheckmate(game, m, us)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Create a deep copy of the game and apply {@code move} to it, returning
     * the resulting game state without affecting the original.
     */
    private static HexChessGame simulateMove(HexChessGame original, HexMove move) {
        // Build a lightweight simulation using the board's copy()
        HexBoard boardCopy = original.getBoard().copy();
        HexPiece piece = boardCopy.getPiece(move.from());

        boardCopy.removePiece(move.from());
        if (move.isPromotion()) {
            boardCopy.setPiece(move.to(), new HexPiece(move.promotionType(), piece.color()));
        } else {
            boardCopy.setPiece(move.to(), piece);
        }

        // Construct a new game from the resulting board snapshot
        HexChessGame simGame = new HexChessGame(boardCopy, original.getCurrentTurn().opposite());
        return simGame;
    }
}
