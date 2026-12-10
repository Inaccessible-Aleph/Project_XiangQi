package studio.xiangqi.skin;

import javafx.scene.text.Font;

// 棋子 5 种古典书法书体枚举（纯内置矢量字库，零外部字体依赖）
public enum PieceFontFamily {
    KAI("馆阁楷书"),
    CLERICAL("汉隶"),
    SEAL("战国古篆"),
    RUNNING("行楷"),
    SLENDER("瘦金体");

    private final String label;

    PieceFontFamily(String label) {
        this.label = label;
    }

    public Font bundledFont(double size) {
        return null;
    }

    // 获取该书体对应的 12 字矢量毛笔字形
    public CalligraphyGlyph vectorGlyph(char ch) {
        return CalligraphyVectorAtlas.glyph(this, ch);
    }

    @Override
    public String toString() {
        return label;
    }
}
