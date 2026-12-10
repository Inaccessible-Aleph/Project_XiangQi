package studio.xiangqi.skin;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 12 字象棋矢量毛笔字库缓存查询门面
public final class CalligraphyVectorAtlas {
    private static final Map<String, CalligraphyGlyph> CACHE = new ConcurrentHashMap<>();

    private CalligraphyVectorAtlas() {}

    // 获取指定书体、指定象棋汉字的预烘焙矢量字形（非象棋 12 字返回 null）
    public static CalligraphyGlyph glyph(PieceFontFamily hand, char ch) {
        List<StrokeDef> strokes = hand == PieceFontFamily.SEAL
                ? SealStrokeSkeletons.of(ch)
                : RegularStrokeSkeletons.of(ch);
        if (strokes == null) {
            return null;
        }
        return CACHE.computeIfAbsent(hand.name() + ':' + ch, k -> BrushRibbonBaker.bake(hand, strokes));
    }
}
