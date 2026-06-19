package seda_project.control_alt_defeat.gamebox.hexchess.network;

import java.io.Serializable;

public class ChessNetworkMessages {

    public static class MoveMessage implements Serializable {
        public int fromQ, fromR, toQ, toR;
        public boolean isPromotion;
        public String promotionType;

        public MoveMessage(int fromQ, int fromR, int toQ, int toR,
                           boolean isPromotion, String promotionType) {
            this.fromQ = fromQ;
            this.fromR = fromR;
            this.toQ   = toQ;
            this.toR   = toR;
            this.isPromotion  = isPromotion;
            this.promotionType = promotionType;
        }
    }

    public static class SystemMessage implements Serializable {
        public enum Type {
            SET_NAME,
            SET_COLOR,
            START_GAME,
            RESIGN,
            OFFER_DRAW,
            ACCEPT_DRAW,
            REJECT_DRAW,
            REQUEST_RESTART,
            ACCEPT_RESTART
        }
        public Type type;
        public String payload;

        public SystemMessage(Type type, String payload) {
            this.type    = type;
            this.payload = payload;
        }
    }

    public static class SyncMessage implements Serializable {
        public String  boardStateKey;
        public double  whiteScore;
        public double  blackScore;
        public String  currentTurn;
    }
}
