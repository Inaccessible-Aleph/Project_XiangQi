package studio.xiangqi.ui.board;

import javafx.geometry.Point2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import studio.xiangqi.skin.PieceTexture;

import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;

// 吃子碎屑粒子系统：固定容量对象池 + 重力抛物线物理更新
public final class ParticleSystem {
    private record Chip(double x, double y, double vx, double vy, double size, double spin,
                        Color color, long born, double life) {}

    // 当前仍在空中飞舞的所有存活碎屑列表
    private final ArrayList<Chip> chips = new ArrayList<>();

    // 在指定落点迸发一圈吃子碎屑
    public void burst(Point2D center, PieceTexture texture, boolean red, long now) {
        // var 让编译器自动推断类型为 ThreadLocalRandom
        var random = ThreadLocalRandom.current();
        int count = random.nextInt(18, 26); // 随机生成 18~25 颗碎屑
        Color face = texture.face();
        Color ink = texture.pigment(red);

        for (int i = 0; i < count; i++) {
            // 把 360° (2π 弧度) 均匀分成 count 份，再加一点随机抖动，让碎屑均匀向四周炸开
            double angle = (i + random.nextDouble()) * Math.PI * 2 / count;
            double dx = Math.cos(angle); // 单位方向向量的 X 分量
            double dy = Math.sin(angle); // 单位方向向量的 Y 分量
            double speed = random.nextDouble(65, 138);
            double offset = random.nextDouble(11, 19); // 从棋子边缘（而非正圆心）开始飞出

            chips.add(new Chip(
                    center.getX() + offset * dx,
                    center.getY() + offset * dy,
                    speed * dx,
                    speed * dy - 30,
                    random.nextDouble(1.4, 3.1),
                    random.nextDouble(-650, 650),
                    face.interpolate(ink, random.nextDouble(.08, .92)), // 在材质底色和字漆色之间随机调色
                    now,
                    random.nextDouble(.34, .43)
            ));
        }
    }

    // 是否还有粒子在空中（BoardCanvas 据此决定是否继续运转 AnimationTimer）
    public boolean active() {
        return !chips.isEmpty();
    }

    // 立即清空所有粒子（如切换棋局、翻盘、关闭窗口时调用）
    public void clear() {
        chips.clear();
    }

    // 每帧渲染所有存活粒子，并顺便清理已经超时的粒子
    public void draw(GraphicsContext g, long now) {
        for (int i = chips.size() - 1; i >= 0; i--) {
            Chip p = chips.get(i);
            // 把纳秒差除以 1e9（10 的 9 次方）换算成经过的秒数 t
            double t = Math.max(0, (now - p.born) / 1e9);
            if (t >= p.life) {
                chips.remove(i); // 寿命耗尽，移除该碎屑
                continue;
            }
            // 高中物理抛体运动公式
            double x = p.x + p.vx * t;
            double y = p.y + p.vy * t + 155 * t * t;
            // 用余弦函数模拟扁平碎屑在空中高速翻滚时的透视宽度变化
            double stretch = .72 + .28 * Math.cos(Math.toRadians(p.spin * t));
            // 随时间推移线性降低不透明度（从 1.0 淡出到 0.0）
            g.setGlobalAlpha(1 - t / p.life);
            g.setFill(p.color);
            g.fillRoundRect(x - p.size * stretch, y - .55 * p.size,
                    2 * p.size * stretch, 1.1 * p.size, 1.1, 1.1);
        }
        // 画完必须把画笔全局透明度恢复回 1.0，避免影响其他绘制
        g.setGlobalAlpha(1);
    }
}
