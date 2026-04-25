package seda_project.control_alt_defeat.gamebox.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GameState implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<Card> cards;
    private int player1Score;
    private int player2Score;
    private boolean player1Turn;
    private List<Integer> activeFlippedCardIds;
    private int matchSizeK;
    private boolean gameOver;
    private String winner;
    private boolean connectionLost;

    public GameState() {
        this.cards = new ArrayList<>();
        this.player1Score = 0;
        this.player2Score = 0;
        this.player1Turn = true; // Player 1 starts
        this.activeFlippedCardIds = new ArrayList<>();
        this.gameOver = false;
        this.winner = null;
        this.connectionLost = false;
    }

    public List<Card> getCards() {
        return cards;
    }

    public void setCards(List<Card> cards) {
        this.cards = cards;
    }

    public int getPlayer1Score() {
        return player1Score;
    }

    public void setPlayer1Score(int player1Score) {
        this.player1Score = player1Score;
    }

    public int getPlayer2Score() {
        return player2Score;
    }

    public void setPlayer2Score(int player2Score) {
        this.player2Score = player2Score;
    }

    public boolean isPlayer1Turn() {
        return player1Turn;
    }

    public void setPlayer1Turn(boolean player1Turn) {
        this.player1Turn = player1Turn;
    }

    public List<Integer> getActiveFlippedCardIds() {
        return activeFlippedCardIds;
    }

    public void setActiveFlippedCardIds(List<Integer> activeFlippedCardIds) {
        this.activeFlippedCardIds = activeFlippedCardIds;
    }

    public int getMatchSizeK() {
        return matchSizeK;
    }

    public void setMatchSizeK(int matchSizeK) {
        this.matchSizeK = matchSizeK;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public String getWinner() {
        return winner;
    }

    public void setWinner(String winner) {
        this.winner = winner;
    }

    public boolean isConnectionLost() {
        return connectionLost;
    }

    public void setConnectionLost(boolean connectionLost) {
        this.connectionLost = connectionLost;
    }

    public Card getCardById(int id) {
        for (Card card : cards) {
            if (card.getId() == id) {
                return card;
            }
        }
        return null;
    }
}
