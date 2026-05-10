package seda_project.control_alt_defeat.gamebox.tetris.model;

import javafx.scene.paint.Color;

public enum Tetromino {
    I(new Point[]{new Point(-1,0), new Point(0,0), new Point(1,0), new Point(2,0)}, Color.CYAN),
    J(new Point[]{new Point(-1,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.BLUE),
    L(new Point[]{new Point(1,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.ORANGE),
    O(new Point[]{new Point(0,-1), new Point(1,-1), new Point(0,0), new Point(1,0)}, Color.YELLOW),
    S(new Point[]{new Point(0,-1), new Point(1,-1), new Point(-1,0), new Point(0,0)}, Color.GREEN),
    T(new Point[]{new Point(0,-1), new Point(-1,0), new Point(0,0), new Point(1,0)}, Color.PURPLE),
    Z(new Point[]{new Point(-1,-1), new Point(0,-1), new Point(0,0), new Point(1,0)}, Color.RED);

    private final Point[] shape;
    private final Color color;

    Tetromino(Point[] shape, Color color) {
        this.shape = shape;
        this.color = color;
    }

    public Point[] getShape() { return shape; }
    public Color getColor() { return color; }
}
