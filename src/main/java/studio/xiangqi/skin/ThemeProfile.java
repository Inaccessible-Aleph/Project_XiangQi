package studio.xiangqi.skin;

import java.util.Objects;

// 不可变皮肤组合配置（棋盘材质 + 棋子材质 + 边纹 + 书体）
public record ThemeProfile(
        BoardMaterial board, // 棋盘底板与边框材质（如榧木、墨玉、宣纸）
        PieceTexture piece,
        PieceBorderPattern border, // 棋子边缘雕刻花纹（如素圈、回纹、云雷纹）
        PieceFontFamily font // 棋子文字书体（如馆阁楷书、汉隶、战国古篆）
) {
    public ThemeProfile {
        Objects.requireNonNull(board);
        Objects.requireNonNull(piece);
        Objects.requireNonNull(border);
        Objects.requireNonNull(font);
    }

    // 返回系统默认的“标准古典套装”（免费自带）
    public static ThemeProfile standard() {
        return new ThemeProfile(
                BoardMaterial.Style.KAYA,
                PieceTexture.Style.IVORY,
                PieceBorderPattern.Style.PLAIN,
                PieceFontFamily.KAI
        );
    }
}
