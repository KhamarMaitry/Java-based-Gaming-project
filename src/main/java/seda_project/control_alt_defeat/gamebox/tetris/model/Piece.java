package seda_project.control_alt_defeat.gamebox.tetris.model;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

public class Piece {
    public record Point(int x, int y) {}

    public enum SpecialType { NORMAL, BOMB, LINE_CLEARER }

    public static class PieceShape {
        public final Point[] shape;
        public final Color color;
        public final boolean canRotate;

        public PieceShape(Point[] shape, Color color, boolean canRotate) {
            this.shape = shape;
            this.color = color;
            this.canRotate = canRotate;
        }

        public static final List<PieceShape> STANDARD_SHAPES = new ArrayList<>(List.of(
            new PieceShape(new Point[]{new Point(-1,0), new Point(0,0), new Point(1,0), new Point(2,0)}, Color.CYAN, true),
            new PieceShape(new Point[]{new Point(-1,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.BLUE, true),
            new PieceShape(new Point[]{new Point(1,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.ORANGE, true),
            new PieceShape(new Point[]{new Point(0,-1), new Point(1,-1), new Point(0,0), new Point(1,0)}, Color.YELLOW, false),
            new PieceShape(new Point[]{new Point(0,-1), new Point(1,-1), new Point(-1,0), new Point(0,0)}, Color.GREEN, true),
            new PieceShape(new Point[]{new Point(0,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.PURPLE, true),
            new PieceShape(new Point[]{new Point(-1,-1), new Point(0,-1), new Point(0,0), new Point(1,0)}, Color.RED, true)
        ));

        public static final List<PieceShape> CUSTOM_SHAPES = new ArrayList<>();
        
        public static final PieceShape BOMB_SHAPE = new PieceShape(new Point[]{new Point(0,0)}, Color.DARKGRAY, false);
        public static final PieceShape LINE_CLEARER_SHAPE = new PieceShape(new Point[]{new Point(0,0)}, Color.SILVER, false);
    }

    public PieceShape shapeData;
    public SpecialType specialType = SpecialType.NORMAL;
    public int x, y;
    public Point[] blocks;

    public Piece(PieceShape shapeData) {
        this.shapeData = shapeData;
        this.blocks = new Point[shapeData.shape.length];
        for(int i=0; i<shapeData.shape.length; i++) {
            this.blocks[i] = new Point(shapeData.shape[i].x(), shapeData.shape[i].y());
        }
        this.x = 4;
        this.y = 1;
    }

    public void rotate() {
        if (!shapeData.canRotate) return;
        for (int i = 0; i < blocks.length; i++) {
            int nx = blocks[i].y();
            int ny = -blocks[i].x();
            blocks[i] = new Point(nx, ny);
        }
    }
    
    public void rotateBack() {
        if (!shapeData.canRotate) return;
        for (int i = 0; i < blocks.length; i++) {
            int nx = -blocks[i].y();
            int ny = blocks[i].x();
            blocks[i] = new Point(nx, ny);
        }
    }
}
