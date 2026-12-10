package studio.xiangqi.skin;

import java.util.List;

// 皮肤预设工厂：同包封装 5 套经典棋盘/棋子/边纹/书体组合
public final class ThemePresets {
    public record Preset(String name, ThemeProfile theme) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static final List<Preset> ALL = List.of(
            new Preset("榧木 · 馆阁楷", ThemeProfile.standard()),
            new Preset("竹青 · 汉隶", new ThemeProfile(
                    BoardMaterial.Style.BAMBOO, PieceTexture.Style.JADE,
                    PieceBorderPattern.Style.LOTUS, PieceFontFamily.CLERICAL)),
            new Preset("墨玉 · 战国古篆", new ThemeProfile(
                    BoardMaterial.Style.JADE, PieceTexture.Style.OBSIDIAN,
                    PieceBorderPattern.Style.THUNDER, PieceFontFamily.SEAL)),
            new Preset("宣纸 · 行楷", new ThemeProfile(
                    BoardMaterial.Style.PAPER, PieceTexture.Style.ROSEWOOD,
                    PieceBorderPattern.Style.KEY, PieceFontFamily.RUNNING)),
            new Preset("青铜 · 瘦金体", new ThemeProfile(
                    BoardMaterial.Style.BRONZE, PieceTexture.Style.NANMU,
                    PieceBorderPattern.Style.TEETH, PieceFontFamily.SLENDER))
    );

    private ThemePresets() {}

    public static List<Preset> all() {
        return ALL;
    }
}
