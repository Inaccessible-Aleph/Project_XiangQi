package studio.xiangqi.skin;

import java.util.ArrayList;
import java.util.List;

// 毛笔笔画烘焙器：将骨架控制点按书体笔锋参数挤出为矢量缎带
final class BrushRibbonBaker {
    private BrushRibbonBaker() {}

    // 将指定书体下的一组笔画骨架烘焙为不可变矢量字形
    static CalligraphyGlyph bake(PieceFontFamily hand, List<StrokeDef> strokes) {
        List<BrushRibbon> ribbons = new ArrayList<>();
        // 五大书体的结体宽高比与基准笔锋粗细（如汉隶宽扁 1.12×0.80，瘦金体修长纤细 0.88×1.08）
        double sx = switch (hand) {
            case KAI -> 0.96;
            case CLERICAL -> 1.12;
            case SEAL -> 0.88;
            case RUNNING -> 0.95;
            case SLENDER -> 0.88;
        };
        double sy = switch (hand) {
            case KAI -> 0.96;
            case CLERICAL -> 0.80;
            case SEAL -> 1.06;
            case RUNNING -> 0.96;
            case SLENDER -> 1.08;
        };
        double baseWidth = switch (hand) {
            case KAI -> 0.066;
            case CLERICAL -> 0.072;
            case SEAL -> 0.056;
            case RUNNING -> 0.064;
            case SLENDER -> 0.036;
        };

        for (StrokeDef stroke : strokes) {
            if (stroke.kind() == StrokeKind.SILK && hand != PieceFontFamily.RUNNING) {
                continue; // 游丝牵丝只在行楷中出现
            }
            List<double[]> spine = buildSpine(hand, stroke, sx, sy);
            if (spine.size() < 2) {
                continue;
            }
            ribbons.add(extrude(hand, stroke.kind(), spine, baseWidth));
            addBrushAccents(hand, stroke.kind(), spine, baseWidth, ribbons);
        }
        return new CalligraphyGlyph(List.copyOf(ribbons));
    }

    // 将原始骨架点套用书体比例、横画扛肩与行楷微斜错切，再按笔画类型采样成密集中心脊线
    private static List<double[]> buildSpine(PieceFontFamily hand, StrokeDef stroke, double sx, double sy) {
        double[] raw = stroke.pts();
        int n = raw.length / 2;
        double[][] pts = new double[n][2];
        // 书法“扛肩”斜率：楷/行/瘦金横画左低右高，汉隶与古篆保持水平
        double tilt = switch (hand) {
            case KAI -> -0.045;
            case RUNNING -> -0.085;
            case SLENDER -> -0.055;
            default -> 0.0;
        };
        boolean horizontal = stroke.kind() == StrokeKind.H || stroke.kind() == StrokeKind.MAIN_H;
        double midX = 0;
        for (int i = 0; i < n; i++) {
            midX += raw[i * 2];
        }
        midX /= n;

        for (int i = 0; i < n; i++) {
            double x = raw[i * 2] * sx;
            double y = raw[i * 2 + 1] * sy;
            if (horizontal && tilt != 0) {
                y += (raw[i * 2] - midX) * tilt;
            }
            if (hand == PieceFontFamily.RUNNING) {
                x -= y * 0.065; // 行楷动态右倾势态
            }
            pts[i][0] = x;
            pts[i][1] = y;
        }

        if (stroke.kind() == StrokeKind.SEAL_ARC) {
            return n >= 3 ? sampleSmoothCurve(pts, 16) : sampleSegment(pts[0], pts[1], 14);
        }
        if (stroke.kind() == StrokeKind.SEAL_POLY) {
            return sampleRoundedPolyline(pts, 0.28, 12);
        }
        if ((stroke.kind() == StrokeKind.P || stroke.kind() == StrokeKind.N
                || stroke.kind() == StrokeKind.CURVE || stroke.kind() == StrokeKind.SILK) && n >= 3) {
            return sampleSmoothCurve(pts, 16);
        }
        if (n >= 3) {
            double radius = hand == PieceFontFamily.CLERICAL ? 0.08 : hand == PieceFontFamily.RUNNING ? 0.11 : 0.035;
            return sampleRoundedPolyline(pts, radius, 8);
        }
        return sampleSegment(pts[0], pts[1], 18);
    }

