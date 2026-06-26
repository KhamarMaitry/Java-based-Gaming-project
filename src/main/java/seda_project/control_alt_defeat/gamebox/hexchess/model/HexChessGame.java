package seda_project.control_alt_defeat.gamebox.hexchess.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HexChessGame {

    public enum GameResult {
        ONGOING,
        CHECKMATE,
        STALEMATE,
        DRAW_50MOVE,
        DRAW_REPETITION,
        DRAW_INSUFFICIENT,
        DRAW_AGREED,
        RESIGN
    }

    private HexBoard board;
    private HexPiece.Color currentTurn;
    private List<HexMove> moveHistory;

    private int halfMoveClock = 0;

    private final Map<String, Integer> positionHistory = new HashMap<>();

    private HexPiece.Color drawOfferedBy = null;

    private GameResult gameResult = GameResult.ONGOING;

    private HexPiece.Color resultWinner = null;

    private double whiteScore = 0.0;
    private double blackScore = 0.0;

    private HexMove lastMove = null;

    public Runnable onStateChanged;

    public HexChessGame() {
        board = new HexBoard();
        board.setupStandardGame();
        currentTurn = HexPiece.Color.WHITE;
        moveHistory = new ArrayList<>();
        recordPosition();
    }

    public HexChessGame(HexBoard board, HexPiece.Color turn) {
        this.board = board;
        this.currentTurn = turn;
        this.moveHistory = new ArrayList<>();
        recordPosition();
    }

    public HexBoard getBoard() {
        return board;
    }

    public HexPiece.Color getCurrentTurn() {
        return currentTurn;
    }

    public GameResult getGameResult() {
        return gameResult;
    }

    public HexPiece.Color getResultWinner() {
        return resultWinner;
    }

    public double getWhiteScore() {
        return whiteScore;
    }

    public double getBlackScore() {
        return blackScore;
    }

    public HexMove getLastMove() {
        return lastMove;
    }

    public HexPiece.Color getDrawOfferedBy() {
        return drawOfferedBy;
    }

    public boolean isGameOver() {
        return gameResult != GameResult.ONGOING;
    }

    public List<HexMove> getMoveHistory() {
        return moveHistory;
    }

    public List<HexMove> getLegalMoves(HexCoord from) {
        List<HexMove> pseudoLegalMoves = MoveGenerator.generatePseudoLegalMoves(board, from, lastMove);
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
        if (isGameOver())
            return false;

        HexPiece piece = board.getPiece(move.from());
        if (piece == null || piece.color() != currentTurn) {
            return false;
        }

        drawOfferedBy = null;

        board.removePiece(move.from());
        if (move.isEnPassant()) {
            int backwardR = currentTurn == HexPiece.Color.WHITE ? -1 : 1;
            board.removePiece(move.to().add(0, backwardR));
        }

        if (move.isPromotion()) {
            board.setPiece(move.to(), new HexPiece(move.promotionType(), currentTurn));
        } else {
            board.setPiece(move.to(), piece);
        }

        lastMove = move;
        moveHistory.add(move);

        if (move.isCapture() || piece.type() == HexPiece.PieceType.PAWN) {
            halfMoveClock = 0;
        } else {
            halfMoveClock++;
        }

        currentTurn = currentTurn.opposite();

        recordPosition();

        checkTerminalConditions();

        if (onStateChanged != null) {
            onStateChanged.run();
        }

        return true;
    }

    private void checkTerminalConditions() {
        if (halfMoveClock >= 100) {
            endGame(GameResult.DRAW_50MOVE, null, 0.5, 0.5);
            return;
        }

        String key = board.boardStateKey() + "|" + currentTurn.name();
        if (positionHistory.getOrDefault(key, 0) >= 3) {
            endGame(GameResult.DRAW_REPETITION, null, 0.5, 0.5);
            return;
        }

        if (isInsufficientMaterial()) {
            endGame(GameResult.DRAW_INSUFFICIENT, null, 0.5, 0.5);
            return;
        }

        boolean inCheck = isInCheck(currentTurn);
        boolean hasLegal = hasAnyLegalMove(currentTurn);

        if (!hasLegal) {
            if (inCheck) {
                HexPiece.Color winner = currentTurn.opposite();
                double ws = winner == HexPiece.Color.WHITE ? 1.0 : 0.0;
                double bs = winner == HexPiece.Color.BLACK ? 1.0 : 0.0;
                endGame(GameResult.CHECKMATE, winner, ws, bs);
            } else {

                HexPiece.Color deliverer = currentTurn.opposite();
                double ws = deliverer == HexPiece.Color.WHITE ? 0.75 : 0.25;
                double bs = deliverer == HexPiece.Color.BLACK ? 0.75 : 0.25;
                endGame(GameResult.STALEMATE, deliverer, ws, bs);
            }
        }
    }

    private void endGame(GameResult result, HexPiece.Color winner,
            double whiteDelta, double blackDelta) {
        gameResult = result;
        resultWinner = winner;
        whiteScore += whiteDelta;
        blackScore += blackDelta;
    }

    public void offerDraw(HexPiece.Color offerer) {
        if (isGameOver())
            return;
        drawOfferedBy = offerer;
        if (onStateChanged != null)
            onStateChanged.run();
    }

    public void acceptDraw() {
        if (drawOfferedBy == null || isGameOver())
            return;
        drawOfferedBy = null;
        endGame(GameResult.DRAW_AGREED, null, 0.5, 0.5);
        if (onStateChanged != null)
            onStateChanged.run();
    }

    public void revokeDraw() {
        drawOfferedBy = null;
    }

    public void resign(HexPiece.Color resigner) {
        if (isGameOver())
            return;
        HexPiece.Color winner = resigner.opposite();
        double ws = winner == HexPiece.Color.WHITE ? 1.0 : 0.0;
        double bs = winner == HexPiece.Color.BLACK ? 1.0 : 0.0;
        endGame(GameResult.RESIGN, winner, ws, bs);
        if (onStateChanged != null)
            onStateChanged.run();
    }

    public void resetGame() {
        resetGame(0.0, 0.0);
    }

    public void resetGame(double whiteCarry, double blackCarry) {
        board = new HexBoard();
        board.setupStandardGame();
        currentTurn = HexPiece.Color.WHITE;
        moveHistory = new ArrayList<>();
        halfMoveClock = 0;
        positionHistory.clear();
        drawOfferedBy = null;
        gameResult = GameResult.ONGOING;
        resultWinner = null;
        lastMove = null;
        whiteScore = whiteCarry;
        blackScore = blackCarry;
        recordPosition();
        if (onStateChanged != null)
            onStateChanged.run();
    }

    public boolean isInCheck(HexPiece.Color color) {
        HexCoord kingPos = board.findKing(color);
        if (kingPos == null)
            return false;

        HexPiece.Color oppColor = color.opposite();
        for (HexCoord coord : board.getValidCells()) {
            HexPiece p = board.getPiece(coord);
            if (p != null && p.color() == oppColor) {
                List<HexMove> pseudoMoves = MoveGenerator.generatePseudoLegalMoves(board, coord, lastMove);
                for (HexMove m : pseudoMoves) {
                    if (m.to().equals(kingPos))
                        return true;
                }
            }
        }
        return false;
    }

    public boolean isCheckmate(HexPiece.Color color) {
        return !isGameOver() && isInCheck(color) && !hasAnyLegalMove(color);
    }

    public boolean isStalemate(HexPiece.Color color) {
        return !isGameOver() && !isInCheck(color) && !hasAnyLegalMove(color);
    }

    private boolean hasAnyLegalMove(HexPiece.Color color) {
        for (HexCoord coord : board.getValidCells()) {
            HexPiece p = board.getPiece(coord);
            if (p != null && p.color() == color) {
                if (!getLegalMoves(coord).isEmpty())
                    return true;
            }
        }
        return false;
    }

    private boolean leavesKingInCheck(HexMove move) {
        HexPiece.Color color = currentTurn;
        HexPiece movedPiece = board.getPiece(move.from());
        HexPiece capturedPiece = board.getPiece(move.to());

        HexCoord epCapturedLoc = null;
        HexPiece epCapturedPiece = null;
        if (move.isEnPassant()) {
            int backwardR = currentTurn == HexPiece.Color.WHITE ? -1 : 1;
            epCapturedLoc = move.to().add(0, backwardR);
            epCapturedPiece = board.getPiece(epCapturedLoc);
            board.removePiece(epCapturedLoc);
        }

        board.removePiece(move.from());
        board.setPiece(move.to(), movedPiece);

        boolean inCheck = isInCheck(color);

        board.setPiece(move.from(), movedPiece);
        board.setPiece(move.to(), capturedPiece);

        if (move.isEnPassant()) {
            board.setPiece(epCapturedLoc, epCapturedPiece);
        }

        return inCheck;
    }

    private boolean isInsufficientMaterial() {
        Map<HexCoord, HexPiece> pieces = board.getPieces();
        long total = pieces.size();
        if (total > 4)
            return false;

        long whiteCount = pieces.values().stream().filter(p -> p.color() == HexPiece.Color.WHITE).count();
        long blackCount = pieces.values().stream().filter(p -> p.color() == HexPiece.Color.BLACK).count();

        if (total == 2)
            return true;

        if (total == 3) {
            boolean hasWeakPiece = pieces.values().stream()
                    .anyMatch(p -> p.type() == HexPiece.PieceType.BISHOP || p.type() == HexPiece.PieceType.KNIGHT);
            return hasWeakPiece;
        }

        if (total == 4 && whiteCount == 2 && blackCount == 2) {
            long whiteBishops = pieces.values().stream()
                    .filter(p -> p.color() == HexPiece.Color.WHITE && p.type() == HexPiece.PieceType.BISHOP).count();
            long blackBishops = pieces.values().stream()
                    .filter(p -> p.color() == HexPiece.Color.BLACK && p.type() == HexPiece.PieceType.BISHOP).count();
            return whiteBishops == 1 && blackBishops == 1;
        }

        return false;
    }

    private void recordPosition() {
        String key = board.boardStateKey() + "|" + currentTurn.name();
        positionHistory.merge(key, 1, Integer::sum);
    }
}
