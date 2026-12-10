package studio.xiangqi.skin;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

import java.util.Random;

// 棋盘材质接口与 5 种程序化古风材质实现（696x696 设计坐标系）
public interface BoardMaterial {
    Color field();

    Color ink();

    // 在 696×696 的设计空间内，用画笔 g 绘制材质的专属纹理（木纹、玉絮、竹编等）
    void grain(GraphicsContext g);

    default Color frameLight() { return field().deriveColor(0, 1.05, .82, 1); }
    default Color frameMid()   { return field().deriveColor(0, 1.08, .58, 1); }
    default Color frameDark()  { return field().deriveColor(0, 1.05, .36, 1); }
    default Color inlay()      { return field().interpolate(Color.WHITE, .46); }

    enum Style implements BoardMaterial {
        KAYA("榧木", "#dfb879", "#543520", "#a67540", "#7c5228", "#4d3116", "#f2dcaf"),
        JADE("墨玉", "#2e4d48", "#e6d2a4", "#446c64", "#243f3a", "#142724", "#d9c596"),
        BAMBOO("竹席", "#c8cc9c", "#3a4f33", "#989b6a", "#6e7349", "#464b2e", "#e8ebc8"),
        BRONZE("青铜", "#7f8f79", "#24352e", "#61725d", "#455443", "#293428", "#c2b687"),
        PAPER("宣纸", "#efe7d2", "#3e3a32", "#8e7355", "#69523a", "#433322", "#e3d4b4");

        // 中文显示名，供商城和设置界面展示
        private final String label;
        // 预先解析好的 6 种 Color 对象（盘面色、墨线色、外框亮/中/暗三色、镶嵌细线色）
        private final Color field, ink, frameLight, frameMid, frameDark, inlay;

        // 枚举构造方法
        Style(String label, String field, String ink,
              String frameLight, String frameMid, String frameDark, String inlay) {
            this.label = label;
            this.field = Color.web(field);
            this.ink = Color.web(ink);
            this.frameLight = Color.web(frameLight);
            this.frameMid = Color.web(frameMid);
            this.frameDark = Color.web(frameDark);
            this.inlay = Color.web(inlay);
        }

        @Override public String toString() { return label; }
        @Override public Color field() { return field; }
        @Override public Color ink() { return ink; }
        @Override public Color frameLight() { return frameLight; }
        @Override public Color frameMid() { return frameMid; }
        @Override public Color frameDark() { return frameDark; }
        @Override public Color inlay() { return inlay; }

        // 材质纹理绘制总入口
        @Override
        public void grain(GraphicsContext g) {
            // 给 Random 传入固定种子（2718L + 枚举序号 * 97L）
            Random random = new Random(2718L + ordinal() * 97L);

            // g.save() 把当前画笔状态（颜色、线宽、变换矩阵等）压栈保存，画完后用 g.restore() 还原
            g.save();

            switch (this) {
                case KAYA -> drawKaya(g, random);
                case JADE -> drawJade(g, random);
                case BAMBOO -> drawBamboo(g, random);
                case BRONZE -> drawBronze(g, random);
                case PAPER -> drawPaper(g, random);
            }

            // 在所有材质最上层叠加一层柔和的“暗角包浆（vignette）”径向渐变
            g.setFill(new RadialGradient(0, 0, 348, 348, 420, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.TRANSPARENT),
                    new Stop(.72, Color.TRANSPARENT),
                    new Stop(1, Color.rgb(20, 14, 8, this == JADE ? .28 : .14))));
            g.fillRect(0, 0, 696, 696);

            // 恢复进入本方法前的画笔状态
            g.restore();
        }

