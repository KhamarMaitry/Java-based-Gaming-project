package seda_project.control_alt_defeat.gamebox.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javafx.application.Platform;
import seda_project.control_alt_defeat.gamebox.model.Card;
import seda_project.control_alt_defeat.gamebox.model.GameState;
import seda_project.control_alt_defeat.gamebox.network.CardFlipMessage;
import seda_project.control_alt_defeat.gamebox.network.ConfigMessage;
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
            networkManager.sendMessage(new ConfigMessage(deckSize, matchSizeK));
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
        
        Card card = gameState.getCardById(cardId);
        if (card == null || card.getState() != Card.State.FACE_DOWN) return;
        
        // Cannot open more than K cards
        if (gameState.getActiveFlippedCardIds().size() >= gameState.getMatchSizeK()) return;

        // Process flip locally
        card.setState(Card.State.FACE_UP);
        gameState.getActiveFlippedCardIds().add(cardId);
        
        updateView();
        
        if (!isLocalMode && networkManager != null) {
            networkManager.sendMessage(new CardFlipMessage(cardId, isPlayer1));
        }
        
        checkMatch();
    }

    private void checkMatch() {
        if (gameState.getActiveFlippedCardIds().size() == gameState.getMatchSizeK()) {
            // Check if it's a match right now
            int firstSymbol = -1;
            boolean allMatch = true;
            for (int id : gameState.getActiveFlippedCardIds()) {
                Card c = gameState.getCardById(id);
                if (firstSymbol == -1) {
                    firstSymbol = c.getSymbol();
                } else if (firstSymbol != c.getSymbol()) {
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                // Process instantly
                processMatchLogic(true);
            } else {
                // Delay to allow memorization
                new Thread(() -> {
                    try {
                        Thread.sleep(600); // reduced delay
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    Platform.runLater(() -> {
                        processMatchLogic(false);
                    });
                }).start();
            }
        }
    }

    private void processMatchLogic(boolean allMatch) {
        if (gameState.getActiveFlippedCardIds().size() != gameState.getMatchSizeK()) return;
        
        List<Card> flippedCards = new ArrayList<>();
        
        for (int id : gameState.getActiveFlippedCardIds()) {
            flippedCards.add(gameState.getCardById(id));
        }
        
        if (allMatch) {
            for (Card c : flippedCards) {
                c.setState(Card.State.MATCHED);
            }
            if (gameState.isPlayer1Turn()) {
                gameState.setPlayer1Score(gameState.getPlayer1Score() + 1);
            } else {
                gameState.setPlayer2Score(gameState.getPlayer2Score() + 1);
            }
            // Keep turn
        } else {
            for (Card c : flippedCards) {
                c.setState(Card.State.FACE_DOWN);
            }
            // Switch turn
            gameState.setPlayer1Turn(!gameState.isPlayer1Turn());
        }
        
        gameState.getActiveFlippedCardIds().clear();
        
        checkGameOver();
        
        if (!isLocalMode && networkManager != null && networkManager.isServer()) {
            networkManager.sendMessage(new SyncStateMessage(gameState));
        }
        
        updateView();
    }

    private void checkGameOver() {
        boolean allMatched = true;
        for (Card c : gameState.getCards()) {
            if (c.getState() != Card.State.MATCHED) {
                allMatched = false;
                break;
            }
        }
        if (allMatched) {
            gameState.setGameOver(true);
            if (gameState.getPlayer1Score() > gameState.getPlayer2Score()) {
                gameState.setWinner("Player 1");
            } else if (gameState.getPlayer2Score() > gameState.getPlayer1Score()) {
                gameState.setWinner("Player 2");
            } else {
                gameState.setWinner("Draw");
            }
        }
    }

    private void updateView() {
        if (view != null) {
            Platform.runLater(() -> view.updateState(gameState));
        }
    }

    @Override
    public void onMessageReceived(NetworkMessage message) {
        Platform.runLater(() -> {
            if (message instanceof SyncStateMessage) {
                this.gameState = ((SyncStateMessage) message).getGameState();
                updateView();
            } else if (message instanceof CardFlipMessage) {
                CardFlipMessage msg = (CardFlipMessage) message;
                // Client received server's flip? Or Server received Client's flip?
                // Server processes the flip if it's from the active player.
                // Client shouldn't process client flips if they rely on SyncStateMessage, but
                // to make it smooth, we can handle it directly.
                if (networkManager.isServer()) {
                    if (gameState.isPlayer1Turn() == msg.isPlayer1()) {
                        handleCardClick(msg.getCardId());
                    }
                } else {
                    // It's a client. Wait, Client gets SyncStateMessage from server usually.
                    // But if server sends FlipMessage, client can show it immediately.
                    Card c = gameState.getCardById(msg.getCardId());
                    if (c != null && c.getState() == Card.State.FACE_DOWN) {
                        c.setState(Card.State.FACE_UP);
                        gameState.getActiveFlippedCardIds().add(msg.getCardId());
                        updateView();
                    }
                }
            } else if (message instanceof ConfigMessage) {
                ConfigMessage msg = (ConfigMessage) message;
                // Client receives this when game starts. It will follow up with SyncStateMessage anyway.
            }
        });
    }

    @Override
    public void onConnected() {
        // Nothing special to do here, wait for host to start game
    }

    @Override
    public void onDisconnected() {
        Platform.runLater(() -> {
            if (gameState != null) {
                gameState.setConnectionLost(true);
            }
            if (view != null) {
                view.onConnectionLost();
                updateView();
            }
        });
    }
}
