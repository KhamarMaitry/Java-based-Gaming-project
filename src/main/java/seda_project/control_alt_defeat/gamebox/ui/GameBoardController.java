package seda_project.control_alt_defeat.gamebox.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.TilePane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import seda_project.control_alt_defeat.gamebox.logic.GameController;
import seda_project.control_alt_defeat.gamebox.model.Card;
import seda_project.control_alt_defeat.gamebox.model.GameState;
import seda_project.control_alt_defeat.gamebox.network.GameClient;
import seda_project.control_alt_defeat.gamebox.network.GameServer;
import seda_project.control_alt_defeat.gamebox.network.NetworkManager;

import java.io.IOException;

public class GameBoardController implements GameController.GameView {

    @FXML private Label titleLabel;
    @FXML private Label player1ScoreLabel;
    @FXML private Label player2ScoreLabel;
    @FXML private Label turnLabel;
    @FXML private Label statusLabel;
    @FXML private TilePane cardsPane;
    @FXML private Button restartBtn;
    @FXML private Button menuBtn;

    private GameController gameController;
    private NetworkManager networkManager;
    private boolean isLocalMode;
    private boolean isHost;

    private int initialDeckSize;
    private int initialMatchSizeK;

    public void initGame(boolean isLocalMode, boolean isHost, String ip, int deckSize, int matchSizeK) {
        this.isLocalMode = isLocalMode;
        this.isHost = isHost;
        this.initialDeckSize = deckSize;
        this.initialMatchSizeK = matchSizeK;

        boolean isPlayer1 = isLocalMode || isHost;
        gameController = new GameController(isLocalMode, isPlayer1);
        gameController.setView(this);

        if (!isLocalMode) {
            if (isHost) {
                networkManager = new GameServer(12345);
                gameController.setNetworkManager(networkManager);
                networkManager.start();
                statusLabel.setText("Waiting for client to connect...");
            } else {
                networkManager = new GameClient(ip, 12345);
                gameController.setNetworkManager(networkManager);
                networkManager.start();
                statusLabel.setText("Connecting to server...");
            }
        }

        if (isLocalMode || isHost) {
            gameController.startNewGame(deckSize, matchSizeK);
        }
    }

    @Override
    public void updateState(GameState state) {
        if (state == null) return;
        
        statusLabel.setText("");

        player1ScoreLabel.setText("Player 1: " + state.getPlayer1Score());
        player2ScoreLabel.setText("Player 2: " + state.getPlayer2Score());

        if (state.isGameOver()) {
            turnLabel.setText("Game Over! Winner: " + state.getWinner());
            if (isLocalMode || isHost) {
                restartBtn.setDisable(false);
            }
        } else {
            turnLabel.setText(state.isPlayer1Turn() ? "Player 1's Turn" : "Player 2's Turn");
            restartBtn.setDisable(true);
        }

        if (state.isConnectionLost()) {
            statusLabel.setText("Connection Lost!");
            cardsPane.setDisable(true);
        } else {
            cardsPane.setDisable(false);
        }

        renderBoard(state);
    }

    @Override
    public void onConnectionLost() {
        statusLabel.setText("Connection Lost! Game Paused.");
        cardsPane.setDisable(true);
    }

    private void renderBoard(GameState state) {
        cardsPane.getChildren().clear();
        
        int cols = (int) Math.ceil(Math.sqrt(state.getCards().size()));
        cardsPane.setPrefColumns(cols);

        for (Card card : state.getCards()) {
            StackPane cardView = new StackPane();
            cardView.setPrefSize(80, 100);

            Rectangle bg = new Rectangle(80, 100);
            bg.setArcWidth(10);
            bg.setArcHeight(10);

            Text text = new Text();
            text.setFont(Font.font(24));

            if (card.getState() == Card.State.FACE_DOWN) {
                bg.setFill(Color.DARKBLUE);
                text.setText("");
            } else {
                bg.setFill(Color.LIGHTGRAY);
                text.setText(String.valueOf(card.getSymbol()));
                if (card.getState() == Card.State.MATCHED) {
                    bg.setFill(Color.LIGHTGREEN);
                }
            }

            cardView.getChildren().addAll(bg, text);
            
            if (card.getState() == Card.State.FACE_DOWN && !state.isGameOver() && !state.isConnectionLost()) {
                cardView.setOnMouseClicked(e -> gameController.handleCardClick(card.getId()));
                cardView.setStyle("-fx-cursor: hand;");
            }

            cardsPane.getChildren().add(cardView);
        }
    }

    @FXML
    protected void onRestartClick() {
        if (isLocalMode || isHost) {
            gameController.startNewGame(initialDeckSize, initialMatchSizeK);
        }
    }

    @FXML
    protected void onMenuClick() {
        if (networkManager != null) {
            networkManager.stop();
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/MainMenu.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) menuBtn.getScene().getWindow();
            stage.setScene(new Scene(root, 800, 600));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
