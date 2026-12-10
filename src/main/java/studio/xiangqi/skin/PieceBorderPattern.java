package studio.xiangqi.skin;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

// 棋子外圈阴刻/浮雕边纹接口与 5 种传统纹样（单位圆坐标系）
@FunctionalInterface
public interface PieceBorderPattern {
    // 使用画笔当前设置的颜色绘制边纹
    void draw(GraphicsContext g);

    // 完整版绘制方法：允许调用方精确传入主墨色、凹槽暗影色、斜坡高光色与环带底色
    default void draw(GraphicsContext g, Color ink, Color shadow, Color highlight, Color bandTint) {
        g.save();
        g.setStroke(ink);
        draw(g);
        g.restore();
    }

    // 5 种内置传统边纹风格
    enum Style implements PieceBorderPattern {
        PLAIN("素圈"),
        KEY("回纹"),
        THUNDER("云雷纹"),
        LOTUS("莲花纹"),
        TEETH("兽纹齿圈");

        private final String label;

        Style(String label) {
            this.label = label;
        }

        @Override public String toString() { return label; }

        // 简化入口：当调用方没有单独传 shadow/highlight 时，从画笔当前的 stroke 颜色自动推导出配套光影色
        @Override
        public void draw(GraphicsContext g) {
            // 如果 g.getStroke() 是纯色 Color，就顺便赋值给局部变量 c
            Color ink = g.getStroke() instanceof Color c ? c : Color.web("#3b2c1e");
            Color shadow = ink.darker().deriveColor(0, 1, .6, .48);
            Color highlight = Color.rgb(255, 250, 236, .48);
            Color band = Color.rgb(32, 22, 12, .07);
            draw(g, ink, shadow, highlight, band);
        }

        // 完整的三步雕刻流程：先压暗底槽环带 -> 再车削内外双轨 -> 最后绕圆周雕刻专属纹样
        @Override
        public void draw(GraphicsContext g, Color ink, Color shadow, Color highlight, Color bandTint) {
            g.save();
            // 线条端点和拐角默认采用圆角，让雕刻刀口柔和自然
            g.setLineCap(StrokeLineCap.ROUND);
            g.setLineJoin(StrokeLineJoin.ROUND);

            // 第 1 步：画一圈微微下陷的环形纹饰底带（半径 0.76 ~ 0.945 之间略暗于棋面）
            g.save();
            g.beginPath();
            g.arc(0, 0, .945, .945, 0, 360);
            g.closePath();
            g.setFill(new RadialGradient(0, 0, 0, 0, .95, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.TRANSPARENT),
                    new Stop(.79, Color.TRANSPARENT),
                    new Stop(.81, bandTint),
                    new Stop(.97, bandTint.deriveColor(0, 1, .92, 1.25)),
                    new Stop(1, Color.TRANSPARENT)));
            g.fill();
            g.restore();

            // 第 2 步：在纹饰带的外缘 (0.94) 和内缘 (0.765) 各车出一圈三层阴刻轨道线
            carvedRing(g, .94, .022, ink, shadow, highlight);
            carvedRing(g, .765, .020, ink, shadow, highlight);

            // 第 3 步：按所选风格在轨道之间雕刻具体纹样
            switch (this) {
                case PLAIN -> drawPlain(g, ink, shadow, highlight);
                case KEY -> drawKey(g, ink, shadow, highlight);
                case THUNDER -> drawThunder(g, ink, shadow, highlight);
                case LOTUS -> drawLotus(g, ink, shadow, highlight);
                case TEETH -> drawTeeth(g, ink, shadow, highlight);
            }
            g.restore();
        }

        // 画一圈带 3D 阴刻效果的同心圆轨道
        private static void carvedRing(GraphicsContext g, double r, double width,
                                       Color ink, Color shadow, Color highlight) {
            double d = r * 2;
            g.setStroke(shadow);
            g.setLineWidth(width * 1.15);
            g.strokeOval(-r - .007, -r - .008, d, d);

            g.setStroke(highlight);
            g.setLineWidth(width * 1.05);
            g.strokeOval(-r + .009, -r + .010, d, d);

            g.setStroke(ink);
            g.setLineWidth(width);
            g.strokeOval(-r, -r, d, d);
        }

