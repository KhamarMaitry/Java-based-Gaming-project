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
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import seda_project.control_alt_defeat.gamebox.hexchess.model.*;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class HexChessController {

    @FXML private Canvas boardCanvas;
    @FXML private Label player1Label;
    @FXML private Label player2Label;
    @FXML private Label statusLabel;
    @FXML private Label checkLabel;

    private HexChessGame game;
    private HexCoord selectedCoord = null;
    private List<HexMove> currentLegalMoves = null;

    private final double HEX_SIZE = 35.0; // Radius of hexagon
    private final double HEX_WIDTH = 2 * HEX_SIZE;
    private final double HEX_HEIGHT = Math.sqrt(3) * HEX_SIZE;

    public void initData(String p1Name, String p2Name) {
        player1Label.setText(p1Name + " (White)");
        player2Label.setText(p2Name + " (Black)");

        game = new HexChessGame();
        game.onStateChanged = this::updateUI;
        updateUI();
    }

    private void updateUI() {
        drawBoard();

        if (game.getCurrentTurn() == HexPiece.Color.WHITE) {
            statusLabel.setText("White's Turn");
            statusLabel.setStyle("-fx-text-fill: #00f2fe; -fx-border-color: #00f2fe;");
        } else {
            statusLabel.setText("Black's Turn");
            statusLabel.setStyle("-fx-text-fill: #ff0844; -fx-border-color: #ff0844;");
        }

        boolean inCheck = game.isInCheck(game.getCurrentTurn());
        boolean checkmate = game.isCheckmate(game.getCurrentTurn());
        boolean stalemate = game.isStalemate(game.getCurrentTurn());

        if (checkmate) {
            checkLabel.setText("CHECKMATE! " + game.getCurrentTurn().opposite() + " Wins!");
            statusLabel.setText("Game Over");
        } else if (stalemate) {
            checkLabel.setText("STALEMATE! Draw.");
            statusLabel.setText("Game Over");
        } else if (inCheck) {
            checkLabel.setText("CHECK!");
        } else {
            checkLabel.setText("");
        }
    }

    private void drawBoard() {
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());

        double centerX = boardCanvas.getWidth() / 2;
        double centerY = boardCanvas.getHeight() / 2;

        HexBoard board = game.getBoard();
        HexCoord kingInCheck = null;
        if (game.isInCheck(game.getCurrentTurn())) {
            kingInCheck = board.findKing(game.getCurrentTurn());
        }

        // Draw cells
        for (HexCoord coord : board.getValidCells()) {
            double cx = centerX + HEX_SIZE * 1.5 * coord.q();
            double cy = centerY - HEX_SIZE * Math.sqrt(3) * (coord.r() + coord.q() / 2.0);

            // Determine base color (1=Dark, 0=Medium, 2=Light based on axial mapping)
            Color cellColor = switch (coord.cellColor()) {
                case 1 -> Color.web("#1a1a3a"); // Dark (matches theme)
                case 0 -> Color.web("#2a2a5a"); // Medium (matches theme)
                case 2 -> Color.web("#4a4a7a"); // Light (matches theme)
                default -> Color.GRAY;
            };

            drawHexagon(gc, cx, cy, cellColor);

            // Highlight selected
            if (coord.equals(selectedCoord)) {
                gc.setStroke(Color.CYAN);
                gc.setLineWidth(4);
                strokeHexagon(gc, cx, cy);
            }

            // Highlight king in check
            if (coord.equals(kingInCheck)) {
                gc.setFill(Color.web("#ff0000", 0.5));
                fillHexagon(gc, cx, cy);
            }

            // Highlight legal moves
            if (currentLegalMoves != null) {
                for (HexMove move : currentLegalMoves) {
                    if (move.to().equals(coord)) {
                        gc.setFill(Color.web("#00ff00", 0.5));
                        gc.fillOval(cx - 10, cy - 10, 20, 20);
                        if (move.isCapture()) {
                            gc.setStroke(Color.RED);
                            gc.setLineWidth(3);
                            strokeHexagon(gc, cx, cy);
                        }
                    }
                }
            }

            // Draw pieces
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
        double[] xPoints = new double[6];
        double[] yPoints = new double[6];
        for (int i = 0; i < 6; i++) {
            double angle_deg = 60 * i;
            double angle_rad = Math.PI / 180 * angle_deg;
            xPoints[i] = cx + HEX_SIZE * Math.cos(angle_rad);
            yPoints[i] = cy + HEX_SIZE * Math.sin(angle_rad);
        }
        gc.fillPolygon(xPoints, yPoints, 6);
    }

    private void strokeHexagon(GraphicsContext gc, double cx, double cy) {
        double[] xPoints = new double[6];
        double[] yPoints = new double[6];
        for (int i = 0; i < 6; i++) {
            double angle_deg = 60 * i;
            double angle_rad = Math.PI / 180 * angle_deg;
            xPoints[i] = cx + HEX_SIZE * Math.cos(angle_rad);
            yPoints[i] = cy + HEX_SIZE * Math.sin(angle_rad);
        }
        gc.strokePolygon(xPoints, yPoints, 6);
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

        gc.setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, 40));
        gc.setFill(piece.color() == HexPiece.Color.WHITE ? Color.WHITE : Color.BLACK);
        
        // Outline for visibility
        gc.setStroke(piece.color() == HexPiece.Color.WHITE ? Color.BLACK : Color.WHITE);
        gc.setLineWidth(1);
        
        // Center text approximately
        gc.strokeText(unicode, cx - 18, cy + 14);
        gc.fillText(unicode, cx - 18, cy + 14);
    }

    @FXML
    public void onCanvasClick(MouseEvent event) {
        if (game.isCheckmate(game.getCurrentTurn()) || game.isStalemate(game.getCurrentTurn())) {
            return;
        }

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

        // Try to move
        if (selectedCoord != null && currentLegalMoves != null) {
            for (HexMove move : currentLegalMoves) {
                if (move.to().equals(clickedCoord)) {
                    // Execute move
                    HexMove finalMove = move;
                    if (move.isPromotion()) {
                        // Needs promotion choice
                        Platform.runLater(() -> promptPromotion(finalMove));
                        return; // UI update happens after promotion choice
                    } else {
                        game.makeMove(move);
                        selectedCoord = null;
                        currentLegalMoves = null;
                        return;
                    }
                }
            }
        }

        // Select piece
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

    private HexCoord pixelToHex(double x, double y) {
        // Pointy top vs flat top inversion:
        // We drew flat-top: x = size * 1.5 * q, y = -size * sqrt(3) * (r + q/2)
        // Note: my draw uses cy = center - ... so y is negated.
        double y_neg = -y; 
        
        double q_frac = (2.0 / 3.0 * x) / HEX_SIZE;
        double r_frac = (-1.0 / 3.0 * x + Math.sqrt(3) / 3.0 * y_neg) / HEX_SIZE;
        
        return hexRound(q_frac, r_frac, -q_frac - r_frac);
    }

    private HexCoord hexRound(double fracQ, double fracR, double fracS) {
        int q = (int) Math.round(fracQ);
        int r = (int) Math.round(fracR);
        int s = (int) Math.round(fracS);

        double q_diff = Math.abs(q - fracQ);
        double r_diff = Math.abs(r - fracR);
        double s_diff = Math.abs(s - fracS);

        if (q_diff > r_diff && q_diff > s_diff) {
            q = -r - s;
        } else if (r_diff > s_diff) {
            r = -q - s;
        }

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
            if (result.get() == btnRook) promoType = HexPiece.PieceType.ROOK;
            else if (result.get() == btnBishop) promoType = HexPiece.PieceType.BISHOP;
            else if (result.get() == btnKnight) promoType = HexPiece.PieceType.KNIGHT;
        }
        
        HexMove actualMove = new HexMove(moveTemplate.from(), moveTemplate.to(), moveTemplate.isCapture(), moveTemplate.capturedPiece(), true, promoType, false);
        game.makeMove(actualMove);
        selectedCoord = null;
        currentLegalMoves = null;
    }

    @FXML
    public void onBackToMenuClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            boardCanvas.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
