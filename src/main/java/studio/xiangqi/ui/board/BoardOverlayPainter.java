package studio.xiangqi.ui.board;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import studio.xiangqi.core.Move;
import studio.xiangqi.core.Position;

import java.util.List;

// 棋盘交互标线画师：上一步轨迹、合法落点与将军呼吸红光
final class BoardOverlayPainter {
    private static final double[] ARROW_DASHES = {6, 5};
    private static final RadialGradient CHECK_GLOW = new RadialGradient(
            0, 0, .5, .5, .5, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#b32422")),
            new Stop(.63, Color.rgb(230, 42, 32, .8)),
            new Stop(1, Color.TRANSPARENT)
    );

    // 复用的箭头三角形顶点缓冲，避免在每帧重绘时反复分配小数组
    private final double[] arrowX = new double[3];
    private final double[] arrowY = new double[3];

    // 绘制上一步起飞点标记 + 合法空位落点与虚线轨迹（在棋子本体之下）
    void drawUnderPieces(GraphicsContext g, Position position, Move last, int selectedRow, int selectedCol,
                         List<Move> legal, Color ink, boolean flipped) {
        if (last != null) {
            Point2D from = BoardGeometry.center(last.fromRow(), last.fromCol(), flipped);
            marker(g, from, ink, 19, 2, .77);
            g.setGlobalAlpha(.73);
            g.setFill(ink);
            g.fillOval(from.getX() - 3, from.getY() - 3, 6, 6);
            g.setGlobalAlpha(1);
        }
        for (int i = 0; i < legal.size(); i++) {
            Move target = legal.get(i);
            if (selectedRow == target.fromRow() && selectedCol == target.fromCol()) {
                arrow(g, target, ink, .46, 1.8, flipped);
            }
            if (position.at(target.toRow(), target.toCol()) != '.') {
                continue;
            }
            Point2D p = BoardGeometry.center(target.toRow(), target.toCol(), flipped);
            g.setFill(ink);
            g.setGlobalAlpha(.18);
            g.fillOval(p.getX() - 11, p.getY() - 11, 22, 22);
            g.setGlobalAlpha(.96);
            g.fillOval(p.getX() - 5, p.getY() - 5, 10, 10);
            g.setGlobalAlpha(1);
        }
    }

    // 绘制落地高亮框、可吃目标外框、AI 提示箭头与当前选中粗框（在棋子本体之上）
    void drawOverPieces(GraphicsContext g, Position position, Move last, int selectedRow, int selectedCol,
                        List<Move> legal, Color ink, boolean flipped, boolean landed) {
        if (landed && last != null) {
            marker(g, BoardGeometry.center(last.toRow(), last.toCol(), flipped), ink, 30, 2.15, .94);
        }
        for (int i = 0; i < legal.size(); i++) {
            Move target = legal.get(i);
            if (position.at(target.toRow(), target.toCol()) != '.') {
                marker(g, BoardGeometry.center(target.toRow(), target.toCol(), flipped), ink, 30.5, 3.4, 1);
            }
        }
        if (selectedRow >= 0 && selectedCol >= 0) {
            marker(g, BoardGeometry.center(selectedRow, selectedCol, flipped), ink, 30.5, 3.6, 1);
        }
    }

    // 在底层 glow 画布绘制被将军老将脚下的呼吸红光
    void drawCheckGlow(GraphicsContext under, int checkedKing, boolean flipped, long now) {
        if (checkedKing < 0) {
            return;
        }
        Point2D p = BoardGeometry.center(checkedKing / 9, checkedKing % 9, flipped);
        double breath = .5 + .5 * Math.sin(now / 225_000_000.0);
        double radius = 35 + breath * 7;
        under.setGlobalAlpha(.6 + .4 * breath);
        under.setFill(CHECK_GLOW);
        under.fillOval(p.getX() - radius, p.getY() - radius * .93, 2 * radius, 1.86 * radius);
        under.setGlobalAlpha(1);
    }

    // 绘制首尾避让棋子中心的虚线指示箭头
    private void arrow(GraphicsContext g, Move move, Color ink, double opacity, double width, boolean flipped) {
        Point2D a = BoardGeometry.center(move.fromRow(), move.fromCol(), flipped);
        Point2D b = BoardGeometry.center(move.toRow(), move.toCol(), flipped);
        double dx = b.getX() - a.getX(), dy = b.getY() - a.getY(), length = Math.hypot(dx, dy);
        if (length < 1) {
            return;
        }
        double ux = dx / length, uy = dy / length;
        double endX = b.getX() - 17 * ux, endY = b.getY() - 17 * uy;
        double headX = endX - 11 * ux, headY = endY - 11 * uy;

        g.save();
        g.setGlobalAlpha(opacity);
        g.setStroke(ink);
        g.setLineWidth(width);
        g.setLineDashes(ARROW_DASHES);
        g.strokeLine(a.getX() + 23 * ux, a.getY() + 23 * uy, headX, headY);
        arrowX[0] = endX;
        arrowX[1] = headX - 5.5 * uy;
        arrowX[2] = headX + 5.5 * uy;
        arrowY[0] = endY;
        arrowY[1] = headY + 5.5 * ux;
        arrowY[2] = headY - 5.5 * ux;
        g.setFill(ink);
        g.fillPolygon(arrowX, arrowY, 3);
        g.restore();
    }

    // 绘制类似相机取景器四角的四段圆弧定位框
    private static void marker(GraphicsContext g, Point2D p, Color color, double radius, double weight, double opacity) {
        g.setGlobalAlpha(opacity);
        g.setStroke(color);
        g.setLineWidth(weight);
        for (int corner = 0; corner < 4; corner++) {
            g.strokeArc(p.getX() - radius, p.getY() - radius * .92, radius * 2, radius * 1.84,
                    22 + corner * 90, 46, ArcType.OPEN);
        }
        g.setGlobalAlpha(1);
    }
}
