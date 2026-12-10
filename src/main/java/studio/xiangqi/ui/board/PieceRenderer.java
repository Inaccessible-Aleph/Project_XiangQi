package studio.xiangqi.ui.board;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.*;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import studio.xiangqi.skin.CalligraphyGlyph;
import studio.xiangqi.skin.PieceFontFamily;
import studio.xiangqi.skin.PieceTexture;
import studio.xiangqi.skin.ThemeProfile;

// 单枚棋子离屏渲染器：侧面厚度、底面材质、阴刻边纹与矢量书法刻字
public final class PieceRenderer {
    // 私有构造方法：这是一个纯静态工具类，不需要（也不允许）用 new PieceRenderer() 创建对象
    private PieceRenderer() {}

    // 在指定画布坐标 (x, y) 处绘制一颗指定半径的立体棋子
    public static void renderPiece(GraphicsContext gc, char piece, double x, double y,
                                   double radius, ThemeProfile theme) {
        // 防御性校验：半径必须是有限的正数（排除 0、负数、NaN、Infinity）
        if (!(radius > 0) || !Double.isFinite(radius)) {
            throw new IllegalArgumentException("半径须为有限正数");
        }
        PieceTexture texture = theme.piece();
        // FEN 约定：大写字母是红方，小写字母是黑方
        boolean red = Character.isUpperCase(piece);
        Color ink = texture.pigment(red);
        boolean dark = texture.face().getBrightness() < .45;

        // 保存外部画笔状态，并用 try-finally 确保哪怕中途出异常也一定会执行 gc.restore()
        gc.save();
        try {
            gc.translate(x, y);
            gc.scale(radius, radius * .94);

            // ====== 第 1 层：棋子压在棋盘上的柔和接触阴影 ======
            gc.setFill(new RadialGradient(0, 0, .5, .5, .5, true, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(18, 12, 6, .58)),
                    new Stop(.68, Color.rgb(22, 16, 8, .28)),
                    new Stop(1, Color.TRANSPARENT)));
            gc.fillOval(-1.08, -.68, 2.38, 2.24);

            // ====== 第 2 层：车床旋出的圆柱形棋身厚度侧壁（Skirt） ======
            Color edgeDark = texture.edge().darker();
            Color edgeMid = texture.edge();
            Color edgeLit = texture.edge().interpolate(texture.light(), .42);
            gc.setFill(new LinearGradient(-1, 0, 1, 0, false, CycleMethod.NO_CYCLE,
                    new Stop(0, edgeLit),
                    new Stop(.22, edgeMid),
                    new Stop(.72, edgeDark),
                    new Stop(.92, edgeMid.deriveColor(0, 1, .88, 1)),
                    new Stop(1, edgeDark)));
            gc.fillOval(-1, -.77, 2, 2);
            gc.setStroke(Color.rgb(10, 6, 3, .35));
            gc.setLineWidth(.022);
            gc.strokeOval(-.99, -.76, 1.98, 1.98);

            // ====== 第 3 层：微拱棋面 + 程序化材质纹理 + 玉石透光 + 镜面高光 ======
            gc.save();
            // 建立半径 1.0 的圆形裁剪区（clip）：接下来画的任何纹理、高光都不会溢出棋子圆面之外
            gc.beginPath();
            gc.arc(0, 0, 1, 1, 0, 360);
            gc.closePath();
            gc.clip();

            // 3.1 棋面基础球面明暗渐变（高光点在左上方 (-0.26, -0.30)，模拟微凸穹顶受光）
            gc.setFill(new RadialGradient(-35, .36, -.26, -.30, 1.38, false, CycleMethod.NO_CYCLE,
                    new Stop(0, texture.light()),
                    new Stop(.44, texture.face()),
                    new Stop(.86, texture.edge().interpolate(texture.face(), .42)),
                    new Stop(1, texture.edge())));
            gc.fillRect(-1.05, -1.05, 2.1, 2.1);

            // 3.2 绘制专属材质纹理（象牙史氏纹、金丝楠木金丝、和田玉棉絮、玛瑙环带等）
            texture.detail(gc);

            // 3.3 半透明玉石的“次表面散射”微光（光线穿过玉体后从右下方柔和透出）
            if (texture.translucency() > 0) {
                gc.setFill(new RadialGradient(0, 0, .42, .46, .88, false, CycleMethod.NO_CYCLE,
                        new Stop(0, alpha(texture.light(), .34 * texture.translucency())),
                        new Stop(.65, alpha(texture.face(), .14 * texture.translucency())),
                        new Stop(1, Color.TRANSPARENT)));
                gc.fillRect(-1.05, -1.05, 2.1, 2.1);
            }

            // 3.4 表面抛光镜面高光（光泽度 gloss 越高，左上角的温润光斑越亮）
            double gloss = texture.gloss();
            if (gloss > .05) {
                gc.setFill(new RadialGradient(0, 0, -.36, -.44, .68, false, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(255, 253, 246, .34 * gloss)),
                        new Stop(.55, Color.rgb(255, 250, 238, .10 * gloss)),
                        new Stop(1, Color.TRANSPARENT)));
                gc.fillOval(-1, -1, 1.55, 1.32);
            }

