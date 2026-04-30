package seda_project.control_alt_defeat.gamebox.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javafx.application.Platform;
import seda_project.control_alt_defeat.gamebox.model.Card;
import seda_project.control_alt_defeat.gamebox.model.GameState;
import seda_project.control_alt_defeat.gamebox.network.CardFlipMessage;
import seda_project.control_alt_defeat.gamebox.network.NetworkListener;
import seda_project.control_alt_defeat.gamebox.network.NetworkManager;
import seda_project.control_alt_defeat.gamebox.network.NetworkMessage;
import seda_project.control_alt_defeat.gamebox.network.SyncStateMessage;

public class GameController implements NetworkListener {

    public interface GameView {
        void updateState(GameState state);
        void onConnectionLost();
    }

    private GameState gameState;
    private NetworkManager networkManager;
    private GameView view;
    private boolean isLocalMode;
    private boolean isPlayer1;

    public GameController(boolean isLocalMode, boolean isPlayer1) {
        this.isLocalMode = isLocalMode;
        this.isPlayer1 = isPlayer1;
    }

    public void setNetworkManager(NetworkManager networkManager) {
        this.networkManager = networkManager;
        if (networkManager != null) {
            networkManager.setListener(this);
        }
    }

    public void setView(GameView view) {
        this.view = view;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void startNewGame(int deckSize, int matchSizeK) {
        this.gameState = new GameState();
        this.gameState.setMatchSizeK(matchSizeK);

        // Generate deck
        int numGroups = deckSize / matchSizeK;
        List<Card> deck = new ArrayList<>();
        int idCounter = 0;

        for (int group = 0; group < numGroups; group++) {
            for (int k = 0; k < matchSizeK; k++) {
                deck.add(new Card(idCounter++, group));
            }
        }
        Collections.shuffle(deck);
        this.gameState.setCards(deck);

        if (!isLocalMode && networkManager != null && networkManager.isServer()) {
            networkManager.sendMessage(new SyncStateMessage(gameState));
        }

        updateView();
    }

    public void handleCardClick(int cardId) {
        if (gameState == null || gameState.isGameOver() || gameState.isConnectionLost()) return;

        // Check turn
        if (!isLocalMode) {
            if (isPlayer1 != gameState.isPlayer1Turn()) return; // Not your turn
        }

        if (isLocalMode || (networkManager != null && networkManager.isServer())) {
            // Process locally immediately if local mode or if we are the Server
            if (processCardFlip(cardId)) {
                if (!isLocalMode && networkManager != null && networkManager.isServer()) {
                    networkManager.sendMessage(new SyncStateMessage(gameState));
                }
            }
        } else {
            // Client: Just send intention to Server, do not process locally yet
            if (networkManager != null) {
                networkManager.sendMessage(new CardFlipMessage(cardId, isPlayer1));
            }
        }
    }

    private boolean processCardFlip(int cardId) {
        Card card = gameState.getCardById(cardId);
        if (card == null || card.getState() != Card.State.FACE_DOWN) return false;

        // Limit to K cards
        if (gameState.getActiveFlippedCardIds().size() >= gameState.getMatchSizeK()) return false;

        card.setState(Card.State.FACE_UP);
        gameState.getActiveFlippedCardIds().add(cardId);
        updateView();

        // Check for match if K cards are open
        if (gameState.getActiveFlippedCardIds().size() == gameState.getMatchSizeK()) {
            boolean allMatch = true;
            int firstSymbol = gameState.getCardById(gameState.getActiveFlippedCardIds().get(0)).getSymbol();
            
            for (int id : gameState.getActiveFlippedCardIds()) {
                if (gameState.getCardById(id).getSymbol() != firstSymbol) {
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                finalizeMatch(true);
            } else {
                new Thread(() -> {
                    try { Thread.sleep(600); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    runOnUIThread(() -> finalizeMatch(false));
                }).start();
            }
        }
        return true;
    }

    private void finalizeMatch(boolean isMatch) {
        if (gameState.getActiveFlippedCardIds().size() != gameState.getMatchSizeK()) return;

        for (int id : gameState.getActiveFlippedCardIds()) {
            gameState.getCardById(id).setState(isMatch ? Card.State.MATCHED : Card.State.FACE_DOWN);
        }

        if (isMatch) {
            if (gameState.isPlayer1Turn()) gameState.setPlayer1Score(gameState.getPlayer1Score() + 1);
            else gameState.setPlayer2Score(gameState.getPlayer2Score() + 1);
        } else {
            gameState.setPlayer1Turn(!gameState.isPlayer1Turn());
        }

        gameState.getActiveFlippedCardIds().clear();

        // Check game over
        boolean finished = true;
        for (Card c : gameState.getCards()) {
            if (c.getState() != Card.State.MATCHED) {
                finished = false;
                break;
            }
        }
        if (finished) {
            gameState.setGameOver(true);
            if (gameState.getPlayer1Score() > gameState.getPlayer2Score()) gameState.setWinner("Player 1");
            else if (gameState.getPlayer2Score() > gameState.getPlayer1Score()) gameState.setWinner("Player 2");
            else gameState.setWinner("Draw");
        }

        if (!isLocalMode && networkManager != null && networkManager.isServer()) {
            networkManager.sendMessage(new SyncStateMessage(gameState));
        }
        updateView();
    }

    private void updateView() {
        if (view != null) {
            runOnUIThread(() -> view.updateState(gameState));
        }
    }

    @Override
    public void onMessageReceived(NetworkMessage message) {
        runOnUIThread(() -> {
            if (message instanceof SyncStateMessage) {
                this.gameState = ((SyncStateMessage) message).getGameState();
                updateView();
            } else if (message instanceof CardFlipMessage) {
                CardFlipMessage msg = (CardFlipMessage) message;
                // Only the Server processes flips from the Client
                if (!isLocalMode && networkManager != null && networkManager.isServer()) {
                    if (gameState.isPlayer1Turn() == msg.isPlayer1()) {
                        if (processCardFlip(msg.getCardId())) {
                            networkManager.sendMessage(new SyncStateMessage(gameState));
                        }
                    }
                }
            }
        });
    }

    @Override
    public void onConnected() {
        if (!isLocalMode && networkManager != null && networkManager.isServer() && gameState != null) {
            networkManager.sendMessage(new SyncStateMessage(gameState));
        }
    }

    @Override
    public void onDisconnected() {
        runOnUIThread(() -> {
            if (gameState != null) {
                gameState.setConnectionLost(true);
            }
            if (view != null) {
                view.onConnectionLost();
                updateView();
            }
        });
    }

    private void runOnUIThread(Runnable action) {
        try {
            Platform.runLater(action);
        } catch (IllegalStateException e) {
            action.run();
        }
    }
}
