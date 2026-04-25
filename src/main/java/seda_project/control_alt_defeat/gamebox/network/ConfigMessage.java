package seda_project.control_alt_defeat.gamebox.network;

public class ConfigMessage extends NetworkMessage {
    private static final long serialVersionUID = 1L;
    
    private final int deckSize;
    private final int matchSizeK;
    
    public ConfigMessage(int deckSize, int matchSizeK) {
        this.deckSize = deckSize;
        this.matchSizeK = matchSizeK;
    }
    
    public int getDeckSize() {
        return deckSize;
    }
    
    public int getMatchSizeK() {
        return matchSizeK;
    }
}
