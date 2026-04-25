package seda_project.control_alt_defeat.gamebox.model;

import java.io.Serializable;

public class Card implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum State {
        FACE_DOWN, FACE_UP, MATCHED
    }

    private final int id;
    private final int symbol;
    private State state;

    public Card(int id, int symbol) {
        this.id = id;
        this.symbol = symbol;
        this.state = State.FACE_DOWN;
    }

    public int getId() {
        return id;
    }

    public int getSymbol() {
        return symbol;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Card card = (Card) o;
        return id == card.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public String toString() {
        return "Card{" +
                "id=" + id +
                ", symbol=" + symbol +
                ", state=" + state +
                '}';
    }
}
