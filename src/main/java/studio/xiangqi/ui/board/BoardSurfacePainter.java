package studio.xiangqi.ui.board;

import javafx.geometry.Point2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import studio.xiangqi.skin.BoardMaterial;

import java.util.List;

// 棋盘底板画师：木框立体倒角、网格线、九宫星位与楚河汉界
public final class BoardSurfacePainter {
    private static final String[] NUMERALS = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
    private static final int[] STARS = {0, 2, 4, 6, 8};
    // 自动探测本机最雅致的楷书/衬线中文字体，用于“楚河漢界”与中文路数
    private static final String SCRIPT = detectScriptFont();

    private BoardSurfacePainter() {}

    // 在 696×696 坐标系内绘制整张静态立体棋盘
    static void paintSurface(GraphicsContext g, BoardMaterial mat, boolean flipped) {
        Color fLight = mat.frameLight(), fMid = mat.frameMid(), fDark = mat.frameDark(), inlay = mat.inlay();
        Point2D[] outline = BoardGeometry.corners(.92, .80);

        // 1. 桌面柔和接触投影
        g.save();
        g.setEffect(new DropShadow(22, 2, 9, Color.rgb(0, 0, 0, .48)));
        g.translate(0, 10);
        fill(g, outline, fDark.darker());
        g.restore();

        // 2. 前侧与右侧的棋盘物理厚度裙边（Apron）
        Point2D[] front = {outline[3], outline[2], outline[2].add(0, 12), outline[3].add(0, 12)};
        fill(g, front, gradient(0, 650, 0, 676, fMid, fDark, fDark.darker()));
        Point2D[] side = {outline[1], outline[2], outline[2].add(0, 12), outline[1].add(0, 8)};
        fill(g, side, gradient(650, 0, 690, 680, fDark, fDark.darker(), fDark.darker()));

        // 3. 外层榫卯大框与镶嵌细线
        fill(g, outline, gradient(10, 10, 590, 680, fLight, fMid, fDark));
        rim(g, .895, .775, alpha(inlay, .55), 1.3);
        rim(g, .845, .73, alpha(fDark, .62), 1.0);

        // 4. 内凹阶梯框
        fill(g, BoardGeometry.corners(.805, .695), gradient(90, 45, 605, 625, fDark, fMid, fLight));

        // 5. 核心盘面底色 + 裁剪区域内绘制程序化材质纹理（榧木/墨玉/竹席/青铜/宣纸）
        fill(g, BoardGeometry.corners(.735, .625), gradient(110, 30, 580, 675,
                mat.field().interpolate(Color.WHITE, .16), mat.field(), mat.field().deriveColor(0, 1, .89, 1)));
        g.save();
        path(g, BoardGeometry.corners(.73, .62));
        g.clip();
        mat.grain(g);
        g.restore();

        // 6. 盘面内沿倒角阴影与亮线
        rim(g, .735, .625, alpha(fDark, .82), 1.45);
        rim(g, .705, .598, alpha(inlay, .58), .9);

        // 7. 四角 45° 榫卯斜接缝
        Point2D[] inner = BoardGeometry.corners(.735, .625);
        for (int i = 0; i < 4; i++) {
            Point2D a = outline[i], b = inner[i];
            g.setStroke(alpha(fDark, .85));
            g.setLineWidth(1.2);
            line(g, a, b);
            g.setStroke(alpha(inlay, .28));
            g.setLineWidth(.7);
            line(g, a.add(1, 1), b.add(1, 1));
        }

        // 8. 网格线、九宫斜线、星位、楚河汉界与路数标注
        drawGrid(g, mat, flipped);
    }

