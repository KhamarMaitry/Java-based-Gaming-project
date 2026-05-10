package seda_project.control_alt_defeat.gamebox.tetris.model;

public class Piece {
    public Tetromino type;
    public int x, y;
    public Point[] blocks;

    public Piece(Tetromino type) {
        this.type = type;
        this.blocks = new Point[4];
        for(int i=0; i<4; i++) {
            this.blocks[i] = new Point(type.getShape()[i].x(), type.getShape()[i].y());
        }
        this.x = 4;
        this.y = 1;
    }

    public void rotate() {
        if (type == Tetromino.O) return;
        for (int i = 0; i < 4; i++) {
            int nx = blocks[i].y();
            int ny = -blocks[i].x();
            blocks[i] = new Point(nx, ny);
        }
    }
    
    public void rotateBack() {
        if (type == Tetromino.O) return;
        for (int i = 0; i < 4; i++) {
            int nx = -blocks[i].y();
            int ny = blocks[i].x();
            blocks[i] = new Point(nx, ny);
        }
    }
}
