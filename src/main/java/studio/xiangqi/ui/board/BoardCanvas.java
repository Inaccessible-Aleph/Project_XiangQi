package studio.xiangqi.ui.board;

import javafx.animation.AnimationTimer;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.Window;
import javafx.util.Duration;
import studio.xiangqi.core.Move;
import studio.xiangqi.core.Position;
import studio.xiangqi.skin.BoardMaterial;
import studio.xiangqi.skin.ThemeProfile;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

// 四层 HiDPI 棋盘控件：底板缓存 + 将军光环 + 飞行棋子 + 吃子粒子
public final class BoardCanvas extends Region {
    private static final double SPRITE_WIDTH = 74, SPRITE_HEIGHT = 77;
    private static final double SPRITE_X = 36, SPRITE_Y = 34;
    private static final String PIECES = "KNBARCPknbarcp";

    private final Canvas surface = new Canvas(), glow = new Canvas(), men = new Canvas(), overlay = new Canvas();
    private final BoardOverlayPainter overlays = new BoardOverlayPainter();
    private final ParticleSystem particles = new ParticleSystem();

    // 14 种棋子的离屏贴图缓存与棋盘底板快照缓存（保持字段名供 BoardCacheTest 反射验证缓存生命周期）
    private final Image[] disks = new Image[14];
    private Image surfaceCache;
    private BoardMaterial cachedBoard;
    private boolean cachedFlipped;
    private double cachedSurfaceW, cachedSurfaceH;
    private double outputX = 1, outputY = 1, cachedOutputX, cachedOutputY;

    private final DoubleProperty progress = new SimpleDoubleProperty(1);
    private Position position;
    private ThemeProfile theme = ThemeProfile.standard();
    private int selectedRow = -1, selectedCol = -1;
    private int checkedKing = -1;
    private List<Move> legal = List.of();
    private Move last;
    private boolean flipped;
    private char captured = '.';
    private Timeline travel;
    private double scale = 1, spriteScale = 1, originX, originY;
    private boolean clockRunning;

    // 仅在存在动态特效（将军呼吸光 / 摆盘报错红圈 / 吃子碎屑）且窗口可见时才启动的统一帧动画时钟
    private final AnimationTimer clock = new AnimationTimer() {
        @Override
        public void handle(long now) {
            renderEffects(now);
            if (!hasEffects()) {
                stopClock();
            }
        }
    };

