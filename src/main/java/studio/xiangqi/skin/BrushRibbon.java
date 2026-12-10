package studio.xiangqi.skin;

import javafx.scene.canvas.GraphicsContext;

// 单根预烘焙毛笔矢量缎带多边形（[-1, 1] 归一化字框）
public record BrushRibbon(double[] xs, double[] ys) {
    // 将这根毛笔缎带的闭合多边形顶点依次描绘到 Canvas 当前路径中
    public void trace(GraphicsContext gc) {
        if (xs.length < 3) {
            return;
        }
        gc.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) {
            gc.lineTo(xs[i], ys[i]);
        }
        gc.closePath();
    }
}
