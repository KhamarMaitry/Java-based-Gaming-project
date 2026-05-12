package seda_project.control_alt_defeat.gamebox.tetris.model;

import javafx.scene.paint.Color;
import java.util.ArrayList;
import java.util.List;

public class PieceShape {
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
}
