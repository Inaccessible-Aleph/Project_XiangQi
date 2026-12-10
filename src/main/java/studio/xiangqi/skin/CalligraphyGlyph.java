package studio.xiangqi.skin;

import javafx.scene.canvas.GraphicsContext;

import java.util.List;

// 单个象棋汉字在某书体下的预烘焙矢量字形集合
public record CalligraphyGlyph(List<BrushRibbon> ribbons) {
    // 开启新路径并描绘该字全部笔画轮廓，供调用方统一 fill() 或 clip()
    public void traceAll(GraphicsContext gc) {
        gc.beginPath();
        for (BrushRibbon r : ribbons) {
            r.trace(gc);
        }
    }
}