    private static void drawGrid(GraphicsContext g, BoardMaterial mat, boolean flipped) {
        Color ink = mat.ink();
        Color highlight = mat.inlay();
        g.setStroke(alpha(ink, .90));
        g.setLineWidth(1.45);
        for (int r = 0; r <= 9; r++) {
            line(g, BoardGeometry.project(r, 0), BoardGeometry.project(r, 8));
        }
        for (int c = 0; c <= 8; c++) {
            if (c == 0 || c == 8) {
                line(g, BoardGeometry.project(0, c), BoardGeometry.project(9, c));
            } else {
                line(g, BoardGeometry.project(0, c), BoardGeometry.project(4, c));
                line(g, BoardGeometry.project(5, c), BoardGeometry.project(9, c));
            }
        }
        for (int r : new int[]{0, 7}) {
            line(g, BoardGeometry.project(r, 3), BoardGeometry.project(r + 2, 5));
            line(g, BoardGeometry.project(r, 5), BoardGeometry.project(r + 2, 3));
        }
        rim(g, .078, .068, alpha(ink, .95), 2.1);
        rim(g, .034, .030, alpha(ink, .45), .8);
        for (int r : new int[]{3, 6}) {
            for (int c : STARS) {
                star(g, r, c);
            }
        }
        for (int r : new int[]{2, 7}) {
            star(g, r, 1);
            star(g, r, 7);
        }

        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFont(Font.font(SCRIPT, 31));
        for (int i = 0; i < 4; i++) {
            Point2D p = BoardGeometry.project(4.49, new double[]{1.37, 2.09, 5.91, 6.63}[i]);
            String ch = String.valueOf("楚河漢界".charAt(i));
            g.setFill(alpha(highlight, .36));
            g.fillText(ch, p.getX() + .9, p.getY() + 1.0);
            g.setFill(alpha(ink, .82));
            g.fillText(ch, p.getX(), p.getY());
        }
        for (int c = 0; c < 9; c++) {
            Point2D top = BoardGeometry.project(-.605, c);
            Point2D bottom = BoardGeometry.project(9.615, c);
            rankLabel(g, mat, flipped ? NUMERALS[c] : String.valueOf(c + 1), top, flipped);
            rankLabel(g, mat, flipped ? String.valueOf(9 - c) : NUMERALS[8 - c], bottom, !flipped);
        }
    }

    private static void rankLabel(GraphicsContext g, BoardMaterial mat, String text, Point2D p, boolean chinese) {
        g.setFill(alpha(mat.ink(), .82));
        g.setFont(Font.font(chinese ? SCRIPT : "Georgia", chinese ? 16 : 14));
        g.fillText(text, p.getX(), p.getY());
    }

    private static void star(GraphicsContext g, int row, int col) {
        Point2D p = BoardGeometry.project(row, col);
        g.setLineWidth(1.45);
        for (int dx : new int[]{-1, 1}) {
            if (col == 0 && dx < 0 || col == 8 && dx > 0) {
                continue;
            }
            for (int dy : new int[]{-1, 1}) {
                double x = p.getX() + dx * 4.7, y = p.getY() + dy * 4.4;
                g.beginPath();
                g.moveTo(x + dx * 6, y);
                g.lineTo(x, y);
                g.lineTo(x, y + dy * 5.5);
                g.stroke();
            }
        }
    }

    private static String miniChar(char piece) {
        return switch (piece) {
            case 'K' -> "帥"; case 'k' -> "將";
            case 'A' -> "仕"; case 'a' -> "士";
            case 'B' -> "相"; case 'b' -> "象";
            case 'N', 'n' -> "馬"; case 'R', 'r' -> "車";
            case 'C' -> "炮"; case 'c' -> "砲";
            case 'P' -> "兵"; case 'p' -> "卒";
            default -> "";
        };
    }

    private static String detectScriptFont() {
        List<String> families = Font.getFamilies();
        for (String candidate : List.of("KaiTi", "楷体", "Kaiti SC", "STKaiti", "BiauKai",
                "Noto Serif CJK SC", "Source Han Serif SC", "SimSun", "Microsoft YaHei", "Noto Sans CJK SC")) {
            if (families.stream().anyMatch(candidate::equalsIgnoreCase)) {
                return candidate;
            }
        }
        return "Serif";
    }

    private static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static LinearGradient gradient(double x1, double y1, double x2, double y2, Color a, Color b, Color c) {
        return new LinearGradient(x1, y1, x2, y2, false, CycleMethod.NO_CYCLE,
                new Stop(0, a), new Stop(.54, b), new Stop(1, c));
    }

    private static void line(GraphicsContext g, Point2D a, Point2D b) {
        g.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
    }

    private static void path(GraphicsContext g, Point2D[] points) {
        g.beginPath();
        g.moveTo(points[0].getX(), points[0].getY());
        for (int i = 1; i < points.length; i++) {
            g.lineTo(points[i].getX(), points[i].getY());
        }
        g.closePath();
    }

    private static void fill(GraphicsContext g, Point2D[] points, Paint paint) {
        g.setFill(paint);
        path(g, points);
        g.fill();
    }

    private static void rim(GraphicsContext g, double ranks, double files, Color ink, double width) {
        path(g, BoardGeometry.corners(ranks, files));
        g.setStroke(ink);
        g.setLineWidth(width);
        g.stroke();
    }
}