        // 绘制【榧木】质感：纵向波动的年轮木纹 + 细密木导管毛孔 + 左上方打蜡温润光泽
        private void drawKaya(GraphicsContext g, Random rnd) {
            // 1. 画 165 条横向延伸、带细微年轮起伏的木纤维线条
            for (int i = 0; i < 165; i++) {
                double y = rnd.nextDouble() * 720; // 线条基础纵坐标
                double phase = rnd.nextDouble() * 12; // 随机相位，让每条木纹的波峰错开
                double amp = 1.6 + rnd.nextDouble() * 3.4; // 波动幅度
                boolean warm = i % 3 == 0; // 每 3 条中有 1 条偏暖金棕，其余偏深棕
                g.setStroke(warm ? Color.rgb(168, 108, 48, .12) : Color.rgb(102, 62, 26, .11));
                g.setLineWidth(.55 + rnd.nextDouble() * .95);
                g.beginPath();
                // 每隔 12 像素采一个点，叠加大小两个正弦/余弦波模拟真实木材的柔和弯曲
                for (int x = 0; x <= 704; x += 12) {
                    double z = y + amp * Math.sin(x / 88.0 + phase) + .7 * Math.cos(x / 27.0 + phase);
                    if (x == 0) {
                        g.moveTo(x, z); // 起点落笔
                    } else {
                        g.lineTo(x, z); // 连线到下一个采样点
                    }
                }
                g.stroke(); // 真正把刚才描绘的路径画出来
            }
            // 2. 画 380 条极短的细小木纹毛孔
            g.setStroke(Color.rgb(92, 54, 24, .09));
            g.setLineWidth(.6);
            for (int i = 0; i < 380; i++) {
                double x = rnd.nextDouble() * 696;
                double y = rnd.nextDouble() * 696;
                g.strokeLine(x, y, x + 4 + rnd.nextDouble() * 9, y + rnd.nextDouble() - .5);
            }
            // 3. 左上角 (210, 190) 打一层淡暖白径向高光，模拟木蜡油打磨后的温润反光
            g.setFill(new RadialGradient(0, 0, 210, 190, 380, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 244, 214, .18)),
                    new Stop(.55, Color.rgb(255, 238, 198, .05)),
                    new Stop(1, Color.TRANSPARENT)));
            g.fillRect(0, 0, 696, 696);
        }

        // 绘制【墨玉】质感：半透明内部“棉絮”云团 + 斜向矿物玉筋 + 冷调抛光斜向反光
        private void drawJade(GraphicsContext g, Random rnd) {
            // 1. 28 团半透明径向渐变圆，模拟玉石内部的棉絮状结构
            for (int i = 0; i < 28; i++) {
                double x = rnd.nextDouble() * 696;
                double y = rnd.nextDouble() * 696;
                double r = 45 + rnd.nextDouble() * 110;
                g.setFill(new RadialGradient(0, 0, x, y, r, false, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(122, 186, 162, .11)),
                        new Stop(.5, Color.rgb(88, 148, 128, .05)),
                        new Stop(1, Color.TRANSPARENT)));
                g.fillOval(x - r, y - r, 2 * r, 2 * r);
            }
            // 2. 95 条斜向走势（-0.42 * x）并带有正弦抖动的矿脉纹理（1/4 为淡金丝，其余为深翠纹）
            for (int i = 0; i < 95; i++) {
                double y = rnd.nextDouble() * 920 - 60;
                double phase = rnd.nextDouble() * 9;
                g.setStroke(i % 4 == 0 ? Color.rgb(228, 212, 168, .07) : Color.rgb(16, 34, 30, .16));
                g.setLineWidth(.6 + rnd.nextDouble() * 1.1);
                g.beginPath();
                for (int x = 0; x <= 704; x += 12) {
                    double z = y - .42 * x + 9 * Math.sin(x / 54.0 + phase) + 2.2 * Math.sin(x / 14.0 + phase);
                    if (x == 0) {
                        g.moveTo(x, z);
                    } else {
                        g.lineTo(x, z);
                    }
                }
                g.stroke();
            }
            // 3. 从左上 (0,0) 到右下 (696,696) 的线性渐变，制造玉面打磨后的清冷光泽
            g.setFill(new LinearGradient(0, 0, 696, 696, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(215, 245, 232, .12)),
                    new Stop(.45, Color.TRANSPARENT),
                    new Stop(1, Color.rgb(10, 22, 20, .18))));
            g.fillRect(0, 0, 696, 696);
        }

        // 绘制【竹席】质感：10×10 像素的横竖交替编织篾条 + 几道横向竹节印痕
        private void drawBamboo(GraphicsContext g, Random rnd) {
            // 1. 双重循环按 10×10 的格子平铺整个 696×696 棋盘
            for (int y = 0; y < 696; y += 10) {
                for (int x = 0; x < 696; x += 10) {
                    // 用 (格横序号 + 格纵序号) % 2 实现国际象棋盘式的“一横一竖”交错编织规律
                    boolean horiz = ((x / 10) + (y / 10)) % 2 == 0;
                    if (horiz) {
                        // 横向竹篾：上方画浅色高光带，下方画深色缝隙阴影
                        g.setFill(Color.rgb(245, 248, 220, .11));
                        g.fillRect(x, y + 1, 9, 3.2);
                        g.setFill(Color.rgb(64, 82, 46, .10));
                        g.fillRect(x, y + 6.5, 9, 2.5);
                    } else {
                        // 纵向竹篾：左侧画浅色高光带，右侧画深色缝隙阴影
                        g.setFill(Color.rgb(245, 248, 220, .09));
                        g.fillRect(x + 1, y, 3.2, 9);
                        g.setFill(Color.rgb(64, 82, 46, .11));
                        g.fillRect(x + 6.5, y, 2.5, 9);
                    }
                }
            }
            // 2. 画 6 条略带随机偏移的横向竹节线
            g.setStroke(Color.rgb(66, 86, 48, .12));
            g.setLineWidth(1.4);
            for (int i = 0; i < 6; i++) {
                double y = 70 + i * 112 + rnd.nextDouble() * 18;
                g.strokeLine(0, y, 696, y);
            }
        }

        // 绘制【青铜】质感：金属斜向拉丝光泽 + 氧化铜绿斑块 + 2200 颗铸造砂眼与古锈斑点
        private void drawBronze(GraphicsContext g, Random rnd) {
            // 1. 对角线金属光泽渐变
            g.setFill(new LinearGradient(0, 0, 696, 696, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(215, 220, 185, .14)),
                    new Stop(.5, Color.TRANSPARENT),
                    new Stop(1, Color.rgb(26, 38, 30, .16))));
            g.fillRect(0, 0, 696, 696);

            // 2. 36 块大小不一的氧化铜绿（verdigris）柔边晕染
            for (int i = 0; i < 36; i++) {
                double x = rnd.nextDouble() * 696;
                double y = rnd.nextDouble() * 696;
                double r = 24 + rnd.nextDouble() * 65;
                g.setFill(new RadialGradient(0, 0, x, y, r, false, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.rgb(92, 148, 126, .13)),
                        new Stop(1, Color.TRANSPARENT)));
                g.fillOval(x - r, y - r, 2 * r, 2 * r);
            }
            // 3. 2200 颗细小铸铜砂眼、金斑与暗锈点（按 i 的余数混排三种颜色）
            for (int i = 0; i < 2200; i++) {
                double d = .45 + rnd.nextDouble() * 2.2;
                g.setFill(i % 5 == 0 ? Color.rgb(186, 174, 128, .13)
                        : i % 3 == 0 ? Color.rgb(64, 118, 98, .12)
                        : Color.rgb(32, 46, 38, .13));
                g.fillOval(rnd.nextDouble() * 696, rnd.nextDouble() * 696, d, d * .78);
            }
        }

        // 绘制【宣纸】质感：边缘陈年茶渍泛黄 + 1800 根桑皮麻纤维短丝 + 260 颗云母微闪点
        private void drawPaper(GraphicsContext g, Random rnd) {
            // 1. 中间偏亮白、边缘微微泛茶黄的径向渐变
            g.setFill(new RadialGradient(0, 0, 348, 348, 390, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 252, 242, .22)),
                    new Stop(.72, Color.TRANSPARENT),
                    new Stop(1, Color.rgb(122, 104, 78, .18))));
            g.fillRect(0, 0, 696, 696);

            // 2. 1800 根随机方向的小纤维短线段，模拟手工抄纸的纸浆纹理
            g.setLineWidth(.55);
            for (int i = 0; i < 1800; i++) {
                double x = rnd.nextDouble() * 696;
                double y = rnd.nextDouble() * 696;
                double dx = (rnd.nextDouble() - .5) * 11;
                double dy = (rnd.nextDouble() - .5) * 6;
                g.setStroke(i % 4 == 0 ? Color.rgb(255, 250, 238, .28) : Color.rgb(112, 98, 76, .09));
                g.strokeLine(x, y, x + dx, y + dy);
            }
            // 3. 260 颗极小的暖白矿物质云母亮点
            g.setFill(Color.rgb(255, 248, 224, .32));
            for (int i = 0; i < 260; i++) {
                double d = .6 + rnd.nextDouble() * 1.1;
                g.fillOval(rnd.nextDouble() * 696, rnd.nextDouble() * 696, d, d);
            }
        }
    }
}