            // 3.5 棋面最外缘的一圈倒角反光棱线（左上迎光亮、右下背光暗）
            gc.setStroke(new LinearGradient(-1, -1, 1, 1, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 252, 240, dark ? .30 : .52)),
                    new Stop(.5, Color.TRANSPARENT),
                    new Stop(1, Color.rgb(18, 12, 6, .28))));
            gc.setLineWidth(.042);
            gc.strokeOval(-.98, -.98, 1.96, 1.96);
            gc.restore(); // 解除圆形裁剪区

            // ====== 第 4 层：3D 阴刻/浮雕传统边纹 ======
            Color grooveShadow = dark ? Color.rgb(8, 6, 5, .75) : texture.edge().darker().deriveColor(0, 1, .58, .58);
            Color bevelLight = dark ? Color.rgb(255, 246, 224, .30) : Color.rgb(255, 252, 242, .68);
            Color bandTint = dark ? Color.rgb(0, 0, 0, .20) : Color.rgb(42, 28, 14, .065);
            theme.border().draw(gc, ink, grooveShadow, bevelLight, bandTint);

            // ====== 第 5 层：V 形阴刻填漆书法文字 ======
            String text = glyph(piece);
            if (!text.isEmpty()) {
                drawCalligraphy(gc, text.charAt(0), theme.font(), ink, grooveShadow, bevelLight, red, dark);
            }
        } finally {
            gc.restore();
        }
    }

    // 绘制棋子正中的 V 形阴刻填漆书法字（双轨架构：优先真迹 TTF，默认 12 字矢量毛笔字库）
    private static void drawCalligraphy(GraphicsContext gc, char ch, PieceFontFamily hand,
                                        Color ink, Color grooveShadow, Color bevelLight,
                                        boolean red, boolean dark) {
        // 轨道 1：如果资源里打包了真实 TTF 字体，直接用文字渲染通道
        Font bundled = hand.bundledFont(1.12);
        if (bundled != null) {
            drawBundledFont(gc, ch, bundled, ink, grooveShadow, bevelLight, red, dark);
            return;
        }
        // 轨道 2：取出预烘焙好的矢量毛笔缎带字形
        CalligraphyGlyph vector = hand.vectorGlyph(ch);
        if (vector == null) {
            return;
        }

        // 将 [-1, 1] 的字形缩放到 0.62 倍，恰好稳稳落在内圈边纹轨道 (r = 0.765) 以内
        double scale = 0.62;
        gc.save();
        gc.translate(0, -.01);
        gc.scale(scale, scale);
        // NON_ZERO 填充规则
        gc.setFillRule(FillRule.NON_ZERO);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);

        gc.save();
        gc.translate(.032, .034);
        vector.traceAll(gc);
        gc.setFill(bevelLight);
        gc.fill();
        gc.restore();

        // Pass 2（左上偏移）：刻槽左上内壁深影（模拟 V 形凹槽切入棋面的物理深度）
        Color trenchWall = dark ? Color.rgb(5, 4, 3, .85) : ink.darker().darker().deriveColor(0, 1.05, .42, .80);
        gc.save();
        gc.translate(-.026, -.028);
        vector.traceAll(gc);
        gc.setFill(trenchWall);
        gc.fill();
        gc.restore();

        // Pass 3（正位填充）
        Paint lacquer = new LinearGradient(-.6, -.7, .6, .7, false, CycleMethod.NO_CYCLE,
                new Stop(0, ink.deriveColor(0, 1.06, dark ? .82 : .70, 1)),
                new Stop(.45, ink),
                new Stop(.84, ink.deriveColor(0, 1.08, dark ? 1.14 : 1.16, 1)),
                new Stop(1, ink.deriveColor(0, 1.04, dark ? .94 : .86, 1)));
        vector.traceAll(gc);
        gc.setFill(lacquer);
        gc.fill();

        // Pass 4（字形裁剪 + 漆面釉光）
        gc.save();
        vector.traceAll(gc);
        gc.clip();
        Color sheen = red ? Color.rgb(255, 226, 208, dark ? .20 : .26)
                : Color.rgb(240, 246, 234, dark ? .22 : .18);
        gc.setFill(new LinearGradient(-.4, -.6, .6, .7, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.TRANSPARENT),
                new Stop(.52, Color.TRANSPARENT),
                new Stop(.78, sheen),
                new Stop(1, Color.TRANSPARENT)));
        gc.fillRect(-1.2, -1.2, 2.4, 2.4);
        gc.restore();

        gc.restore();
    }

    // 当加载到外部真迹 TTF 字体时，同样使用“右下高光 -> 左上槽影 -> 渐变主漆 -> 细边釉光”四层工艺渲染文字
    private static void drawBundledFont(GraphicsContext gc, char ch, Font bundled,
                                        Color ink, Color grooveShadow, Color bevelLight,
                                        boolean red, boolean dark) {
        String s = String.valueOf(ch);
        gc.save();
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.setFont(bundled);
        gc.setFill(bevelLight);
        gc.fillText(s, .020, -.002);
        gc.setFill(grooveShadow);
        gc.fillText(s, -.018, -.036);
        Paint lacquer = new LinearGradient(0, -.55, 0, .55, false, CycleMethod.NO_CYCLE,
                new Stop(0, ink.deriveColor(0, 1.05, dark ? .86 : .76, 1)),
                new Stop(.5, ink),
                new Stop(1, ink.deriveColor(0, 1.08, dark ? 1.10 : 1.12, 1)));
        gc.setFill(lacquer);
        gc.fillText(s, 0, -.020);
        gc.setStroke(alpha(red ? Color.rgb(255, 225, 208, .22) : Color.rgb(235, 240, 230, .18), .22));
        gc.setLineWidth(.008);
        gc.strokeText(s, .010, -.010);
        gc.restore();
    }

    // 构造指定不透明度的新颜色对象
    private static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.clamp(a, 0, 1));
    }

    // 把内部 FEN 棋子字母映射为棋盘上雕刻的传统汉字（大写红方、小写黑方）
    private static String glyph(char piece) {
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
}
