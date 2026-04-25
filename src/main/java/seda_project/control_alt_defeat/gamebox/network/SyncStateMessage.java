package seda_project.control_alt_defeat.gamebox.network;

import seda_project.control_alt_defeat.gamebox.model.GameState;

public class SyncStateMessage extends NetworkMessage {
    private static final long serialVersionUID = 1L;
    
    private final GameState gameState;
    
    public SyncStateMessage(GameState gameState) {
        this.gameState = gameState;
    }
    
    public GameState getGameState() {
        return gameState;
    }
}
