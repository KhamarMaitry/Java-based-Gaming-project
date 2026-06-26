package seda_project.control_alt_defeat.gamebox.hexchess.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import seda_project.control_alt_defeat.gamebox.hexchess.model.*;

import java.io.IOException;
import java.util.*;

public class HexChessSetupController {

    @FXML private Canvas boardCanvas;
    @FXML private Canvas paletteCanvas;
    @FXML private Label  phaseLabel;
    @FXML private Label  validationLabel;
    @FXML private Label  countsLabel;

    private static final double HEX_SIZE   = 28.0;
    private static final double PAL_ICON_W = 60.0;
    private static final double PAL_ICON_H = 72.0;

    private static final HexPiece.PieceType[] PALETTE_ORDER = {
        HexPiece.PieceType.KING,
        HexPiece.PieceType.QUEEN,
        HexPiece.PieceType.ROOK,
        HexPiece.PieceType.BISHOP,
        HexPiece.PieceType.KNIGHT,
        HexPiece.PieceType.PAWN
    };

    private String player1Name = "White";
    private String player2Name = "Black";
    private boolean botMode = false;
    private HexChessBot.Difficulty botDifficulty =
            HexChessBot.Difficulty.MEDIUM;


    private HexBoard board;
    private HexPiece.Color currentSide = HexPiece.Color.WHITE;
    private HexPiece.PieceType dragPieceType = null;
    private HexCoord dragSourceCoord = null;
    private double dragX, dragY;

    public void initSetup(String p1Name, String p2Name) {
        this.player1Name = p1Name;
        this.player2Name = p2Name;
        this.botMode = false;
        this.board = new HexBoard();
        this.currentSide = HexPiece.Color.WHITE;
        refreshUI();
    }

    /**
     * Initialise the setup screen in Bot Mode.
     * The player places pieces for BOTH sides; White is human, Black is bot.
     */
    public void initSetup(String p1Name,
            HexChessBot.Difficulty difficulty) {
        this.player1Name = p1Name;
        this.botDifficulty = (difficulty != null)
                ? difficulty
                : HexChessBot.Difficulty.MEDIUM;
        String diffLabel = switch (this.botDifficulty) {
            case EASY   -> "Bot (Easy)";
            case MEDIUM -> "Bot (Medium)";
            case HARD   -> "Bot (Hard)";
        };
        this.player2Name = diffLabel;
        this.botMode = true;
        this.board = new HexBoard();
        this.currentSide = HexPiece.Color.WHITE;
        refreshUI();
    }

    @FXML
    public void initialize() {

    }

    @FXML
    public void onReadyClick() {
        String err = validateCurrentSide();
        if (err != null) {
            showError(err);
            return;
        }

        if (currentSide == HexPiece.Color.WHITE) {
            currentSide = HexPiece.Color.BLACK;
            dragPieceType = null;
            dragSourceCoord = null;
            validationLabel.setText("");
            refreshUI();
        } else {

            String finalErr = validateFinalBoard();
            if (finalErr != null) {
                showError(finalErr);
                return;
            }
            launchGame();
        }
    }

    @FXML
    public void onClearClick() {

        List<HexCoord> toRemove = new ArrayList<>();
        for (HexCoord c : board.getValidCells()) {
            HexPiece p = board.getPiece(c);
            if (p != null && p.color() == currentSide) toRemove.add(c);
        }
        for (HexCoord c : toRemove) board.removePiece(c);
        dragPieceType = null;
        dragSourceCoord = null;
        validationLabel.setText("");
        refreshUI();
    }

    @FXML
    public void onBackClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessLobby.fxml"));
            Parent root = loader.load();
            boardCanvas.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onBoardMousePressed(MouseEvent e) {
        double cx = boardCanvas.getWidth() / 2;
        double cy = boardCanvas.getHeight() / 2;
        HexCoord coord = pixelToHex(e.getX() - cx, e.getY() - cy);

        if (!board.isValidCell(coord)) return;

        HexPiece piece = board.getPiece(coord);
        if (piece != null && piece.color() == currentSide) {
            dragPieceType = piece.type();
            dragSourceCoord = coord;
            board.removePiece(coord);
            dragX = e.getX();
            dragY = e.getY();
            drawAll();
        }
    }

