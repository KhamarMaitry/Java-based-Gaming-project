package seda_project.control_alt_defeat.gamebox;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

public class MyController {

    @FXML private TextField kInput;
    @FXML private ComboBox<Integer> cardCountDropdown;
    @FXML private GridPane gridPane;
    @FXML private Label statusLabel;

    private int k;
    private List<CardModel> cards = new ArrayList<>();
    private List<CardModel> currentSelection = new ArrayList<>();

    @FXML
    public void initialize() {
        kInput.textProperty().addListener((obs, oldVal, newVal) -> {
            generateOptionsAuto(newVal);
        });
    }

    private void generateOptionsAuto(String value) {
        try {
            int kVal = Integer.parseInt(value);

            if (kVal < 1 || kVal > 45) {
                cardCountDropdown.getItems().clear();
                statusLabel.setText("K must be between 1 and 45.");
                return;
            }

            k = kVal;

            List<Integer> options = new ArrayList<>();

            int lowest = k;
            int highest = (45 / k) * k;
            int average = ((lowest + highest) / 2 / k) * k;

            if (lowest <= 45) options.add(lowest);
            if (average != lowest && average != highest) options.add(average);
            if (highest != lowest) options.add(highest);

            cardCountDropdown.getItems().setAll(options);
            statusLabel.setText("Options updated.");

        } catch (NumberFormatException e) {
            cardCountDropdown.getItems().clear();
        }
    }

    @FXML
    public void onStartGame() {

        if (kInput.getText() == null || kInput.getText().isEmpty()) {
            statusLabel.setText("Enter K first.");
            return;
        }

        try {
            k = Integer.parseInt(kInput.getText());
        } catch (NumberFormatException e) {
            statusLabel.setText("Invalid K.");
            return;
        }

        if (k < 1 || k > 45) {
            statusLabel.setText("K must be between 1 and 45.");
            return;
        }

        Integer cardCount = cardCountDropdown.getValue();

        if (cardCount == null) {
            statusLabel.setText("Select card count.");
            return;
        }

        if (cardCount % k != 0) {
            statusLabel.setText("Card count must be multiple of K.");
            return;
        }

        initializeCards(cardCount);
        initializeGrid();

        statusLabel.setText("Game started");
    }

    private void initializeCards(int totalCards) {

        cards.clear();
        currentSelection.clear();

        if (k == 0) {
            statusLabel.setText("K cannot be zero.");
            return;
        }

        int uniqueValues = totalCards / k;

        for (int i = 1; i <= uniqueValues; i++) {
            for (int j = 0; j < k; j++) {
                cards.add(new CardModel(i));
            }
        }

        Collections.shuffle(cards);
    }

    private void initializeGrid() {

        gridPane.getChildren().clear();

        int size = cards.size();
        int cols = (int) Math.ceil(Math.sqrt(size));

        int row = 0;
        int col = 0;

        for (CardModel card : cards) {

            Button btn = new Button("?");
            btn.setPrefSize(60, 60);

            btn.setOnAction(e -> handleCardClick(card, btn));

            gridPane.add(btn, col, row);

            col++;
            if (col >= cols) {
                col = 0;
                row++;
            }
        }
    }

    private void handleCardClick(CardModel card, Button btn) {

        if (card.isMatched() || card.isRevealed() || currentSelection.size() >= k) return;

        card.setRevealed(true);
        btn.setText(String.valueOf(card.getValue()));

        currentSelection.add(card);

        if (currentSelection.size() == k) {
            PauseTransition pause = new PauseTransition(Duration.millis(500));
            pause.setOnFinished(e -> checkMatch());
            pause.play();
        }
    }

    private void checkMatch() {

        boolean allSame = currentSelection.stream()
                .map(CardModel::getValue)
                .distinct()
                .count() == 1;

        if (allSame) {
            currentSelection.forEach(c -> c.setMatched(true));
        } else {
            currentSelection.forEach(c -> c.setRevealed(false));
        }

        currentSelection.clear();
        refreshGrid();
    }

    private void refreshGrid() {
        initializeGrid();
    }
}
