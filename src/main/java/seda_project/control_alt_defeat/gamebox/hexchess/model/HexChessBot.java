package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HexChessBot {

    public enum Difficulty {
        EASY, MEDIUM, HARD
    }

    private static final Random RNG = new Random();

    public static HexMove chooseMove(HexChessGame game, HexPiece.Color botColor) {
        return chooseMove(game, botColor, Difficulty.MEDIUM);
    }

    public static HexMove chooseMove(HexChessGame game,
            HexPiece.Color botColor,
            Difficulty difficulty) {
        List<HexMove> allLegal = getAllLegalMoves(game, botColor);

        if (allLegal.isEmpty()) {
            return null;
        }

        return switch (difficulty) {
            case EASY -> chooseEasy(allLegal);
            case MEDIUM -> chooseMedium(game, botColor, allLegal);
            case HARD -> chooseHard(game, botColor, allLegal);
        };
    }

    private static HexMove chooseEasy(List<HexMove> allLegal) {
        return allLegal.get(RNG.nextInt(allLegal.size()));
    }

    private static HexMove chooseMedium(HexChessGame game,
            HexPiece.Color botColor,
            List<HexMove> allLegal) {

        HexMove mateInOne = findMateInOne(game, botColor, allLegal);
        if (mateInOne != null)
            return mateInOne;

        if (allLegal.size() == 1)
            return allLegal.get(0);

        List<HexMove> safe = filterOutMateInOneExposure(game, botColor, allLegal);
        List<HexMove> candidates = safe.isEmpty() ? allLegal : safe;

        return candidates.get(RNG.nextInt(candidates.size()));
    }

    private static HexMove chooseHard(HexChessGame game,
            HexPiece.Color botColor,
            List<HexMove> allLegal) {

        HexMove mateInOne = findMateInOne(game, botColor, allLegal);
        if (mateInOne != null)
            return mateInOne;

        if (allLegal.size() == 1)
            return allLegal.get(0);

        List<HexMove> safe = filterOutMateInOneExposure(game, botColor, allLegal);
        List<HexMove> candidates = safe.isEmpty() ? allLegal : safe;

        return scoreBest(game, botColor, candidates);
    }

    private static HexMove scoreBest(HexChessGame game,
            HexPiece.Color botColor,
            List<HexMove> candidates) {
        HexMove best = null;
        int bestScore = Integer.MIN_VALUE;

        for (HexMove move : candidates) {
            int score = 0;

            if (move.isCapture() && move.capturedPiece() != null) {
                score += pieceValue(move.capturedPiece());
            }

            int aq = Math.abs(move.to().q());
            int ar = Math.abs(move.to().r());
            if (aq <= 1 && ar <= 1)
                score += 3;

            HexChessGame afterMove = simulateMove(game, move);
            if (isSquareAttackedBy(afterMove, move.to(), botColor.opposite())) {

                HexPiece moving = game.getBoard().getPiece(move.from());
                if (moving != null)
                    score -= pieceValue(moving) / 2;
            }

            if (score > bestScore || (score == bestScore && RNG.nextBoolean())) {
                bestScore = score;
                best = move;
            }
        }

        return best != null ? best : candidates.get(RNG.nextInt(candidates.size()));
    }

    private static int pieceValue(HexPiece piece) {
        return switch (piece.type()) {
            case QUEEN -> 90;
            case ROOK -> 50;
            case BISHOP -> 30;
            case KNIGHT -> 30;
            case PAWN -> 10;
            case KING -> 1000;
        };
    }

    private static boolean isSquareAttackedBy(HexChessGame game,
            HexCoord coord,
            HexPiece.Color attacker) {
        for (HexCoord c : game.getBoard().getValidCells()) {
            HexPiece p = game.getBoard().getPiece(c);
            if (p != null && p.color() == attacker) {
                List<HexMove> moves = MoveGenerator.generatePseudoLegalMoves(game.getBoard(), c, game.getLastMove());
                for (HexMove m : moves) {
                    if (m.to().equals(coord))
                        return true;
                }
            }
        }
        return false;
    }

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

    private static boolean resultsInCheckmate(HexChessGame game,
            HexMove move,
            HexPiece.Color colorToCheckmate) {
        HexChessGame copy = simulateMove(game, move);
        return copy.isCheckmate(colorToCheckmate);
    }

    private static List<HexMove> filterOutMateInOneExposure(HexChessGame game,
            HexPiece.Color botColor,
            List<HexMove> moves) {
        HexPiece.Color opponent = botColor.opposite();
        List<HexMove> safe = new ArrayList<>();

        for (HexMove move : moves) {
            HexChessGame afterMove = simulateMove(game, move);
            if (!opponentHasMateInOne(afterMove, opponent)) {
                safe.add(move);
            }
        }
        return safe;
    }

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

    private static HexChessGame simulateMove(HexChessGame original, HexMove move) {
        HexBoard boardCopy = original.getBoard().copy();
        HexPiece piece = boardCopy.getPiece(move.from());

        boardCopy.removePiece(move.from());
        if (move.isPromotion()) {
            boardCopy.setPiece(move.to(), new HexPiece(move.promotionType(), piece.color()));
        } else {
            boardCopy.setPiece(move.to(), piece);
        }

        return new HexChessGame(boardCopy, original.getCurrentTurn().opposite());
    }
}