        // ：古典车床旋出的两条极细同心辅助线 + 最外圈柔和倒角高光
        private static void drawPlain(GraphicsContext g, Color ink, Color shadow, Color highlight) {
            carvedRing(g, .895, .011, alpha(ink, .55), alpha(shadow, .45), alpha(highlight, .55));
            carvedRing(g, .810, .010, alpha(ink, .48), alpha(shadow, .40), alpha(highlight, .50));
            g.setStroke(alpha(highlight, .38));
            g.setLineWidth(.014);
            g.strokeOval(-.965, -.965, 1.93, 1.93);
        }

        // ：绕圆周等距排列 16 个首尾相接的方形回旋折线单元
        private static void drawKey(GraphicsContext g, Color ink, Color shadow, Color highlight) {
            int count = 16;
            // 计算单个回纹单元的半宽（弧长 ≈ 2πr / count，一半即 πr / count），保证相邻单元严丝合缝
            double halfSpan = Math.PI * .852 / count;
            for (int i = 0; i < count; i++) {
                g.save();
                g.rotate(i * 360.0 / count);
                g.translate(0, -.852);
                // 传入一个 Lambda 表达式（Runnable）作为“路径描边配方”，交给 embossPath 画三层浮雕
                embossPath(g, .018, ink, shadow, highlight, () -> {
                    g.setLineJoin(StrokeLineJoin.MITER);
                    g.beginPath();
                    g.moveTo(-halfSpan, .058);
                    g.lineTo(-halfSpan * .82, .058);
                    g.lineTo(-halfSpan * .82, -.058);
                    g.lineTo(halfSpan * .78, -.058);
                    g.lineTo(halfSpan * .78, .038);
                    g.lineTo(-halfSpan * .38, .038);
                    g.lineTo(-halfSpan * .38, -.016);
                    g.lineTo(halfSpan * .32, -.016);
                    g.moveTo(halfSpan * .78, .058);
                    g.lineTo(halfSpan, .058);
                });
                g.restore();
            }
        }

        // ：12 组左右对称的收窄双螺旋卷云纹 + 相邻卷云之间的衔接圆点
        private static void drawThunder(GraphicsContext g, Color ink, Color shadow, Color highlight) {
            int count = 12;
            for (int i = 0; i < count; i++) {
                g.save();
                g.rotate(i * 360.0 / count);
                g.translate(0, -.852);
                // 先在云头垫一层柔和的浅色高光底，增加饱满度
                g.setFill(alpha(highlight, .22));
                g.fillOval(-.065, -.055, .13, .08);
                embossPath(g, .0175, ink, shadow, highlight, () -> {
                    g.beginPath();
                    // sign = -1 画左旋涡，sign = +1 画右旋涡，左右镜像对称
                    for (int sign : new int[]{-1, 1}) {
                        for (int j = 0; j <= 34; j++) {
                            double t = j / 34.0; // 参数 t 从 0 走到 1
                            double a = t * Math.PI * 2.65; // 螺旋旋转角度（约 1.3 圈）
                            double shrink = 1.0 - .86 * t; // 越往里卷，半径线性收缩到原来的 14%
                            double x = sign * (.112 - .112 * shrink * Math.cos(a));
                            double y = -.062 * shrink * Math.sin(a) + .008 * Math.cos(a);
                            if (j == 0) {
                                g.moveTo(x, y);
                            } else {
                                g.lineTo(x, y);
                            }
                        }
                    }
                });
                // 在两组云雷纹之间点一颗小圆珠作为过渡
                g.setFill(alpha(ink, .82));
                g.fillOval(.195, -.011, .022, .022);
                g.restore();
            }
        }

