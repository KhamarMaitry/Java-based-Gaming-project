package seda_project.control_alt_defeat.gamebox.network;

public class CardFlipMessage extends NetworkMessage {
    private static final long serialVersionUID = 1L;
    
    private final int cardId;
    private final boolean isPlayer1;
    
    public CardFlipMessage(int cardId, boolean isPlayer1) {
        this.cardId = cardId;
        this.isPlayer1 = isPlayer1;
    }
    
    public int getCardId() {
        return cardId;
    }
    
    public boolean isPlayer1() {
        return isPlayer1;
    }
}
