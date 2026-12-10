package edu.sustech.xiangqi.fx;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import studio.xiangqi.skin.ThemePresets;
import studio.xiangqi.ui.board.BoardCanvas;

// JavaFX 主棋室视图
public final class FxMainView {
    public final BorderPane root = new BorderPane();
    public final BoardCanvas board;

    public final Label userBadge = label("游客模式", "mode-tag");
    public final ComboBox<ThemePresets.Preset> skinPicker = new ComboBox<>(
            FXCollections.observableArrayList(ThemePresets.all()));
    public final CheckBox soundToggle = new CheckBox("落子音效");
    public final CheckBox flipToggle = new CheckBox("翻转棋盘");
    public final Button switchUserBtn = button("切换账户", "account");

    public final Label topMark = label("黑", "seat-mark");
    public final Label bottomMark = label("红", "seat-mark");
    public final Label topName = label("黑方棋手", "seat-name");
    public final Label bottomName = label("红方棋手", "seat-name");

    public final Label turnLabel = label("红方行棋", "turn");
    public final Label statusLabel = label("对局进行中", "subtle");
    public final Label lastMoveLabel = label("上一步：尚未落子", "notice");

    public final Button saveBtn = button("保存存档", "action-card");
    public final Button loadBtn = button("读取存档", "action-card");
    public final Button undoBtn = button("悔棋", "action-card");
    public final Button drawBtn = button("提和", "action-card");
    public final Button resignBtn = button("认输", "action-card");
    public final Button restartBtn = button("重新开始", "primary");

    public final ListView<String> moveHistory = new ListView<>();

    public FxMainView(FxController controller) {
        board = new BoardCanvas(controller::onSquareClick);

        // 顶部导航栏：印章 + 品牌 + 皮肤切换 + 翻盘/音效 + 账户状态与切换按钮
        Label seal = label("弈", "seal");
        Label title = label("中国象棋", "brand");
        Label sub = label("SUSTech CS109 · JavaFX Edition", "wordmark");
        VBox brand = new VBox(-2, title, sub);
        brand.setAlignment(Pos.CENTER_LEFT);

        // 默认选中第一套皮肤（榧木·馆阁楷），切换时回调控制器刷新棋盘
        skinPicker.getSelectionModel().selectFirst();
        skinPicker.setOnAction(e -> controller.onSkinChanged(skinPicker.getValue().theme()));

        soundToggle.setSelected(true);
        flipToggle.setOnAction(e -> controller.onFlipChanged(flipToggle.isSelected()));
        switchUserBtn.setOnAction(e -> controller.onSwitchAccount());

        HBox header = new HBox(10, seal, brand, spacer(),
                new Label("皮肤："), skinPicker, soundToggle, flipToggle, userBadge, switchUserBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");

        // 左侧棋盘台：上方席位条 + 四层立体 BoardCanvas + 下方席位条
        topMark.getStyleClass().add("mark-black");
        bottomMark.getStyleClass().add("mark-red");
        HBox topSeat = seatBar(topMark, topName);
        HBox bottomSeat = seatBar(bottomMark, bottomName);

        VBox boardTable = new VBox(4, topSeat, board, bottomSeat);
        boardTable.getStyleClass().add("board-table");
        VBox.setVgrow(board, Priority.ALWAYS);
        HBox.setHgrow(boardTable, Priority.ALWAYS);

        // 右侧控制与记录栏
        saveBtn.setOnAction(e -> controller.onSave());
        loadBtn.setOnAction(e -> controller.onLoad());
        undoBtn.setOnAction(e -> controller.onUndo());
        drawBtn.setOnAction(e -> controller.onOfferDraw());
        resignBtn.setOnAction(e -> controller.onResign());
        restartBtn.setOnAction(e -> controller.onRestart());
        restartBtn.setMaxWidth(Double.MAX_VALUE);

        // 右侧 2 列等宽功能按钮网格（存/读档、悔棋/提和、认输）
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        for (int c = 0; c < 2; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        loadBtn.setMaxWidth(Double.MAX_VALUE);
        undoBtn.setMaxWidth(Double.MAX_VALUE);
        drawBtn.setMaxWidth(Double.MAX_VALUE);
        resignBtn.setMaxWidth(Double.MAX_VALUE);
        resignBtn.getStyleClass().add("action-danger");

        grid.add(saveBtn, 0, 0);
        grid.add(loadBtn, 1, 0);
        grid.add(undoBtn, 0, 1);
        grid.add(drawBtn, 1, 1);
        grid.add(resignBtn, 0, 2, 2, 1);

        // 组装右侧状态卡、上一步提示与历史记谱簿
        VBox controlCard = new VBox(10, turnLabel, statusLabel, grid, restartBtn);
        controlCard.getStyleClass().add("card");

        lastMoveLabel.setWrapText(true);
        lastMoveLabel.setMaxWidth(Double.MAX_VALUE);

        moveHistory.setPlaceholder(new Label("走棋后在此记录双方着法"));
        VBox.setVgrow(moveHistory, Priority.ALWAYS);
        VBox ledger = new VBox(8, label("对局记录", "section-title"), moveHistory);
        ledger.getStyleClass().add("card");
        VBox.setVgrow(ledger, Priority.ALWAYS);

        VBox sidebar = new VBox(12, controlCard, lastMoveLabel, ledger);
        sidebar.setPrefWidth(295);
        sidebar.setMinWidth(265);

        HBox content = new HBox(16, boardTable, sidebar);
        content.getStyleClass().add("content");

        root.getStyleClass().add("room");
        root.setTop(header);
        root.setCenter(content);
    }

    // 棋盘翻转时同步对调上下席位红黑标识
    public void updateSeats(boolean flipped) {
        if (flipped) {
            setSeat(topMark, topName, true, "红方棋手");
            setSeat(bottomMark, bottomName, false, "黑方棋手");
        } else {
            setSeat(topMark, topName, false, "黑方棋手");
            setSeat(bottomMark, bottomName, true, "红方棋手");
        }
    }

    private static void setSeat(Label mark, Label name, boolean red, String text) {
        mark.setText(red ? "红" : "黑");
        mark.getStyleClass().removeAll("mark-red", "mark-black");
        mark.getStyleClass().add(red ? "mark-red" : "mark-black");
        name.setText(text);
    }

    private static HBox seatBar(Label mark, Label name) {
        HBox box = new HBox(8, mark, name, spacer());
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("seat");
        return box;
    }

    // 弹性空白占位节点，用于把左右控件推向两端
    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static Label label(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        return l;
    }

    private static Button button(String text, String style) {
        Button b = new Button(text);
        b.getStyleClass().add(style);
        return b;
    }
}