        // ：18 瓣重瓣莲花，含浅浮雕底面、外瓣轮廓、内瓣与中脉
        private static void drawLotus(GraphicsContext g, Color ink, Color shadow, Color highlight) {
            int count = 18;
            for (int i = 0; i < count; i++) {
                g.save();
                g.rotate(i * 360.0 / count);
                g.translate(0, -.852);

                // 1. 用四段二次贝塞尔曲线（quadraticCurveTo）围出一片饱满的莲瓣并填充淡淡高光
                g.beginPath();
                g.moveTo(-.132, .058);
                g.quadraticCurveTo(-.108, -.018, 0, -.074);
                g.quadraticCurveTo(.108, -.018, .132, .058);
                g.quadraticCurveTo(0, .026, -.132, .058);
                g.closePath();
                g.setFill(alpha(highlight, .22));
                g.fill();

                // 2. 用三层阴刻描出外层大花瓣轮廓
                embossPath(g, .016, ink, shadow, highlight, () -> {
                    g.beginPath();
                    g.moveTo(-.132, .058);
                    g.quadraticCurveTo(-.108, -.018, 0, -.074);
                    g.quadraticCurveTo(.108, -.018, .132, .058);
                    g.quadraticCurveTo(0, .026, -.132, .058);
                });

                // 3. 勾勒内层小重瓣与中间的花瓣叶脉
                g.setStroke(alpha(ink, .62));
                g.setLineWidth(.010);
                g.beginPath();
                g.moveTo(-.076, .042);
                g.quadraticCurveTo(-.055, -.004, 0, -.042);
                g.quadraticCurveTo(.055, -.004, .076, .042);
                g.moveTo(0, .030);
                g.lineTo(0, -.036);
                g.stroke();
                g.restore();
            }
        }

        // ：28 颗带左右阴阳切面的立体三角齿 + 齿间青铜铆钉
        private static void drawTeeth(GraphicsContext g, Color ink, Color shadow, Color highlight) {
            int count = 28;
            for (int i = 0; i < count; i++) {
                g.save();
                g.rotate(i * 360.0 / count);
                g.translate(0, -.852);

                // 1. 锯齿左半边（迎光面）：填浅色高光
                g.beginPath();
                g.moveTo(-.076, .064);
                g.lineTo(0, -.068);
                g.lineTo(0, .064);
                g.closePath();
                g.setFill(alpha(highlight, .30));
                g.fill();

                // 2. 锯齿右半边（背光面）：填暗影，立刻形成金字塔般的棱脊立体感
                g.beginPath();
                g.moveTo(0, -.068);
                g.lineTo(.076, .064);
                g.lineTo(0, .064);
                g.closePath();
                g.setFill(alpha(shadow, .32));
                g.fill();

                // 3. 锐利的三层阴刻三角形外框
                embossPath(g, .0145, ink, shadow, highlight, () -> {
                    g.setLineJoin(StrokeLineJoin.MITER);
                    g.beginPath();
                    g.moveTo(-.076, .064);
                    g.lineTo(0, -.068);
                    g.lineTo(.076, .064);
                    g.closePath();
                });

                // 4. 齿根处点一颗小青铜铆钉圆点
                g.setFill(alpha(ink, .72));
                g.fillOval(-.011, .022, .022, .022);
                g.restore();
            }
        }

        // 通用三层阴刻工具方法
        private static void embossPath(GraphicsContext g, double width, Color ink, Color shadow,
                                       Color highlight, Runnable trace) {
            g.save();
            g.translate(-.007, -.007);
            g.setStroke(shadow);
            g.setLineWidth(width * 1.15);
            trace.run();
            g.stroke();
            g.restore();

            g.save();
            g.translate(.008, .009);
            g.setStroke(highlight);
            g.setLineWidth(width * 1.05);
            trace.run();
            g.stroke();
            g.restore();

            g.save();
            g.setStroke(ink);
            g.setLineWidth(width);
            trace.run();
            g.stroke();
            g.restore();
        }

        // 按比例调整颜色透明度的辅助方法（Math.clamp 把结果安全限制在 [0, 1] 合法范围内）
        private static Color alpha(Color c, double a) {
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.clamp(c.getOpacity() * a, 0, 1));
        }
    }
}
