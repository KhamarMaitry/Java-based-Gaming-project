package seda_project.control_alt_defeat.gamebox.logic;

import javafx.application.Platform;

import org.junit.jupiter.api.Test;
import seda_project.control_alt_defeat.gamebox.model.Card;
import seda_project.control_alt_defeat.gamebox.model.GameState;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class GameControllerTest {

    @org.junit.jupiter.api.BeforeAll
    public static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // JavaFX already initialized
        }
    }

    @Test
    public void testStartNewGame() {
        GameController controller = new GameController(true, true);
        controller.startNewGame(30, 3);

        GameState state = controller.getGameState();
        assertNotNull(state);
        assertEquals(30, state.getCards().size());
        assertEquals(3, state.getMatchSizeK());
        assertEquals(0, state.getPlayer1Score());
        assertEquals(0, state.getPlayer2Score());
        assertTrue(state.isPlayer1Turn());
        assertFalse(state.isGameOver());
    }

    @Test
    public void testMatchLogic() throws InterruptedException {
        GameController controller = new GameController(true, true);
        // Using a custom deck size of 6 with K=2 to force predictable matching
        controller.startNewGame(6, 2);

        GameState state = controller.getGameState();
        List<Card> cards = state.getCards();

        // Find two cards with the same symbol
        int targetSymbol = cards.get(0).getSymbol();
        int cardId1 = cards.get(0).getId();
        int cardId2 = -1;

        for (int i = 1; i < cards.size(); i++) {
            if (cards.get(i).getSymbol() == targetSymbol) {
                cardId2 = cards.get(i).getId();
                break;
            }
        }

        // Select the two matching cards
        controller.handleCardClick(cardId1);
        controller.handleCardClick(cardId2);

        // Wait for the match delay thread to complete
        Thread.sleep(2000);

        // They should be matched and Player 1 should have 1 point
        assertEquals(Card.State.MATCHED, state.getCardById(cardId1).getState());
        assertEquals(Card.State.MATCHED, state.getCardById(cardId2).getState());
        assertEquals(1, state.getPlayer1Score());
        assertEquals(0, state.getPlayer2Score());
        assertTrue(state.isPlayer1Turn()); // Turn remains
    }

    @Test
    public void testMismatchLogic() throws InterruptedException {
        GameController controller = new GameController(true, true);
        controller.startNewGame(6, 2);

        GameState state = controller.getGameState();
        List<Card> cards = state.getCards();

        // Find two cards with different symbols
        int cardId1 = cards.get(0).getId();
        int targetSymbol = cards.get(0).getSymbol();
        int cardId2 = -1;

        for (int i = 1; i < cards.size(); i++) {
            if (cards.get(i).getSymbol() != targetSymbol) {
                cardId2 = cards.get(i).getId();
                break;
            }
        }

        // Select the two mismatching cards
        controller.handleCardClick(cardId1);
        controller.handleCardClick(cardId2);

        // Wait for the match delay thread to complete
        Thread.sleep(2000);

        // They should be face down and turn passed to Player 2
        assertEquals(Card.State.FACE_DOWN, state.getCardById(cardId1).getState());
        assertEquals(Card.State.FACE_DOWN, state.getCardById(cardId2).getState());
        assertEquals(0, state.getPlayer1Score());
        assertEquals(0, state.getPlayer2Score());
        assertFalse(state.isPlayer1Turn()); // Turn passes to Player 2
    }
}