    @FXML
    public void onBoardMouseDragged(MouseEvent e) {
        if (dragPieceType == null) return;
        dragX = e.getX();
        dragY = e.getY();
        drawAll();
    }

    @FXML
    public void onBoardMouseReleased(MouseEvent e) {
        if (dragPieceType == null) return;

        double cx = boardCanvas.getWidth() / 2;
        double cy = boardCanvas.getHeight() / 2;
        HexCoord target = pixelToHex(e.getX() - cx, e.getY() - cy);

        if (board.isValidCell(target) && board.getPiece(target) == null) {
            board.setPiece(target, new HexPiece(dragPieceType, currentSide));
        } else if (dragSourceCoord != null) {
            board.setPiece(dragSourceCoord, new HexPiece(dragPieceType, currentSide));
        }

        dragPieceType = null;
        dragSourceCoord = null;
        validationLabel.setText("");
        refreshUI();
    }

    @FXML
    public void onPaletteMousePressed(MouseEvent e) {
        int row = (int)(e.getY() / PAL_ICON_H);
        if (row < 0 || row >= PALETTE_ORDER.length) return;
        HexPiece.PieceType type = PALETTE_ORDER[row];

        if (!canAddPiece(type)) {
            showError(limitErrorMessage(type));
            return;
        }

        dragPieceType = type;
        dragSourceCoord = null;
        double paletteX = e.getSceneX();
        double paletteY = e.getSceneY();
        double boardSceneX = boardCanvas.localToScene(0, 0).getX();
        double boardSceneY = boardCanvas.localToScene(0, 0).getY();
        dragX = paletteX - boardSceneX;
        dragY = paletteY - boardSceneY;
        drawAll();
    }

    @FXML
    public void onPaletteMouseDragged(MouseEvent e) {
        if (dragPieceType == null) return;
        double boardSceneX = boardCanvas.localToScene(0, 0).getX();
        double boardSceneY = boardCanvas.localToScene(0, 0).getY();
        dragX = e.getSceneX() - boardSceneX;
        dragY = e.getSceneY() - boardSceneY;
        drawAll();
    }

    @FXML
    public void onPaletteMouseReleased(MouseEvent e) {
        if (dragPieceType == null) return;
        double boardSceneX = boardCanvas.localToScene(0, 0).getX();
        double boardSceneY = boardCanvas.localToScene(0, 0).getY();
        double bx = e.getSceneX() - boardSceneX;
        double by = e.getSceneY() - boardSceneY;

        double cx = boardCanvas.getWidth() / 2;
        double cy = boardCanvas.getHeight() / 2;
        HexCoord target = pixelToHex(bx - cx, by - cy);

        if (board.isValidCell(target) && board.getPiece(target) == null) {
            board.setPiece(target, new HexPiece(dragPieceType, currentSide));
            validationLabel.setText("");
        }

        dragPieceType = null;
        dragSourceCoord = null;
        refreshUI();
    }

    private Map<HexPiece.PieceType, Integer> countSidePieces(HexPiece.Color side) {
        Map<HexPiece.PieceType, Integer> map = new EnumMap<>(HexPiece.PieceType.class);
        for (HexPiece.PieceType t : HexPiece.PieceType.values()) map.put(t, 0);
        for (HexCoord c : board.getValidCells()) {
            HexPiece p = board.getPiece(c);
            if (p != null && p.color() == side) map.merge(p.type(), 1, Integer::sum);
        }
        return map;
    }

    private int promotionSlotsUsed(Map<HexPiece.PieceType, Integer> counts) {
        int q = Math.max(0, counts.get(HexPiece.PieceType.QUEEN)  - 1);
        int r = Math.max(0, counts.get(HexPiece.PieceType.ROOK)   - 2);
        int b = Math.max(0, counts.get(HexPiece.PieceType.BISHOP) - 3);
        int n = Math.max(0, counts.get(HexPiece.PieceType.KNIGHT) - 2);
        return q + r + b + n;
    }

    private int promotionPool(Map<HexPiece.PieceType, Integer> counts) {
        return 9 - counts.get(HexPiece.PieceType.PAWN);
    }

