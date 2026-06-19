package seda_project.control_alt_defeat.gamebox.hexchess.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import seda_project.control_alt_defeat.gamebox.hexchess.model.*;
import seda_project.control_alt_defeat.gamebox.hexchess.network.ChessNetworkManager;
import seda_project.control_alt_defeat.gamebox.hexchess.network.ChessNetworkMessages;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class HexChessController {

    @FXML
    private Canvas boardCanvas;
    @FXML
    private Label player1Label; // White player
    @FXML
    private Label player2Label; // Black player
    @FXML
    private Label statusLabel;
    @FXML
    private Label checkLabel;
    @FXML
    private HBox drawOfferBox; // shown when draw is pending

    private HexChessGame game;
    private String player1Name = "White";
    private String player2Name = "Black";
    private HexCoord selectedCoord = null;
    private List<HexMove> currentLegalMoves = null;

    private final double HEX_SIZE = 24.0;
    private final double HEX_WIDTH = 2 * HEX_SIZE;
    private final double HEX_HEIGHT = Math.sqrt(3) * HEX_SIZE;

    private boolean networked = false;
    private boolean isHost = false;
    private HexPiece.Color myColor = HexPiece.Color.WHITE;
    private ChessNetworkManager net = null;

    public void initData(String p1Name, String p2Name) {
        this.player1Name = p1Name;
        this.player2Name = p2Name;
        this.networked = false;
        startNewGame();
    }

    public void initNetworkData(String localName, String remoteName,
            boolean host, ChessNetworkManager networkManager) {
        this.networked = true;
        this.isHost = host;
        this.myColor = host ? HexPiece.Color.WHITE : HexPiece.Color.BLACK;
        this.net = networkManager;
        this.player1Name = host ? localName : remoteName; // White always player1
        this.player2Name = host ? remoteName : localName; // Black always player2

        setupNetworkListeners();
        startNewGame();
    }

    private void startNewGame() {
        game = new HexChessGame();
        game.onStateChanged = this::updateUI;
        selectedCoord = null;
        currentLegalMoves = null;
        updateUI();
    }

    private void setupNetworkListeners() {
        net.onMessageReceived = msg -> {
            if (msg instanceof ChessNetworkMessages.MoveMessage mm) {
                applyRemoteMove(mm);
            } else if (msg instanceof ChessNetworkMessages.SystemMessage sm) {
                handleSystemMessage(sm);
            }
        };

        net.onDisconnect = reason -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION,
                    "Opponent disconnected.\n" + reason, ButtonType.OK);
            alert.setTitle("Connection Lost");
            alert.showAndWait();
            onMainMenuClick();
        };
    }

    private void applyRemoteMove(ChessNetworkMessages.MoveMessage mm) {
        HexCoord from = new HexCoord(mm.fromQ, mm.fromR);
        HexCoord to = new HexCoord(mm.toQ, mm.toR);

        // Find matching legal move
        List<HexMove> moves = game.getLegalMoves(from);

        selectedCoord = null;
        currentLegalMoves = null;

        for (HexMove m : moves) {
            if (m.to().equals(to)) {
                if (mm.isPromotion && m.isPromotion()) {
                    HexPiece.PieceType pt = HexPiece.PieceType.valueOf(mm.promotionType);
                    HexMove actual = new HexMove(from, to, m.isCapture(), m.capturedPiece(), true, pt, false);
                    game.makeMove(actual);
                } else if (!mm.isPromotion && !m.isPromotion()) {
                    game.makeMove(m);
                }
                break;
            }
        }
    }

    private void handleSystemMessage(ChessNetworkMessages.SystemMessage sm) {
        switch (sm.type) {
            case RESIGN -> {
                // Remote resigned – update game (their side)
                HexPiece.Color remoteColor = myColor.opposite();
                game.resign(remoteColor);
            }
            case OFFER_DRAW -> {
                game.offerDraw(myColor.opposite());
            }
            case ACCEPT_DRAW -> {
                game.acceptDraw();
            }
            case REJECT_DRAW -> {
                game.revokeDraw();
                updateUI();
                showInfo("Draw offer was rejected.");
            }
            default -> {
            }
        }
    }

    private void updateUI() {
        drawBoard();
        updateScoreLabels();
        updateStatusLabel();
        updateDrawOfferPanel();

        if (game.isGameOver()) {
            showGameOverAlert();
        }
    }

    private void updateScoreLabels() {
        String ws = formatScore(game.getWhiteScore());
        String bs = formatScore(game.getBlackScore());
        player1Label.setText(player1Name + " (White)  " + ws);
        player2Label.setText(player2Name + " (Black)  " + bs);
    }

    private String formatScore(double score) {
        if (score == (int) score)
            return String.valueOf((int) score);
        return String.valueOf(score);
    }

    private void updateStatusLabel() {
        if (game.isGameOver()) {
            statusLabel.setText("Game Over");
            statusLabel.setStyle("-fx-text-fill: #ffffff; -fx-border-color: #ffffff;");
            updateCheckLabel();
            return;
        }

        if (game.getCurrentTurn() == HexPiece.Color.WHITE) {
            statusLabel.setText("White's Turn");
            statusLabel.setStyle("-fx-text-fill: #00f2fe; -fx-border-color: #00f2fe;");
        } else {
            statusLabel.setText("Black's Turn");
            statusLabel.setStyle("-fx-text-fill: #ff0844; -fx-border-color: #ff0844;");
        }
        updateCheckLabel();
    }

    private void updateCheckLabel() {
        if (game.isGameOver()) {
            switch (game.getGameResult()) {
                case CHECKMATE -> checkLabel.setText("CHECKMATE! " + game.getResultWinner() + " Wins!");
                case STALEMATE -> checkLabel.setText("STALEMATE!");
                case DRAW_50MOVE -> checkLabel.setText("Draw – 50 Move Rule");
                case DRAW_REPETITION -> checkLabel.setText("Draw – Threefold Repetition");
                case DRAW_INSUFFICIENT -> checkLabel.setText("Draw – Insufficient Material");
                case DRAW_AGREED -> checkLabel.setText("Draw – Agreed");
                case RESIGN -> checkLabel.setText(game.getResultWinner() + " wins by Resignation!");
                default -> checkLabel.setText("");
            }
        } else if (game.isInCheck(game.getCurrentTurn())) {
            checkLabel.setText("CHECK!");
        } else {
            checkLabel.setText("");
        }
    }

    private void updateDrawOfferPanel() {
        if (drawOfferBox == null)
            return;
        HexPiece.Color offered = game.getDrawOfferedBy();
        boolean show = (offered != null) && !game.isGameOver();

        if (show && networked && offered == myColor) {
            show = false;
        }

        drawOfferBox.setVisible(show);
        drawOfferBox.setManaged(show);
    }

    private void drawBoard() {
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());

        double centerX = boardCanvas.getWidth() / 2;
        double centerY = boardCanvas.getHeight() / 2;

        HexBoard board = game.getBoard();
        HexMove lastMove = game.getLastMove();

        HexCoord kingInCheck = null;
        if (!game.isGameOver() && game.isInCheck(game.getCurrentTurn())) {
            kingInCheck = board.findKing(game.getCurrentTurn());
        }

        for (HexCoord coord : board.getValidCells()) {
            double cx = centerX + HEX_SIZE * 1.5 * coord.q();
            double cy = centerY - HEX_SIZE * Math.sqrt(3) * (coord.r() + coord.q() / 2.0);

            // Base cell colour
            Color cellColor = switch (coord.cellColor()) {
                case 1 -> Color.web("#1a1a3a");
                case 0 -> Color.web("#2a2a5a");
                case 2 -> Color.web("#4a4a7a");
                default -> Color.GRAY;
            };
            drawHexagon(gc, cx, cy, cellColor);

            if (lastMove != null &&
                    (coord.equals(lastMove.from()) || coord.equals(lastMove.to()))) {
                gc.setFill(Color.web("#f59e0b", 0.35));
                fillHexagon(gc, cx, cy);
                gc.setStroke(Color.web("#f59e0b", 0.8));
                gc.setLineWidth(2.5);
                strokeHexagon(gc, cx, cy);
            }

            // Selected piece highlight
            if (coord.equals(selectedCoord)) {
                gc.setStroke(Color.CYAN);
                gc.setLineWidth(4);
                strokeHexagon(gc, cx, cy);
            }

            if (coord.equals(kingInCheck)) {
                gc.setFill(Color.web("#ff0000", 0.5));
                fillHexagon(gc, cx, cy);
            }

            if (currentLegalMoves != null) {
                for (HexMove move : currentLegalMoves) {
                    if (move.to().equals(coord)) {
                        if (move.isCapture()) {
                            gc.setStroke(Color.web("#ff4444", 0.9));
                            gc.setLineWidth(3);
                            strokeHexagon(gc, cx, cy);
                        } else {
                            gc.setFill(Color.web("#00ff00", 0.45));
                            double r = HEX_SIZE * 0.35;
                            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
                        }
                    }
                }
            }

            HexPiece piece = board.getPiece(coord);
            if (piece != null) {
                drawPiece(gc, piece, cx, cy);
            }
        }
    }

    private void drawHexagon(GraphicsContext gc, double cx, double cy, Color fill) {
        gc.setFill(fill);
        fillHexagon(gc, cx, cy);
        gc.setStroke(Color.web("#555555"));
        gc.setLineWidth(1);
        strokeHexagon(gc, cx, cy);
    }

    private void fillHexagon(GraphicsContext gc, double cx, double cy) {
        double[] xp = new double[6], yp = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(60 * i);
            xp[i] = cx + HEX_SIZE * Math.cos(ang);
            yp[i] = cy + HEX_SIZE * Math.sin(ang);
        }
        gc.fillPolygon(xp, yp, 6);
    }

    private void strokeHexagon(GraphicsContext gc, double cx, double cy) {
        double[] xp = new double[6], yp = new double[6];
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(60 * i);
            xp[i] = cx + HEX_SIZE * Math.cos(ang);
            yp[i] = cy + HEX_SIZE * Math.sin(ang);
        }
        gc.strokePolygon(xp, yp, 6);
    }

    private void drawPiece(GraphicsContext gc, HexPiece piece, double cx, double cy) {
        String unicode = switch (piece.type()) {
            case KING -> piece.color() == HexPiece.Color.WHITE ? "♔" : "♚";
            case QUEEN -> piece.color() == HexPiece.Color.WHITE ? "♕" : "♛";
            case ROOK -> piece.color() == HexPiece.Color.WHITE ? "♖" : "♜";
            case BISHOP -> piece.color() == HexPiece.Color.WHITE ? "♗" : "♝";
            case KNIGHT -> piece.color() == HexPiece.Color.WHITE ? "♘" : "♞";
            case PAWN -> piece.color() == HexPiece.Color.WHITE ? "♙" : "♟";
        };

        gc.setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, 34));
        gc.setFill(piece.color() == HexPiece.Color.WHITE ? Color.WHITE : Color.BLACK);
        gc.setStroke(piece.color() == HexPiece.Color.WHITE ? Color.BLACK : Color.WHITE);
        gc.setLineWidth(1);
        gc.strokeText(unicode, cx - 16, cy + 12);
        gc.fillText(unicode, cx - 16, cy + 12);
    }

    @FXML
    public void onCanvasClick(MouseEvent event) {
        if (game.isGameOver())
            return;

        if (networked && game.getCurrentTurn() != myColor)
            return;

        double mouseX = event.getX();
        double mouseY = event.getY();
        double centerX = boardCanvas.getWidth() / 2;
        double centerY = boardCanvas.getHeight() / 2;

        HexCoord clickedCoord = pixelToHex(mouseX - centerX, mouseY - centerY);

        if (!game.getBoard().isValidCell(clickedCoord)) {
            selectedCoord = null;
            currentLegalMoves = null;
            updateUI();
            return;
        }

        if (selectedCoord != null && currentLegalMoves != null) {
            for (HexMove move : currentLegalMoves) {
                if (move.to().equals(clickedCoord)) {
                    if (move.isPromotion()) {
                        HexMove template = move;
                        Platform.runLater(() -> promptPromotion(template));
                        return;
                    } else {
                        executeMove(move);
                        return;
                    }
                }
            }
        }

        HexPiece clickedPiece = game.getBoard().getPiece(clickedCoord);
        if (clickedPiece != null && clickedPiece.color() == game.getCurrentTurn()) {
            selectedCoord = clickedCoord;
            currentLegalMoves = game.getLegalMoves(selectedCoord);
        } else {
            selectedCoord = null;
            currentLegalMoves = null;
        }
        updateUI();
    }

    private void executeMove(HexMove move) {
        if (networked) {
            ChessNetworkMessages.MoveMessage mm = new ChessNetworkMessages.MoveMessage(
                    move.from().q(), move.from().r(),
                    move.to().q(), move.to().r(),
                    move.isPromotion(),
                    move.isPromotion() ? move.promotionType().name() : null);
            net.send(mm);
        }
        selectedCoord = null;
        currentLegalMoves = null;
        game.makeMove(move);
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
        if (qd > rd && qd > sd)
            q = -r - s;
        else if (rd > sd)
            r = -q - s;
        return new HexCoord(q, r);
    }

    private void promptPromotion(HexMove moveTemplate) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Pawn Promotion");
        alert.setHeaderText("Choose a piece for promotion:");

        ButtonType btnQueen = new ButtonType("Queen");
        ButtonType btnRook = new ButtonType("Rook");
        ButtonType btnBishop = new ButtonType("Bishop");
        ButtonType btnKnight = new ButtonType("Knight");
        alert.getButtonTypes().setAll(btnQueen, btnRook, btnBishop, btnKnight);

        Optional<ButtonType> result = alert.showAndWait();
        HexPiece.PieceType promoType = HexPiece.PieceType.QUEEN;
        if (result.isPresent()) {
            if (result.get() == btnRook)
                promoType = HexPiece.PieceType.ROOK;
            else if (result.get() == btnBishop)
                promoType = HexPiece.PieceType.BISHOP;
            else if (result.get() == btnKnight)
                promoType = HexPiece.PieceType.KNIGHT;
        }

        HexMove actual = new HexMove(
                moveTemplate.from(), moveTemplate.to(),
                moveTemplate.isCapture(), moveTemplate.capturedPiece(),
                true, promoType, false);
        executeMove(actual);
    }

    private void showGameOverAlert() {
        String title;
        String content = buildScoreString();

        switch (game.getGameResult()) {
            case CHECKMATE -> title = "Checkmate! " + game.getResultWinner() + " wins!";
            case STALEMATE -> title = "Stalemate!";
            case DRAW_50MOVE -> title = "Draw by 50-Move Rule";
            case DRAW_REPETITION -> title = "Draw by Threefold Repetition";
            case DRAW_INSUFFICIENT -> title = "Draw – Insufficient Material";
            case DRAW_AGREED -> title = "Draw Agreed";
            case RESIGN -> title = game.getResultWinner() + " wins by Resignation!";
            default -> title = "Game Over";
        }

        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION, content, ButtonType.OK);
            alert.setTitle(title);
            alert.setHeaderText(title);
            alert.showAndWait();
        });
    }

    private String buildScoreString() {
        return String.format("%s (White): %.1f pts\n%s (Black): %.1f pts",
                player1Name, game.getWhiteScore(),
                player2Name, game.getBlackScore());
    }

    @FXML
    public void onRestartClick() {
        if (networked) {
            showInfo("Restart is not available in network mode.");
            return;
        }
        selectedCoord = null;
        currentLegalMoves = null;
        game.resetGame();
    }

    @FXML
    public void onMainMenuClick() {
        if (net != null)
            net.close();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            boardCanvas.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void onResignClick() {
        if (game.isGameOver())
            return;

        HexPiece.Color resigner = networked ? myColor : game.getCurrentTurn();
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to resign?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Resign");
        confirm.setHeaderText(null);
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.YES) {
            if (networked) {
                net.send(new ChessNetworkMessages.SystemMessage(
                        ChessNetworkMessages.SystemMessage.Type.RESIGN, ""));
            }
            game.resign(resigner);
        }
    }

    @FXML
    public void onOfferDrawClick() {
        if (game.isGameOver())
            return;
        HexPiece.Color offerer = networked ? myColor : game.getCurrentTurn();
        if (game.getDrawOfferedBy() != null) {
            showInfo("A draw offer is already pending.");
            return;
        }
        game.offerDraw(offerer);
        if (networked) {
            net.send(new ChessNetworkMessages.SystemMessage(
                    ChessNetworkMessages.SystemMessage.Type.OFFER_DRAW, ""));
        }
    }

    @FXML
    public void onAcceptDrawClick() {
        if (networked) {
            net.send(new ChessNetworkMessages.SystemMessage(
                    ChessNetworkMessages.SystemMessage.Type.ACCEPT_DRAW, ""));
        }
        game.acceptDraw();
    }

    @FXML
    public void onRejectDrawClick() {
        game.revokeDraw();
        if (networked) {
            net.send(new ChessNetworkMessages.SystemMessage(
                    ChessNetworkMessages.SystemMessage.Type.REJECT_DRAW, ""));
        }
        updateUI();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
