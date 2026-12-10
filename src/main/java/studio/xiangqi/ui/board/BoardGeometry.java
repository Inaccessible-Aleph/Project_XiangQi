package studio.xiangqi.ui.board;

import javafx.geometry.Point2D;

// 696x696 棋盘设计坐标系、透视投影与鼠标点击坐标反算
final class BoardGeometry {
    // 棋盘标准逻辑设计尺寸（696 × 696），所有绘制与点击反算都先归一化到这一设计空间
    static final double WIDTH = 696;
    static final double HEIGHT = 696;

    // 预计算 90 个交叉点的投影坐标表，避免每帧重复计算
    private static final Point2D[] CENTERS = precomputeCenters();

    private BoardGeometry() {}

    // 微透视投影公式：把逻辑行列 (rank ∈ [0, 9], file ∈ [0, 8]) 映射到 696×696 设计坐标
    static Point2D project(double rank, double file) {
        double t = rank / 9;
        return new Point2D(
                WIDTH / 2 + (file - 4) * (66 + 3.1 * t),
                73 + 534 * t * (.945 + .055 * t)
        );
    }

    // 查表获取逻辑格点 (row, col) 在屏幕设计空间中的投影圆心
    static Point2D center(int row, int col, boolean flipped) {
        int index = row * 9 + col;
        return CENTERS[flipped ? 89 - index : index];
    }

    // 透视棋子缩放倍率：越靠近屏幕下方
    static double pieceScale(double displayRow) {
        return .965 + displayRow * .0055;
    }

    // 计算往标准 10×9 网格四周外扩 ranks 行、files 列后的梯形四个顶点
    static Point2D[] corners(double ranks, double files) {
        return new Point2D[]{
                project(-ranks, -files),
                project(-ranks, 8 + files),
                project(9 + ranks, 8 + files),
                project(9 + ranks, -files)
        };
    }

    // 鼠标像素坐标反算（project 的严格数学逆运算）
    static int hit(double sceneX, double sceneY, double originX, double originY,
                   double scale, double width, double height, boolean flipped) {
        if (scale <= 0 || width <= 0 || height <= 0) {
            return -1;
        }
        double x = (sceneX - originX) / scale;
        double y = (sceneY - originY) / scale;
        double discriminant = .945 * .945 + .22 * (y - 73) / 534;
        if (discriminant < 0) {
            return -1;
        }
        double t = (Math.sqrt(discriminant) - .945) / .11;
        int rank = (int) Math.round(t * 9);
        int file = (int) Math.round((x - WIDTH / 2) / (66 + 3.1 * t) + 4);
        if (rank < 0 || rank > 9 || file < 0 || file > 8) {
            return -1;
        }
        return flipped ? (9 - rank) * 9 + 8 - file : rank * 9 + file;
    }

    private static Point2D[] precomputeCenters() {
        Point2D[] points = new Point2D[90];
        for (int i = 0; i < points.length; i++) {
            points[i] = project(i / 9, i % 9);
        }
        return points;
    }
}