    private int totalPieces(Map<HexPiece.PieceType, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    private boolean canAddPiece(HexPiece.PieceType type) {
        Map<HexPiece.PieceType, Integer> counts = countSidePieces(currentSide);

        if (type == HexPiece.PieceType.KING) return counts.get(HexPiece.PieceType.KING) < 1;
        if (type == HexPiece.PieceType.PAWN) return counts.get(HexPiece.PieceType.PAWN) < 9;

        if (totalPieces(counts) >= 18) return false;

        int pool = promotionPool(counts);
        int used = promotionSlotsUsed(counts);

        counts.merge(type, 1, Integer::sum);
        int newUsed = promotionSlotsUsed(counts);
        return newUsed <= pool;
    }

    private String limitErrorMessage(HexPiece.PieceType type) {
        return switch (type) {
            case KING   -> "Each side can only have 1 King.";
            case PAWN   -> "Maximum 9 Pawns per side.";
            case QUEEN  -> "Cannot add more Queens – promotion pool exhausted.";
            case ROOK   -> "Cannot add more Rooks – promotion pool exhausted.";
            case BISHOP -> "Cannot add more Bishops – promotion pool exhausted.";
            case KNIGHT -> "Cannot add more Knights – promotion pool exhausted.";
        };
    }

    private String validateCurrentSide() {
        Map<HexPiece.PieceType, Integer> counts = countSidePieces(currentSide);

        if (counts.get(HexPiece.PieceType.KING) != 1)
            return (currentSide == HexPiece.Color.WHITE ? "White" : "Black") + " must have exactly 1 King.";

        if (counts.get(HexPiece.PieceType.PAWN) > 9)
            return "Maximum 9 Pawns per side.";

        int pool = promotionPool(counts);
        if (pool < 0) return "Too many Pawns (max 9).";

        int used = promotionSlotsUsed(counts);
        if (used > pool)
            return "Too many promoted pieces. Reduce Queens/Rooks/Bishops/Knights or remove Pawns.";

        int total = totalPieces(counts);
        if (total < 1 || total > 18)
            return "Total pieces must be between 1 and 18.";

        return null;
    }

    private String validateFinalBoard() {

        String blackErr = validateForSide(HexPiece.Color.BLACK);
        if (blackErr != null) return "Black: " + blackErr;

        HexCoord wk = board.findKing(HexPiece.Color.WHITE);
        HexCoord bk = board.findKing(HexPiece.Color.BLACK);
        if (wk == null) return "White must have a King on the board.";
        if (bk == null) return "Black must have a King on the board.";

        if (hexDistance(wk, bk) <= 1)
            return "The two Kings cannot be on adjacent cells.";

        HexChessGame tempGame = new HexChessGame(board.copy(), HexPiece.Color.WHITE);
        if (tempGame.isInCheck(HexPiece.Color.BLACK))
            return "Illegal position: Black cannot be in check before White's first move.";

        return null;
    }

    private String validateForSide(HexPiece.Color side) {
        Map<HexPiece.PieceType, Integer> counts = countSidePieces(side);
        String name = side == HexPiece.Color.WHITE ? "White" : "Black";

        if (counts.get(HexPiece.PieceType.KING) != 1)
            return name + " must have exactly 1 King.";
        if (counts.get(HexPiece.PieceType.PAWN) > 9)
            return "Too many Pawns for " + name + ".";

        int pool = promotionPool(counts);
        int used = promotionSlotsUsed(counts);
        if (used > pool)
            return "Too many promoted pieces for " + name + ".";

        int total = totalPieces(counts);
        if (total < 1 || total > 18)
            return "Total pieces for " + name + " must be 1–18.";

        return null;
    }

    private int hexDistance(HexCoord a, HexCoord b) {
        int dq = a.q() - b.q(), dr = a.r() - b.r();
        return (Math.abs(dq) + Math.abs(dr) + Math.abs(dq + dr)) / 2;
    }

    private void launchGame() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HexChessBoard.fxml"));
            Parent root = loader.load();
            HexChessController ctrl = loader.getController();
            if (botMode) {
                ctrl.initCustomBotData(player1Name, board, botDifficulty);
            } else {
                ctrl.initCustomData(player1Name, player2Name, board);
            }
            boardCanvas.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void refreshUI() {
        String side = currentSide == HexPiece.Color.WHITE ? "White" : "Black";
        String name = currentSide == HexPiece.Color.WHITE ? player1Name : player2Name;
        if (botMode) {
            phaseLabel.setText("Custom Bot Mode Setup – " + name + " (" + side + ")");
        } else {
            phaseLabel.setText("Custom Setup – " + name + " (" + side + ")");
        }
        drawAll();
        updateCounts();
    }

    private void drawAll() {
        drawBoard();
        drawPalette();
    }

    private void drawBoard() {
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        double w = boardCanvas.getWidth(), h = boardCanvas.getHeight();
        gc.clearRect(0, 0, w, h);

        double cx = w / 2, cy = h / 2;

        for (HexCoord coord : board.getValidCells()) {
            double hx = cx + HEX_SIZE * 1.5 * coord.q();
            double hy = cy - HEX_SIZE * Math.sqrt(3) * (coord.r() + coord.q() / 2.0);

            Color cellColor = switch (coord.cellColor()) {
                case 1 -> Color.web("#1a1a3a");
                case 0 -> Color.web("#2a2a5a");
                case 2 -> Color.web("#4a4a7a");
                default -> Color.GRAY;
            };
            drawHex(gc, hx, hy, cellColor);

            HexPiece piece = board.getPiece(coord);
            if (piece != null) {
                double opacity = piece.color() == currentSide ? 1.0 : 0.45;
                drawPiece(gc, piece, hx, hy, opacity);
            }
        }

        if (dragPieceType != null) {
            HexPiece ghost = new HexPiece(dragPieceType, currentSide);
            drawPiece(gc, ghost, dragX, dragY, 0.7);
        }
    }

    private void drawPalette() {
        GraphicsContext gc = paletteCanvas.getGraphicsContext2D();
        double w = paletteCanvas.getWidth(), h = paletteCanvas.getHeight();
        gc.clearRect(0, 0, w, h);
        gc.setFill(Color.web("#0a0a1e", 0.85));
        gc.fillRoundRect(0, 0, w, h, 14, 14);

        Map<HexPiece.PieceType, Integer> counts = countSidePieces(currentSide);

        for (int i = 0; i < PALETTE_ORDER.length; i++) {
            HexPiece.PieceType type = PALETTE_ORDER[i];
            double py = i * PAL_ICON_H;
            int cnt = counts.get(type);
            boolean atLimit = !canAddPiece(type);
            gc.setFill(atLimit ? Color.web("#3a1a1a", 0.6) : Color.web("#1a1a3a", 0.5));
            gc.fillRoundRect(4, py + 2, w - 8, PAL_ICON_H - 4, 8, 8);
            HexPiece piece = new HexPiece(type, currentSide);
            gc.setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, 28));
            Color pColor = currentSide == HexPiece.Color.WHITE ? Color.WHITE : Color.web("#cccccc");
            Color pStroke = currentSide == HexPiece.Color.WHITE ? Color.BLACK : Color.web("#333333");
            gc.setFill(atLimit ? Color.web("#666666") : pColor);
            gc.setStroke(pStroke);
            gc.setLineWidth(0.8);
            String sym = pieceSymbol(piece);
            gc.strokeText(sym, 8, py + 36);
            gc.fillText(sym, 8, py + 36);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            gc.setFill(Color.web("#00f2fe"));
            gc.fillText("×" + cnt, 8, py + 56);
            gc.setFont(Font.font("Segoe UI", 10));
            gc.setFill(atLimit ? Color.web("#ff6666") : Color.web("#888888"));
            gc.fillText(maxLabel(type, counts), 8, py + 68);
        }
    }

    private String maxLabel(HexPiece.PieceType type, Map<HexPiece.PieceType, Integer> counts) {
        int pool = promotionPool(counts);
        int used = promotionSlotsUsed(counts);
        int free = pool - used;
        return switch (type) {
            case KING   -> "max 1";
            case PAWN   -> "max 9";
            case QUEEN  -> "max " + (1 + free + Math.max(0, counts.get(HexPiece.PieceType.QUEEN) - 1));
            case ROOK   -> "max " + (2 + free + Math.max(0, counts.get(HexPiece.PieceType.ROOK)   - 2));
            case BISHOP -> "max " + (3 + free + Math.max(0, counts.get(HexPiece.PieceType.BISHOP) - 3));
            case KNIGHT -> "max " + (2 + free + Math.max(0, counts.get(HexPiece.PieceType.KNIGHT) - 2));
        };
    }

    private void updateCounts() {
        Map<HexPiece.PieceType, Integer> counts = countSidePieces(currentSide);
        int total = totalPieces(counts);
        int pool  = promotionPool(counts);
        int used  = promotionSlotsUsed(counts);
        countsLabel.setText(String.format(
            "Total: %d/18  Pawns: %d/9  Promo slots: %d/%d",
            total, counts.get(HexPiece.PieceType.PAWN), used, pool));
    }

    private void drawHex(GraphicsContext gc, double cx, double cy, Color fill) {
        gc.setFill(fill);
        fillHex(gc, cx, cy);
        gc.setStroke(Color.web("#555555"));
        gc.setLineWidth(1);
        strokeHex(gc, cx, cy);
    }

    private void fillHex(GraphicsContext gc, double cx, double cy) {
        double[] xp = new double[6], yp = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(60 * i);
            xp[i] = cx + HEX_SIZE * Math.cos(ang);
            yp[i] = cy + HEX_SIZE * Math.sin(ang);
        }
        gc.fillPolygon(xp, yp, 6);
    }

    private void strokeHex(GraphicsContext gc, double cx, double cy) {
        double[] xp = new double[6], yp = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(60 * i);
            xp[i] = cx + HEX_SIZE * Math.cos(ang);
            yp[i] = cy + HEX_SIZE * Math.sin(ang);
        }
        gc.strokePolygon(xp, yp, 6);
    }

    private void drawPiece(GraphicsContext gc, HexPiece piece, double cx, double cy, double opacity) {
        String sym = pieceSymbol(piece);
        gc.setGlobalAlpha(opacity);
        gc.setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, 30));
        gc.setFill(piece.color() == HexPiece.Color.WHITE ? Color.WHITE : Color.web("#cccccc"));
        gc.setStroke(piece.color() == HexPiece.Color.WHITE ? Color.BLACK : Color.web("#333333"));
        gc.setLineWidth(1.0);
        gc.strokeText(sym, cx - 14, cy + 11);
        gc.fillText(sym, cx - 14, cy + 11);
        gc.setGlobalAlpha(1.0);
    }

    private String pieceSymbol(HexPiece piece) {
        return switch (piece.type()) {
            case KING   -> piece.color() == HexPiece.Color.WHITE ? "♔" : "♚";
            case QUEEN  -> piece.color() == HexPiece.Color.WHITE ? "♕" : "♛";
            case ROOK   -> piece.color() == HexPiece.Color.WHITE ? "♖" : "♜";
            case BISHOP -> piece.color() == HexPiece.Color.WHITE ? "♗" : "♝";
            case KNIGHT -> piece.color() == HexPiece.Color.WHITE ? "♘" : "♞";
            case PAWN   -> piece.color() == HexPiece.Color.WHITE ? "♙" : "♟";
        };
    }

    private HexCoord pixelToHex(double x, double y) {
        double yNeg = -y;
        double qFrac = (2.0 / 3.0 * x) / HEX_SIZE;
        double rFrac = (-1.0 / 3.0 * x + Math.sqrt(3) / 3.0 * yNeg) / HEX_SIZE;
        return hexRound(qFrac, rFrac, -qFrac - rFrac);
    }

    private HexCoord hexRound(double fq, double fr, double fs) {
        int q = (int) Math.round(fq);
        int r = (int) Math.round(fr);
        int s = (int) Math.round(fs);
        double qd = Math.abs(q - fq), rd = Math.abs(r - fr), sd = Math.abs(s - fs);
        if (qd > rd && qd > sd) q = -r - s;
        else if (rd > sd)       r = -q - s;
        return new HexCoord(q, r);
    }

    private void showError(String msg) {
        validationLabel.setText("⚠ " + msg);
        validationLabel.setStyle("-fx-text-fill: #ff6666; -fx-font-weight: bold;");
    }
}