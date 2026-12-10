package studio.xiangqi.skin;

import java.util.List;

import static studio.xiangqi.skin.StrokeKind.SEAL_ARC;
import static studio.xiangqi.skin.StrokeKind.SEAL_POLY;

// 12 个象棋汉字的战国古篆专属对称圆弧骨架坐标表
final class SealStrokeSkeletons {
    private SealStrokeSkeletons() {}

    // 返回指定象棋汉字的战国古篆笔画骨架；非象棋 12 字返回 null
    static List<StrokeDef> of(char ch) {
        return switch (ch) {
            case '帥' -> List.of(
                    // 左部 𠂤：圆弧顶冠 + 垂脊 + 上下对称双圆角回环
                    StrokeDef.of(SEAL_ARC, -0.22, -0.84, -0.44, -0.78, -0.58, -0.56),
                    StrokeDef.of(SEAL_ARC, -0.58, -0.56, -0.60, 0.06, -0.62, 0.72),
                    StrokeDef.of(SEAL_POLY, -0.58, -0.54, -0.14, -0.54, -0.14, -0.16, -0.58, -0.16),
                    StrokeDef.of(SEAL_POLY, -0.58, 0.14, -0.14, 0.14, -0.14, 0.54, -0.58, 0.54),
                    // 右部 巾：典型小篆拱形垂帘 + 中轴贯通竖
                    StrokeDef.of(SEAL_ARC, 0.06, 0.54, 0.04, -0.44, 0.36, -0.44, 0.68, -0.44, 0.66, 0.54),
                    StrokeDef.of(SEAL_ARC, 0.36, -0.84, 0.36, 0.02, 0.36, 0.86)
            );
            case '將' -> List.of(
                    // 左部 爿：圆转双耳床榻部首
                    StrokeDef.of(SEAL_POLY, -0.60, -0.68, -0.60, -0.22, -0.28, -0.22),
                    StrokeDef.of(SEAL_ARC, -0.28, -0.82, -0.28, 0.02, -0.28, 0.84),
                    StrokeDef.of(SEAL_POLY, -0.62, 0.14, -0.28, 0.14),
                    StrokeDef.of(SEAL_ARC, -0.52, 0.14, -0.56, 0.48, -0.66, 0.78),
                    // 右上 肉/夕：对称新月拱形 + 内双弧横
                    StrokeDef.of(SEAL_ARC, 0.00, -0.24, -0.02, -0.76, 0.32, -0.76, 0.64, -0.76, 0.54, -0.20),
                    StrokeDef.of(SEAL_ARC, 0.08, -0.52, 0.30, -0.56, 0.52, -0.50),
                    StrokeDef.of(SEAL_ARC, 0.08, -0.32, 0.30, -0.36, 0.50, -0.30),
                    // 右下 寸：圆弧托横 + 盘曲竖钩
                    StrokeDef.of(SEAL_ARC, -0.08, 0.12, 0.32, 0.08, 0.70, 0.12),
                    StrokeDef.of(SEAL_ARC, 0.46, -0.14, 0.48, 0.42, 0.44, 0.78, 0.24, 0.84, 0.12, 0.72),
                    StrokeDef.of(SEAL_ARC, 0.04, 0.38, 0.14, 0.44, 0.22, 0.54)
            );
            case '仕' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.22, -0.80, -0.52, -0.52, -0.66, -0.06),
                    StrokeDef.of(SEAL_ARC, -0.46, -0.32, -0.48, 0.24, -0.50, 0.84),
                    StrokeDef.of(SEAL_ARC, -0.10, -0.04, 0.30, -0.14, 0.72, -0.04),
                    StrokeDef.of(SEAL_ARC, 0.30, -0.80, 0.30, -0.04, 0.30, 0.64),
                    StrokeDef.of(SEAL_ARC, -0.02, 0.66, 0.30, 0.60, 0.62, 0.66)
            );
            case '士' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.70, -0.04, 0.00, -0.16, 0.70, -0.04),
                    StrokeDef.of(SEAL_ARC, 0.00, -0.82, 0.00, -0.06, 0.00, 0.66),
                    StrokeDef.of(SEAL_ARC, -0.52, 0.68, 0.00, 0.60, 0.52, 0.68)
            );
            case '相' -> List.of(
                    // 左部 木：标准小篆象形树——枝条向上卷曲、树根向下垂展
                    StrokeDef.of(SEAL_ARC, -0.72, -0.46, -0.42, -0.10, -0.12, -0.46),
                    StrokeDef.of(SEAL_ARC, -0.42, -0.82, -0.42, 0.02, -0.42, 0.84),
                    StrokeDef.of(SEAL_ARC, -0.74, 0.58, -0.42, 0.08, -0.10, 0.58),
                    // 右部 目：圆润长椭圆目框 + 两道弧形眼纹
                    StrokeDef.of(SEAL_POLY, 0.10, -0.68, 0.64, -0.68, 0.64, 0.74, 0.10, 0.74, 0.10, -0.68),
                    StrokeDef.of(SEAL_ARC, 0.12, -0.20, 0.37, -0.24, 0.62, -0.20),
                    StrokeDef.of(SEAL_ARC, 0.12, 0.24, 0.37, 0.20, 0.62, 0.24)
            );
            case '象' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.44, -0.50, -0.22, -0.82, 0.18, -0.80, 0.38, -0.64, 0.14, -0.44),
                    StrokeDef.of(SEAL_POLY, -0.48, -0.44, 0.48, -0.44, 0.48, -0.08, -0.48, -0.08, -0.48, -0.44),
                    StrokeDef.of(SEAL_ARC, 0.00, -0.44, 0.00, -0.26, 0.00, -0.08),
                    StrokeDef.of(SEAL_ARC, -0.06, -0.06, 0.18, 0.24, 0.16, 0.62, 0.02, 0.84, -0.18, 0.76),
                    StrokeDef.of(SEAL_ARC, -0.02, 0.02, -0.30, 0.12, -0.58, 0.32),
                    StrokeDef.of(SEAL_ARC, 0.04, 0.22, -0.26, 0.36, -0.60, 0.60),
                    StrokeDef.of(SEAL_ARC, 0.10, 0.44, -0.20, 0.62, -0.54, 0.82),
                    StrokeDef.of(SEAL_ARC, 0.10, 0.18, 0.44, 0.46, 0.70, 0.78)
            );
            case '馬' -> List.of(
                    StrokeDef.of(SEAL_POLY, -0.44, -0.78, 0.42, -0.78, 0.42, -0.24, -0.44, -0.24, -0.44, -0.78),
                    StrokeDef.of(SEAL_ARC, -0.42, -0.52, 0.00, -0.54, 0.40, -0.52),
                    StrokeDef.of(SEAL_ARC, 0.00, -0.78, 0.00, -0.24, 0.00, 0.18),
                    StrokeDef.of(SEAL_ARC, -0.44, -0.24, -0.44, 0.04, -0.44, 0.20),
                    StrokeDef.of(SEAL_ARC, -0.44, 0.18, 0.18, 0.16, 0.58, 0.20, 0.64, 0.52, 0.54, 0.80),
                    StrokeDef.of(SEAL_ARC, -0.52, 0.44, -0.58, 0.64, -0.62, 0.82),
                    StrokeDef.of(SEAL_ARC, -0.22, 0.44, -0.24, 0.64, -0.26, 0.82),
                    StrokeDef.of(SEAL_ARC, 0.08, 0.44, 0.10, 0.64, 0.12, 0.82),
                    StrokeDef.of(SEAL_ARC, 0.34, 0.42, 0.38, 0.60, 0.40, 0.78)
            );
            case '車' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.62, -0.64, 0.00, -0.72, 0.62, -0.64),
                    StrokeDef.of(SEAL_POLY, -0.48, -0.38, 0.48, -0.38, 0.48, 0.22, -0.48, 0.22, -0.48, -0.38),
                    StrokeDef.of(SEAL_ARC, -0.46, -0.08, 0.00, -0.10, 0.46, -0.08),
                    StrokeDef.of(SEAL_ARC, -0.68, 0.52, 0.00, 0.46, 0.68, 0.52),
                    StrokeDef.of(SEAL_ARC, 0.00, -0.86, 0.00, 0.00, 0.00, 0.86)
            );
            case '炮' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.70, -0.36, -0.64, -0.06, -0.50, 0.06),
                    StrokeDef.of(SEAL_ARC, -0.18, -0.36, -0.24, -0.06, -0.38, 0.06),
                    StrokeDef.of(SEAL_ARC, -0.44, -0.76, -0.46, 0.02, -0.72, 0.74),
                    StrokeDef.of(SEAL_ARC, -0.44, 0.04, -0.32, 0.40, -0.18, 0.72),
                    StrokeDef.of(SEAL_ARC, 0.14, -0.82, -0.04, -0.54, -0.10, -0.18),
                    StrokeDef.of(SEAL_ARC, 0.02, -0.56, 0.46, -0.60, 0.66, -0.42, 0.68, -0.02, 0.58, 0.26),
                    StrokeDef.of(SEAL_POLY, 0.04, -0.18, 0.38, -0.18, 0.38, 0.14, 0.04, 0.14),
                    StrokeDef.of(SEAL_ARC, 0.04, -0.18, 0.02, 0.54, 0.24, 0.72, 0.68, 0.72, 0.72, 0.42)
            );
            case '砲' -> List.of(
                    StrokeDef.of(SEAL_ARC, -0.14, -0.60, -0.52, -0.62, -0.68, -0.46, -0.72, -0.02, -0.74, 0.46),
                    StrokeDef.of(SEAL_POLY, -0.54, 0.02, -0.20, 0.02, -0.20, 0.56, -0.54, 0.56, -0.54, 0.02),
                    StrokeDef.of(SEAL_ARC, 0.14, -0.82, -0.04, -0.54, -0.10, -0.18),
                    StrokeDef.of(SEAL_ARC, 0.02, -0.56, 0.46, -0.60, 0.66, -0.42, 0.68, -0.02, 0.58, 0.26),
                    StrokeDef.of(SEAL_POLY, 0.04, -0.18, 0.38, -0.18, 0.38, 0.14, 0.04, 0.14),
                    StrokeDef.of(SEAL_ARC, 0.04, -0.18, 0.02, 0.54, 0.24, 0.72, 0.68, 0.72, 0.72, 0.42)
            );
            case '兵' -> List.of(
                    StrokeDef.of(SEAL_ARC, 0.34, -0.82, -0.08, -0.78, -0.40, -0.56),
                    StrokeDef.of(SEAL_ARC, -0.40, -0.56, -0.42, -0.16, -0.40, 0.24),
                    StrokeDef.of(SEAL_ARC, -0.40, -0.16, 0.08, -0.20, 0.54, -0.16),
                    StrokeDef.of(SEAL_ARC, 0.24, -0.18, 0.24, 0.04, 0.24, 0.24),
                    StrokeDef.of(SEAL_ARC, -0.72, 0.26, 0.00, 0.20, 0.72, 0.26),
                    StrokeDef.of(SEAL_ARC, -0.24, 0.26, -0.28, 0.60, -0.58, 0.82),
                    StrokeDef.of(SEAL_ARC, 0.24, 0.26, 0.28, 0.60, 0.58, 0.82)
            );
            case '卒' -> List.of(
                    StrokeDef.of(SEAL_ARC, 0.00, -0.84, 0.00, -0.68, 0.00, -0.54),
                    StrokeDef.of(SEAL_ARC, -0.64, -0.50, 0.00, -0.60, 0.64, -0.50),
                    StrokeDef.of(SEAL_ARC, -0.26, -0.48, -0.34, -0.16, -0.60, 0.08),
                    StrokeDef.of(SEAL_ARC, -0.32, -0.18, -0.22, -0.06, -0.10, 0.04),
                    StrokeDef.of(SEAL_ARC, 0.26, -0.48, 0.34, -0.16, 0.60, 0.08),
                    StrokeDef.of(SEAL_ARC, 0.32, -0.18, 0.22, -0.06, 0.10, 0.04),
                    StrokeDef.of(SEAL_ARC, -0.72, 0.32, 0.00, 0.26, 0.72, 0.32),
                    StrokeDef.of(SEAL_ARC, 0.00, 0.00, 0.00, 0.44, 0.00, 0.86)
            );
            default -> null;
        };
    }
}
