package seda_project.control_alt_defeat.gamebox.ui;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import seda_project.control_alt_defeat.gamebox.logic.GameController;
import seda_project.control_alt_defeat.gamebox.model.Card;
import seda_project.control_alt_defeat.gamebox.model.GameState;
import seda_project.control_alt_defeat.gamebox.network.GameClient;
import seda_project.control_alt_defeat.gamebox.network.GameServer;
import seda_project.control_alt_defeat.gamebox.network.NetworkManager;

import java.io.IOException;

public class GameBoardController implements GameController.GameView {

    @FXML
    private Label player1ScoreLabel;
    @FXML
    private Label player2ScoreLabel;
    @FXML
    private Label turnLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private TilePane cardsPane;
    @FXML
    private Button restartBtn;
    @FXML
    private Button menuBtn;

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
        if (state == null)
            return;

        statusLabel.setText("");

        player1ScoreLabel.setText("Player 1: " + state.getPlayer1Score());
        player2ScoreLabel.setText("Player 2: " + state.getPlayer2Score());

        player1ScoreLabel.getStyleClass().removeAll("score-label", "player1-score-active");
        player2ScoreLabel.getStyleClass().removeAll("score-label", "player2-score-active");
        turnLabel.getStyleClass().removeAll("turn-label", "player1-turn-label", "player2-turn-label");

        if (state.isGameOver()) {
            turnLabel.setText("Game Over! Winner: " + state.getWinner());
            turnLabel.getStyleClass().add("turn-label");
            player1ScoreLabel.getStyleClass().add("score-label");
            player2ScoreLabel.getStyleClass().add("score-label");
            if (isLocalMode || isHost) {
                restartBtn.setDisable(false);
            }
        } else {
            if (state.isPlayer1Turn()) {
                turnLabel.setText("Player 1's Turn");
                turnLabel.getStyleClass().add("player1-turn-label");
                player1ScoreLabel.getStyleClass().add("player1-score-active");
                player2ScoreLabel.getStyleClass().add("score-label");
            } else {
                turnLabel.setText("Player 2's Turn");
                turnLabel.getStyleClass().add("player2-turn-label");
                player1ScoreLabel.getStyleClass().add("score-label");
                player2ScoreLabel.getStyleClass().add("player2-score-active");
            }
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

        Platform.runLater(() -> {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.INFORMATION);
            alert.setTitle("Connection Lost");
            alert.setHeaderText("The other player has disconnected.");
            alert.setContentText("The game has been frozen. You will now return to the main menu.");
            alert.showAndWait();

            onMenuClick();
        });
    }

    private void renderBoard(GameState state) {
        cardsPane.getChildren().clear();

        int numCards = state.getCards().size();
        int cols = (int) Math.ceil(Math.sqrt(numCards));
        cardsPane.setPrefColumns(cols);

        double cardWidth = 90;
        double cardHeight = 120;
        int fontSize = 38;

        if (numCards > 36) {
            cardWidth = 60;
            cardHeight = 85;
            fontSize = 26;
            cardsPane.setHgap(8);
            cardsPane.setVgap(8);
        } else if (numCards > 24) {
            cardWidth = 70;
            cardHeight = 95;
            fontSize = 30;
            cardsPane.setHgap(10);
            cardsPane.setVgap(10);
        } else if (numCards > 16) {
            cardWidth = 80;
            cardHeight = 105;
            fontSize = 34;
            cardsPane.setHgap(12);
            cardsPane.setVgap(12);
        } else {
            cardsPane.setHgap(15);
            cardsPane.setVgap(15);
        }

        for (Card card : state.getCards()) {
            StackPane cardView = new StackPane();
            cardView.setPrefSize(cardWidth, cardHeight);
            cardView.getStyleClass().add("card-container");

            Rectangle bg = new Rectangle(cardWidth, cardHeight);
            bg.setArcWidth(15);
            bg.setArcHeight(15);

            Text text = new Text();
            text.setStyle("-fx-font-size: " + fontSize + "px;");
            text.getStyleClass().add("card-text");

            if (card.getState() == Card.State.FACE_DOWN) {
                bg.getStyleClass().add("card-background");
                text.setText("");

                if (!state.isGameOver() && !state.isConnectionLost()) {
                    cardView.setOnMouseEntered(e -> bg.getStyleClass().add("card-background-hover"));
                    cardView.setOnMouseExited(e -> bg.getStyleClass().remove("card-background-hover"));
                    cardView.setOnMouseClicked(e -> gameController.handleCardClick(card.getId()));
                } else {
                    cardView.setStyle("-fx-cursor: default;");
                }
            } else {
                if (card.getState() == Card.State.MATCHED) {
                    bg.getStyleClass().add("card-matched");
                } else {
                    bg.getStyleClass().add("card-face-up");
                }
                text.setText(String.valueOf(card.getSymbol()));
                cardView.setStyle("-fx-cursor: default;");
            }

            cardView.getChildren().addAll(bg, text);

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
            menuBtn.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
