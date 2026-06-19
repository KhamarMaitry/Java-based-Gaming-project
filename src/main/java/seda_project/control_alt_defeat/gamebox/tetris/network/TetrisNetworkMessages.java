package seda_project.control_alt_defeat.gamebox.tetris.network;

import java.io.Serializable;

public class TetrisNetworkMessages {
    public static class ActionMessage implements Serializable {

        public enum Action { LEFT, RIGHT, ROTATE, DROP, LEFT2, RIGHT2, ROTATE2, DROP2 }
        public Action action;
        public ActionMessage(Action action) { this.action = action; }
    }
    
    public static class SystemMessage implements Serializable {

        public enum Type { START_GAME, START_GAME_DUAL, SET_NAME, SET_ORIENTATION }
        public Type type;
        public String payload;
        public SystemMessage(Type type, String payload) { this.type = type; this.payload = payload; }
    }
    
    public static class SyncMessage implements Serializable {

        public String[][] p1Grid;
        public String[][] p2Grid;
        public int p1Score, p2Score;
        public boolean p1GameOver, p2GameOver;
        public int p1Px, p1Py;
        public int[] p1Blocks;
        public String p1Color;
        public int p1Px2, p1Py2;
        public int[] p1Blocks2;
        public String p1Color2;
        public String p1SpecialType;
        public String p1SpecialType2;

        public int p2Px, p2Py;
        public int[] p2Blocks;
        public String p2Color;
        public int p2Px2, p2Py2;
        public int[] p2Blocks2;
        public String p2Color2;
        public String p2SpecialType;
        public String p2SpecialType2;

        public int[] p1PowerUpXs;
        public int[] p1PowerUpYs;
        public int[] p1PowerUpTypes;
        public int[] p2PowerUpXs;
        public int[] p2PowerUpYs;
        public int[] p2PowerUpTypes;
        public String statusText;
    }
}
