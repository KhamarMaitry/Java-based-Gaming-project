package seda_project.control_alt_defeat.gamebox.tetris.model;

public class Piece {
    public PieceShape shapeData;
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
