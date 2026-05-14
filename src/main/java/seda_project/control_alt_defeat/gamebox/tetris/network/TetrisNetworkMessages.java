package seda_project.control_alt_defeat.gamebox.tetris.network;

import java.io.Serializable;

public class TetrisNetworkMessages {
    public static class ActionMessage implements Serializable {
     //   private static final long serialVersionUID = 1L;
        public enum Action { LEFT, RIGHT, ROTATE, DROP }
        public Action action;
        public ActionMessage(Action action) { this.action = action; }
    }
    
    public static class SystemMessage implements Serializable {
     //   private static final long serialVersionUID = 1L;
        public enum Type { START_GAME, SET_NAME }
        public Type type;
        public String payload;
        public SystemMessage(Type type, String payload) { this.type = type; this.payload = payload; }
    }
    
    public static class SyncMessage implements Serializable {
     //   private static final long serialVersionUID = 1L;
        public String[][] p1Grid;
        public String[][] p2Grid;
        public int p1Score, p2Score;
        public boolean p1GameOver, p2GameOver;
        public int p1Px, p1Py;
        public int[] p1Blocks;
        public String p1Color;
        public int p2Px, p2Py;
        public int[] p2Blocks;
        public String p2Color;
        public int p1PowerUpX = -1, p1PowerUpY = -1;
        public int p2PowerUpX = -1, p2PowerUpY = -1;
        public String statusText;
    }
}