    // 沿脊线单位法向量向左右两边挤出闭合毛笔缎带多边形（含汉隶主横非对称“蚕头燕尾”连续样条）
    private static BrushRibbon extrude(PieceFontFamily hand, StrokeKind kind, List<double[]> spine, double baseW) {
        int n = spine.size();
        double[] leftX = new double[n], leftY = new double[n];
        double[] rightX = new double[n], rightY = new double[n];
        boolean clericalWave = hand == PieceFontFamily.CLERICAL && kind == StrokeKind.MAIN_H;

        for (int i = 0; i < n; i++) {
            double[] p = spine.get(i);
            double[] prev = spine.get(Math.max(0, i - 1));
            double[] next = spine.get(Math.min(n - 1, i + 1));
            double dx = next[0] - prev[0], dy = next[1] - prev[1];
            double len = Math.hypot(dx, dy);
            if (len < 1e-6) {
                dx = 1;
                dy = 0;
                len = 1;
            }
            // 将切向量 (dx, dy) 逆时针旋转 90° 并归一化，得到垂直于笔画走向的单位法向量 (nx, ny)
            double nx = -dy / len, ny = dx / len;
            double t = (double) i / (n - 1);

            if (clericalWave) {
                // 汉隶一体化蚕头燕尾：非对称上下包络线平滑塑形，绝无拼接断缝
                double liftY = 0;
                double wTop, wBot;
                if (t < 0.20) {
                    double u = t / 0.20;
                    double bell = Math.sin(u * Math.PI * 0.5);
                    wTop = baseW * (0.95 + 0.35 * (1 - u));
                    wBot = baseW * (1.52 - 0.52 * bell * bell);
                    liftY = baseW * 0.22 * (1 - u) * (1 - u);
                } else if (t > 0.66) {
                    double u = (t - 0.66) / 0.34;
                    double flare = Math.sin(u * Math.PI * 0.78);
                    double tip = 1.0 - 0.62 * u * u * u;
                    liftY = -baseW * 1.15 * u * u;
                    wTop = baseW * (0.96 + 0.85 * flare) * tip;
                    wBot = baseW * (1.00 + 1.15 * flare) * tip;
                } else {
                    double mid = (t - 0.20) / 0.46;
                    double arch = Math.sin(mid * Math.PI);
                    wTop = baseW * (0.96 - 0.08 * arch);
                    wBot = baseW * (1.02 - 0.08 * arch);
                }
                leftX[i] = p[0] + nx * wBot;
                leftY[i] = p[1] + ny * wBot + liftY;
                rightX[i] = p[0] - nx * wTop;
                rightY[i] = p[1] - ny * wTop + liftY;
            } else {
                double w = widthProfile(hand, kind, t, baseW);
                leftX[i] = p[0] + nx * w;
                leftY[i] = p[1] + ny * w;
                rightX[i] = p[0] - nx * w;
                rightY[i] = p[1] - ny * w;
            }
        }

        int cap = 5;
        List<double[]> poly = new ArrayList<>(n * 2 + cap * 2);
        double startW = clericalWave ? baseW * 1.35 : widthProfile(hand, kind, 0, baseW);
        double endW = clericalWave ? baseW * 0.42 : widthProfile(hand, kind, 1, baseW);
        // 按“起笔圆帽 -> 左轮廓正向 -> 收笔圆帽 -> 右轮廓逆向”首尾拼接，构成可供 fillPolygon 填充的闭合多边形
        addCap(poly, spine.getFirst(), spine.get(1), startW, cap);
        for (int i = 0; i < n; i++) {
            poly.add(new double[]{leftX[i], leftY[i]});
        }
        double[] lastTip = clericalWave
                ? new double[]{spine.getLast()[0], spine.getLast()[1] - baseW * 1.15}
                : spine.getLast();
        addCap(poly, lastTip, spine.get(n - 2), endW, cap);
        for (int i = n - 1; i >= 0; i--) {
            poly.add(new double[]{rightX[i], rightY[i]});
        }

        double[] xs = new double[poly.size()], ys = new double[poly.size()];
        for (int i = 0; i < poly.size(); i++) {
            xs[i] = poly.get(i)[0];
            ys[i] = poly.get(i)[1];
        }
        return new BrushRibbon(xs, ys);
    }