    public BoardCanvas(BiConsumer<Integer, Integer> onSquare) {
        getChildren().addAll(surface, glow, men, overlay);
        // 4 张叠加画布均设为鼠标穿透，让所有点击事件统一由外层 BoardCanvas 容器接收并反算棋盘格
        for (Canvas layer : List.of(surface, glow, men, overlay)) {
            layer.setMouseTransparent(true);
        }
        setPickOnBounds(true);
        setMinSize(80, 80);
        setPrefSize(BoardGeometry.WIDTH, BoardGeometry.HEIGHT);
        setAccessibleText("象棋棋盘");
        getStyleClass().add("board-view");

        // Timeline 动画每帧推进 progress (0.0 -> 1.0) 时自动重绘棋子层，驱动平滑滑行
        progress.addListener((obs, oldValue, value) -> drawMen());
        setOnMouseMoved(e -> setCursor(hit(e.getX(), e.getY()) >= 0 ? Cursor.HAND : Cursor.DEFAULT));
        setOnMouseExited(e -> setCursor(Cursor.DEFAULT));
        setOnMouseClicked(e -> {
            int cell = hit(e.getX(), e.getY());
            if (cell < 0) {
                return;
            }
            // hit() 返回一维下标 (0~89)，通过整除 9 与取余 9 还原为 (row, col) 坐标
            if (e.getButton() == MouseButton.PRIMARY) {
                onSquare.accept(cell / 9, cell % 9);
            }
        });

        // 监听窗口 HiDPI 缩放与显隐变化，跨屏拖动自动重绘高清缓存，隐藏时自动停动画
        sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::outputScaleXProperty)
                .addListener((obs, old, value) -> requestLayout());
        sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::outputScaleYProperty)
                .addListener((obs, old, value) -> requestLayout());
        sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::showingProperty).orElse(false)
                .addListener((obs, old, showing) -> {
                    if (showing) {
                        updateEffects();
                    } else {
                        stopAnimations();
                    }
                });
    }

    public void stopAnimations() {
        stopClock();
        if (travel != null) {
            travel.stop();
            travel = null;
        }
        progress.set(1);
        particles.clear();
        renderEffects(System.nanoTime());
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth(), height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        scale = Math.min(width / BoardGeometry.WIDTH, height / BoardGeometry.HEIGHT);
        var window = getScene() == null ? null : getScene().getWindow();
        outputX = window == null ? 1 : window.getOutputScaleX();
        outputY = window == null ? 1 : window.getOutputScaleY();
        // 按当前窗口缩放比 × 屏幕 DPI 计算棋子离屏缓存倍率
        double nextSpriteScale = Math.clamp(scale * Math.max(outputX, outputY), .25, 4);
        if (nextSpriteScale != spriteScale) {
            spriteScale = nextSpriteScale;
            Arrays.fill(disks, null);
        }
        originX = (width - BoardGeometry.WIDTH * scale) / 2;
        originY = (height - BoardGeometry.HEIGHT * scale) / 2;
        for (Canvas layer : List.of(surface, glow, men, overlay)) {
            layer.setWidth(width);
            layer.setHeight(height);
        }
        drawSurface();
        drawMen();
        updateEffects();
    }

    public void show(Position pos, int selectedRow, int selectedCol, List<Move> legal,
                     Move last, boolean flipped, ThemeProfile theme, boolean animateLast) {
        // [阶段 1/4：中止旧飞行动画并识别本次是否发生吃子]
        if (travel != null) {
            travel.stop();
            travel = null;
        }
        char moving = last == null || pos == null ? '.' : pos.at(last.toRow(), last.toCol());
        captured = animateLast && moving != '.' && position != null
                && position.at(last.fromRow(), last.fromCol()) == moving
                ? position.at(last.toRow(), last.toCol()) : '.';

        // [阶段 2/4：判断底板/棋子贴图缓存是否失效，并同步更新控件状态字段]
        boolean newSurface = this.flipped != flipped || !this.theme.board().equals(theme.board());
        if (newSurface || (pos != position && !animateLast)) {
            particles.clear();
        }
        checkedKing = pos != null && pos.kingIndex(pos.turn()) >= 0 && pos.inCheck()
                ? pos.kingIndex(pos.turn()) : -1;
        if (!theme.equals(this.theme)) {
            Arrays.fill(disks, null);
        }
        this.theme = theme;
        this.flipped = flipped;
        this.position = pos;
        this.selectedRow = selectedRow;
        this.selectedCol = selectedCol;
        this.legal = legal == null ? List.of() : List.copyOf(legal);
        this.last = last;

        // [阶段 3/4：按需重绘静态底板，并启动 290ms 落子飞行与 215ms 吃子粒子动画]
        if (newSurface) {
            drawSurface();
        }
        // 走子飞行动画：290ms 内把 progress 从 0 缓动到 1
        if (animateLast && moving != '.') {
            progress.set(0);
            travel = new Timeline(new KeyFrame(Duration.millis(290), new KeyValue(progress, 1, Interpolator.EASE_BOTH)));
            if (captured != '.') {
                final boolean red = Character.isUpperCase(captured);
                travel.getKeyFrames().add(new KeyFrame(Duration.millis(215), e -> {
                    particles.burst(BoardGeometry.center(last.toRow(), last.toCol(), flipped),
                            theme.piece(), red, System.nanoTime());
                    updateEffects();
                }));
            }
            travel.play();
        } else {
            progress.set(1);
        }
        // [阶段 4/4：立即刷新棋子层并按需启停将军红光/粒子帧时钟]
        drawMen();
        updateEffects();
    }

    private int hit(double sceneX, double sceneY) {
        return BoardGeometry.hit(sceneX, sceneY, originX, originY, scale, getWidth(), getHeight(), flipped);
    }

    private boolean hasEffects() {
        return checkedKing >= 0 || particles.active();
    }

    private void updateEffects() {
        renderEffects(System.nanoTime());
        boolean visible = getScene() != null && getScene().getWindow() != null && getScene().getWindow().isShowing();
        if (!hasEffects() || !visible) {
            stopClock();
        } else if (!clockRunning) {
            clockRunning = true;
            clock.start();
        }
    }

    private void stopClock() {
        if (clockRunning) {
            clock.stop();
            clockRunning = false;
        }
    }

    private void renderEffects(long now) {
        if (glow.getWidth() <= 0) {
            return;
        }
        GraphicsContext under = begin(glow);
        GraphicsContext over = begin(overlay);
        overlays.drawCheckGlow(under, checkedKing, flipped, now);
        particles.draw(over, now);
    }

    private GraphicsContext begin(Canvas canvas) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setTransform(1, 0, 0, 1, 0, 0);
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        g.setTransform(scale, 0, 0, scale, originX, originY);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        return g;
    }

    private void drawSurface() {
        double w = surface.getWidth(), h = surface.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        BoardMaterial mat = theme.board();
        // 命中离屏底板快照缓存：直接贴图跳过耗时的木纹/石纹程序化绘制，确保缩放外帧率丝滑
        if (surfaceCache != null && mat.equals(cachedBoard) && flipped == cachedFlipped
                && w == cachedSurfaceW && h == cachedSurfaceH
                && outputX == cachedOutputX && outputY == cachedOutputY) {
            GraphicsContext g = surface.getGraphicsContext2D();
            g.setTransform(1, 0, 0, 1, 0, 0);
            g.clearRect(0, 0, w, h);
            g.drawImage(surfaceCache, 0, 0, w, h);
            return;
        }
        GraphicsContext g = begin(surface);
        BoardSurfacePainter.paintSurface(g, mat, flipped);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        params.setTransform(javafx.scene.transform.Transform.scale(outputX, outputY));
        surfaceCache = surface.snapshot(params, null);
        cachedOutputX = outputX;
        cachedOutputY = outputY;
        cachedBoard = mat;
        cachedFlipped = flipped;
        cachedSurfaceW = w;
        cachedSurfaceH = h;
    }

    private void drawMen() {
        if (men.getWidth() <= 0) {
            return;
        }
        GraphicsContext g = begin(men);
        if (position == null) {
            return;
        }
        double t = progress.get();
        Color ink = theme.board().ink();
        overlays.drawUnderPieces(g, position, last, selectedRow, selectedCol, legal, ink, flipped);

        // 由远及近逐行贴出静态棋子贴图，保证近处棋子正确遮挡远处棋子底部
        for (int displayRow = 0; displayRow <= 9; displayRow++) {
            int row = flipped ? 9 - displayRow : displayRow;
            for (int col = 0; col <= 8; col++) {
                char man = position.at(row, col);
                if (man == '.') {
                    continue;
                }
                if (t < 1 && last != null && last.toRow() == row && last.toCol() == col) {
                    if (captured != '.') {
                        g.setGlobalAlpha(Math.min(1, (1 - t) * 4));
                        disk(g, captured, BoardGeometry.center(row, col, flipped), BoardGeometry.pieceScale(displayRow));
                        g.setGlobalAlpha(1);
                    }
                } else {
                    disk(g, man, BoardGeometry.center(row, col, flipped), BoardGeometry.pieceScale(displayRow));
                }
            }
        }

        // 正在飞行中的棋子（附带正弦弧线抬升与微放大）
        if (t < 1 && last != null) {
            Point2D a = BoardGeometry.center(last.fromRow(), last.fromCol(), flipped);
            Point2D b = BoardGeometry.center(last.toRow(), last.toCol(), flipped);
            // sin(t*π) 在起点和终点为 0、中点为 1
            double hop = Math.sin(t * Math.PI);
            double x = a.getX() + (b.getX() - a.getX()) * t;
            double y = a.getY() + (b.getY() - a.getY()) * t - 8 * hop;
            double row = last.fromRow() + (last.toRow() - last.fromRow()) * t;
            disk(g, position.at(last.toRow(), last.toCol()), x, y,
                    BoardGeometry.pieceScale(flipped ? 9 - row : row) * (1 + .035 * hop));
        }

        overlays.drawOverPieces(g, position, last, selectedRow, selectedCol, legal, ink, flipped, t >= 1);
    }

    private void disk(GraphicsContext g, char man, Point2D p, double size) {
        disk(g, man, p.getX(), p.getY(), size);
    }

    private void disk(GraphicsContext g, char man, double x, double y, double size) {
        int index = PIECES.indexOf(man);
        Image image = disks[index];
        if (image == null) {
            disks[index] = image = makeDisk(man);
        }
        g.drawImage(image, x - SPRITE_X * size, y - SPRITE_Y * size, SPRITE_WIDTH * size, SPRITE_HEIGHT * size);
    }

    // 首次绘制某枚棋子时，在独立小 Canvas 上按 HiDPI 倍率渲染并截成透明快照缓存，后续直接 drawImage 复用
    private Image makeDisk(char man) {
        double rasterScale = Math.max(spriteScale, .35);
        Canvas sprite = new Canvas(SPRITE_WIDTH * rasterScale, SPRITE_HEIGHT * rasterScale);
        GraphicsContext g = sprite.getGraphicsContext2D();
        g.scale(rasterScale, rasterScale);
        PieceRenderer.renderPiece(g, man, SPRITE_X, SPRITE_Y, 26.5, theme);
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        return sprite.snapshot(parameters, null);
    }
}
