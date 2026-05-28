package seda_project.control_alt_defeat.gamebox.tetris.model;

import java.io.Serializable;

public class PowerUp implements Serializable {
    public enum Type {
        SWAP,
        SPEED_UP_OPPONENT,       // FR-OUTPUT-13
        SLOW_DOWN_PLAYER,        // FR-OUTPUT-14
        DELAY_OPPONENT_ROTATION, // FR-OUTPUT-15
        DELAY_PLAYER_ROTATION,   // FR-OUTPUT-16
        SLOW_DOWN_OPPONENT,      // FR-OUTPUT-17
        PORTAL,                  // FR-OUTPUT-22: sends current block to opponent as next piece
        TELEPORTER               // FR-OUTPUT-23: swaps both players' current blocks
    }

    private final Type type;
    private final int x;
    private final int y;

    public PowerUp(Type type, int x, int y) {
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public Type getType() { return type; }
    public int getX() { return x; }
    public int getY() { return y; }
}