    // 五大书体的毛笔提按粗细函数：给定进度 t ∈ [0, 1] 返回笔锋半宽
    private static double widthProfile(PieceFontFamily hand, StrokeKind kind, double t, double baseW) {
        if (kind == StrokeKind.SILK) {
            return baseW * (0.40 - 0.26 * Math.sin(t * Math.PI));
        }
        if (hand == PieceFontFamily.SEAL || kind == StrokeKind.SEAL_ARC || kind == StrokeKind.SEAL_POLY) {
            return baseW;
        }
        if (hand == PieceFontFamily.SLENDER) {
            if (kind == StrokeKind.P) return baseW * (1.32 * (1 - t) + 0.16);
            if (kind == StrokeKind.N) return baseW * (0.52 + 1.42 * t * t);
            if (kind == StrokeKind.D) return baseW * (0.45 + 1.50 * t);
            double edge = t < 0.14 ? 1.50 - 3.8 * t : t > 0.86 ? 1.0 + 4.0 * (t - 0.86) : 0.88;
            return baseW * edge;
        }
        if (hand == PieceFontFamily.CLERICAL) {
            if (kind == StrokeKind.N) return baseW * (0.60 + 1.48 * Math.sin(t * Math.PI * 0.65));
            if (kind == StrokeKind.P) return baseW * (1.28 * (1 - 0.78 * t));
            if (kind == StrokeKind.D) return baseW * (0.72 + 0.92 * t);
            return baseW * (1.16 - 0.22 * Math.sin(t * Math.PI));
        }
        if (hand == PieceFontFamily.RUNNING) {
            if (kind == StrokeKind.P) return baseW * (1.42 * (1 - 0.86 * t));
            if (kind == StrokeKind.N) return baseW * (0.48 + 1.48 * Math.sin(t * Math.PI * 0.68));
            if (kind == StrokeKind.D) return baseW * (0.55 + 1.15 * t);
            double verticalBoost = (kind == StrokeKind.V || kind == StrokeKind.VH) ? 1.24 : 0.96;
            return baseW * verticalBoost * (1.26 - 0.52 * Math.sin(t * Math.PI) - 0.30 * t * t);
        }
        double weight = (kind == StrokeKind.V || kind == StrokeKind.VH) ? 1.20
                : (kind == StrokeKind.H || kind == StrokeKind.MAIN_H) ? 0.92 : 1.0;
        if (kind == StrokeKind.P) return baseW * (1.24 * (1 - 0.84 * t));
        if (kind == StrokeKind.N) return baseW * (0.54 + 1.16 * t);
        if (kind == StrokeKind.D) return baseW * (0.54 + 1.06 * t);
        return baseW * weight * (1.16 - 0.24 * Math.sin(t * Math.PI));
    }

    // 为瘦金体叠加“鹤膝顿笔”、为楷书叠加“方头顿笔”斜菱形笔锋
    private static void addBrushAccents(PieceFontFamily hand, StrokeKind kind, List<double[]> spine,
                                        double baseW, List<BrushRibbon> out) {
        if (hand == PieceFontFamily.SEAL || kind == StrokeKind.SILK) {
            return;
        }
        double[] start = spine.getFirst(), end = spine.getLast();
        if (hand == PieceFontFamily.SLENDER) {
            if (kind == StrokeKind.H || kind == StrokeKind.MAIN_H || kind == StrokeKind.V
                    || kind == StrokeKind.VH || kind == StrokeKind.HZ || kind == StrokeKind.HZG) {
                out.add(diamond(start[0], start[1], baseW * 1.58, baseW * 0.86, -36));
                out.add(diamond(end[0], end[1], baseW * 1.48, baseW * 0.80, 28));
            }
            if (kind == StrokeKind.HZ || kind == StrokeKind.HZG) {
                double[] corner = spine.get(spine.size() / 2);
                out.add(diamond(corner[0], corner[1], baseW * 1.88, baseW * 0.96, -42));
            }
        }
        if (hand == PieceFontFamily.KAI && (kind == StrokeKind.H || kind == StrokeKind.MAIN_H
                || kind == StrokeKind.V || kind == StrokeKind.VH)) {
            out.add(diamond(start[0], start[1], baseW * 1.28, baseW * 0.88, -38));
        }
    }

    private static List<double[]> sampleSegment(double[] a, double[] b, int steps) {
        List<double[]> out = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            out.add(new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
        }
        return out;
    }

