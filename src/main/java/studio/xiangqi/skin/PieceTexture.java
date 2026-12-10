package studio.xiangqi.skin;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.*;

import java.util.Random;

// 棋子材质接口与 5 种程序化光学微纹理实现（单位圆坐标系）
public interface PieceTexture {
    Color face();

    default Color edge() { return face().deriveColor(0, 1, .62, 1); }

    default Color light() { return face().interpolate(Color.WHITE, .42); }

    // 计算棋子阴刻字槽里的填漆颜色（朱砂/墨汁 或 描金）
    default Color pigment(boolean red) {
        boolean dark = face().getBrightness() < .45;
        return Color.web(red ? dark ? "#f08a62" : "#a1261b" : dark ? "#e9d39a" : "#1f312b");
    }

    default double gloss() { return .35; }

    default double translucency() { return 0; }

    // 在单位圆 [-1, 1] 坐标系中绘制材质的专属内部纹理（默认空实现）
    default void detail(GraphicsContext g) { }

    // 7 种官方棋子材质实现
    enum Style implements PieceTexture {
        IVORY("象牙白", "#efdfb4", .45, .18),
        NANMU("金丝楠木", "#c0904f", .38, 0),
        JADE("和田青玉", "#a5c4ad", .62, .55),
        ROSEWOOD("红木", "#6e3f30", .48, 0),
        OBSIDIAN("黑曜石", "#28323b", .95, 0);

        private final String label;
        private final Color face;
        private final double gloss, translucency;

        Style(String label, String color, double gloss, double translucency) {
            this.label = label;
            face = Color.web(color);
            this.gloss = gloss;
            this.translucency = translucency;
        }

        public Color face() { return face; }
        public double gloss() { return gloss; }
        public double translucency() { return translucency; }
        public String toString() { return label; }

        // 根据具体材质绘制单位圆内的微纹理
        public void detail(GraphicsContext g) {
            Random rnd = new Random(31L * ordinal() + 7);
            g.save();
            switch (this) {
                case IVORY -> {
                    g.setLineWidth(.006);
                    for (int i = 0; i < 26; i++) {
                        double r = .2 + i * .045;
                        g.setStroke(Color.rgb(150, 118, 70, .05 + .03 * rnd.nextDouble()));
                        g.strokeArc(-1.6 - r, -r * .6, 2 * r, 2 * r, -40, 80, javafx.scene.shape.ArcType.OPEN);
                        g.strokeArc(1.6 - r, -r * .6, 2 * r, 2 * r, 140, 80, javafx.scene.shape.ArcType.OPEN);
                    }
                    // 叠加少量淡褐色自然微小斑点
                    speckle(g, rnd, 40, Color.rgb(160, 120, 60, .10), .012);
                }
                case NANMU, ROSEWOOD -> {
                    boolean gold = this == NANMU;
                    Color line = Color.rgb(60, 24, 10, .22);
                    // 1. 弦切面“山形年轮纹”
                    double cx = -.45 + rnd.nextDouble() * .3;
                    for (int i = 0; i < 22; i++) {
                        double k = .06 + i * .085 + rnd.nextDouble() * .02;
                        g.setStroke(line);
                        g.setLineWidth(.008 + rnd.nextDouble() * .014);
                        g.beginPath();
                        for (int s = 0; s <= 40; s++) {
                            double y = -1.1 + s * .055;
                            double x = cx + k + .55 * (y + .1) * (y + .1) * (.3 + k) + .02 * Math.sin(y * 9 + i);
                            if (s == 0) {
                                g.moveTo(x, y);
                            } else {
                                g.lineTo(x, y);
                            }
                        }
                        g.stroke();
                    }
                    // 2. 60 条纵向细短导管纹
                    for (int i = 0; i < 60; i++) {
                        double y = -1 + rnd.nextDouble() * 2;
                        double x = -1 + rnd.nextDouble() * 2;
                        g.setStroke(Color.rgb(20, 10, 4, .12));
                        g.setLineWidth(.006);
                        g.strokeLine(x, y, x + .02, y + .09 + rnd.nextDouble() * .1);
                    }
                    if (gold) {
                        // 3. 金丝楠木专属：70 道亮金色细短丝线（金丝闪光效应）
                        for (int i = 0; i < 70; i++) {
                            double x = -1 + rnd.nextDouble() * 2;
                            double y = -1 + rnd.nextDouble() * 2;
                            g.setStroke(Color.rgb(255, 222, 140, .18 + rnd.nextDouble() * .25));
                            g.setLineWidth(.01);
                            g.strokeLine(x, y, x + .03, y + .14);
                        }
                    }
                }
                case JADE -> {
                    // 1. 和田青玉专属：14 团半透明白玉“棉絮”云团
                    for (int i = 0; i < 14; i++) {
                        double x = -.8 + rnd.nextDouble() * 1.6;
                        double y = -.8 + rnd.nextDouble() * 1.6;
                        double r = .12 + rnd.nextDouble() * .3;
                        g.setFill(new RadialGradient(0, 0, x, y, r, false, CycleMethod.NO_CYCLE,
                                new Stop(0, Color.rgb(245, 252, 240, .28)),
                                new Stop(1, Color.rgb(245, 252, 240, 0))));
                        g.fillOval(x - r, y - r, 2 * r, 2 * r);
                    }
                    // 2. 3 条横穿棋面的柔和三次贝塞尔曲线（bezierCurveTo），模拟天然翠玉丝脉
                    g.setStroke(Color.rgb(60, 98, 74, .18));
                    g.setLineWidth(.012);
                    for (int i = 0; i < 3; i++) {
                        double y = -.6 + i * .5 + rnd.nextDouble() * .2;
                        g.beginPath();
                        g.moveTo(-1, y);
                        g.bezierCurveTo(-.4, y - .3, .2, y + .35, 1, y - .1);
                        g.stroke();
                    }
                }
                case OBSIDIAN -> {
                    g.setFill(new LinearGradient(-1, -1, 1, 1, false, CycleMethod.NO_CYCLE,
                            new Stop(0, Color.TRANSPARENT),
                            new Stop(.42, Color.rgb(150, 190, 210, .14)),
                            new Stop(.5, Color.rgb(200, 230, 240, .22)),
                            new Stop(.58, Color.rgb(150, 190, 210, .10)),
                            new Stop(1, Color.TRANSPARENT)));
                    g.fillOval(-1, -1, 2, 2);
                    speckle(g, rnd, 45, Color.rgb(210, 225, 235, .35), .008);
                }
            }
            g.restore();
        }

        // 通用辅助方法：在单位圆内随机撒上 count 个微小圆点（用于象牙斑点、黑檀木眼、黑曜石银星）
        private static void speckle(GraphicsContext g, Random rnd, int count, Color color, double size) {
            g.setFill(color);
            for (int i = 0; i < count; i++) {
                double x = -1 + rnd.nextDouble() * 2;
                double y = -1 + rnd.nextDouble() * 2;
                double d = size * (.5 + rnd.nextDouble());
                g.fillOval(x, y, d, d);
            }
        }
    }
}
