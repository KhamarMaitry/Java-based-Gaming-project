package seda_project.control_alt_defeat.gamebox;

public class CardModel {

    private int value;
    private boolean revealed;
    private boolean matched;

    public CardModel(int value) {
        this.value = value;
        this.revealed = false;
        this.matched = false;
    }

    public int getValue() {
        return value;
    }

    public boolean isRevealed() {
        return revealed;
    }

    public void setRevealed(boolean revealed) {
        this.revealed = revealed;
    }

    public boolean isMatched() {
        return matched;
    }

    public void setMatched(boolean matched) {
        this.matched = matched;
    }
}