    // 将多点折线通过相邻中点转化为连续 C1 光滑二次贝塞尔样条（用于撇、捺、弯钩与古篆圆弧）
    private static List<double[]> sampleSmoothCurve(double[][] pts, int stepsPerSeg) {
        List<double[]> out = new ArrayList<>();
        if (pts.length == 3) {
            for (int i = 0; i <= stepsPerSeg; i++) {
                double t = (double) i / stepsPerSeg, u = 1 - t;
                out.add(new double[]{
                        u * u * pts[0][0] + 2 * u * t * pts[1][0] + t * t * pts[2][0],
                        u * u * pts[0][1] + 2 * u * t * pts[1][1] + t * t * pts[2][1]
                });
            }
            return out;
        }
        out.add(pts[0]);
        for (int i = 1; i < pts.length - 1; i++) {
            double[] prev = i == 1 ? pts[0] : mid(pts[i - 1], pts[i]);
            double[] next = i == pts.length - 2 ? pts[pts.length - 1] : mid(pts[i], pts[i + 1]);
            for (int j = 1; j <= stepsPerSeg; j++) {
                double t = (double) j / stepsPerSeg, u = 1 - t;
                out.add(new double[]{
                        u * u * prev[0] + 2 * u * t * pts[i][0] + t * t * next[0],
                        u * u * prev[1] + 2 * u * t * pts[i][1] + t * t * next[1]
                });
            }
        }
        return out;
    }

    // 保留直线段刚劲感，仅在拐角处插入可控半径的圆角过渡（用于横折、竖钩与古篆方折）
    private static List<double[]> sampleRoundedPolyline(double[][] pts, double maxFillet, int arcSteps) {
        List<double[]> out = new ArrayList<>();
        out.add(pts[0]);
        for (int i = 1; i < pts.length - 1; i++) {
            double[] a = pts[i - 1], b = pts[i], c = pts[i + 1];
            double d1 = dist(a, b), d2 = dist(b, c);
            double r = Math.min(maxFillet, Math.min(d1, d2) * 0.44);
            if (r < 0.005) {
                out.add(b);
                continue;
            }
            double[] p1 = lerp(b, a, r / d1);
            double[] p2 = lerp(b, c, r / d2);
            double[] last = out.getLast();
            for (int k = 1; k <= 4; k++) {
                out.add(lerp(last, p1, k / 4.0));
            }
            for (int k = 1; k <= arcSteps; k++) {
                double t = (double) k / arcSteps, u = 1 - t;
                out.add(new double[]{
                        u * u * p1[0] + 2 * u * t * b[0] + t * t * p2[0],
                        u * u * p1[1] + 2 * u * t * b[1] + t * t * p2[1]
                });
            }
        }
        double[] last = out.getLast(), end = pts[pts.length - 1];
        for (int k = 1; k <= 5; k++) {
            out.add(lerp(last, end, k / 5.0));
        }
        return out;
    }

    // 生成带旋转角的菱形笔锋贴片，用于表现毛笔入纸顿笔的棱角
    private static BrushRibbon diamond(double cx, double cy, double rx, double ry, double angleDeg) {
        double a = Math.toRadians(angleDeg), c = Math.cos(a), s = Math.sin(a);
        double[] lx = {-rx, 0, rx, 0}, ly = {0, -ry, 0, ry};
        double[] xs = new double[4], ys = new double[4];
        for (int i = 0; i < 4; i++) {
            xs[i] = cx + lx[i] * c - ly[i] * s;
            ys[i] = cy + lx[i] * s + ly[i] * c;
        }
        return new BrushRibbon(xs, ys);
    }

    private static void addCap(List<double[]> poly, double[] tip, double[] adj, double w, int steps) {
        double dx = tip[0] - adj[0], dy = tip[1] - adj[1];
        if (Math.hypot(dx, dy) < 1e-6) {
            return;
        }
        double baseAngle = Math.atan2(dy, dx);
        for (int i = 1; i < steps; i++) {
            double a = baseAngle - Math.PI / 2 + Math.PI * i / steps;
            poly.add(new double[]{tip[0] + Math.cos(a) * w, tip[1] + Math.sin(a) * w});
        }
    }

    private static double[] mid(double[] a, double[] b) {
        return new double[]{(a[0] + b[0]) * 0.5, (a[1] + b[1]) * 0.5};
    }

    private static double[] lerp(double[] a, double[] b, double t) {
        return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    private static double dist(double[] a, double[] b) {
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
    }
}
