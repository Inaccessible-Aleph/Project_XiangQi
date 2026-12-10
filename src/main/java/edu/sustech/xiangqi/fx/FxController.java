package edu.sustech.xiangqi.fx;

import edu.sustech.xiangqi.auth.SaveManager;
import edu.sustech.xiangqi.auth.SessionManager;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameState;
import edu.sustech.xiangqi.model.Piece;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import studio.xiangqi.audio.SoundSynthesizer;
import studio.xiangqi.audio.SoundEffect;
import studio.xiangqi.core.Move;
import studio.xiangqi.skin.ThemeProfile;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

// JavaFX 主控制器：驱动原项目 Board/SaveManager 与 BoardCanvas/音效
public final class FxController {
    private record UndoSnapshot(String fen, Move lastMove, String lastDesc) {}

    private final Stage stage;
    private final String css;
    private final Board board = new Board();
    private final Deque<UndoSnapshot> undoStack = new ArrayDeque<>();

    private FxMainView view;
    private ThemeProfile theme = ThemeProfile.standard();
    private boolean flipped;
    private boolean finished;
    private String endReason = "";

    private int selectedRow = -1, selectedCol = -1;
    private List<Move> legalChoices = List.of();
    private Move lastMove;
    private String lastMoveDesc = "上一步：尚未落子";

    public FxController(Stage stage, String css) {
        this.stage = stage;
        this.css = css;
    }

    // 绑定视图并完成首帧账号状态与棋盘渲染
    public void attach(FxMainView view) {
        this.view = view;
        syncAccountState();
        render(false);
    }

    // 棋盘格点击入口：按“当前回合选子 -> 显示合法落点 -> 校验落子 -> 播音效动画 -> 判将军/终局”执行
    public void onSquareClick(int row, int col) {
        if (finished) {
            return;
        }
        Piece clicked = board.getPieceAt(row, col);

        // 1. 再次点击已选中棋子 -> 取消选中
        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            render(false);
            return;
        }

        // 2. 点击当前行棋方的己方棋子 -> 选中并展示全部合法落点
        if (clicked != null && clicked.isRed() == board.isRedTurn()) {
            selectedRow = row;
            selectedCol = col;
            legalChoices = BoardBridge.legalMovesFrom(board, row, col);
            view.statusLabel.setText(legalChoices.isEmpty()
                    ? "该棋子当前无合法走法" : "已选中" + clicked.getName() + "，可走 " + legalChoices.size() + " 格");
            render(false);
            return;
        }

        // 3. 已选中己方棋子时尝试落子
        if (selectedRow >= 0) {
            Piece moving = board.getPieceAt(selectedRow, selectedCol);
            Piece target = board.getPieceAt(row, col);
            String beforeFen = board.toFEN();
            Board.MoveResult result = board.tryMove(selectedRow, selectedCol, row, col);
            if (result == Board.MoveResult.INVALID) {
                playSound(SoundEffect.ILLEGAL);
                view.statusLabel.setText("非法着法，请重新选择落点");
                return; // 保留选中状态，方便玩家直接改点其他合法落点
            }

            // 落子成功：压入悔棋栈、更新上一步记录、清理选中并触发飞行动画与音效
            undoStack.push(new UndoSnapshot(beforeFen, lastMove, lastMoveDesc));
            lastMove = new Move(selectedRow, selectedCol, row, col);
            lastMoveDesc = "上一步：" + BoardBridge.describeMove(moving, selectedRow, selectedCol, row, col, target);
            view.moveHistory.getItems().add(undoStack.size() + ". " + lastMoveDesc.replace("上一步：", ""));
            view.moveHistory.scrollTo(view.moveHistory.getItems().size() - 1);
            clearSelection();

            handleMoveResult(result, target != null);
            render(true);
        }
    }

    // 根据 Board.tryMove() 返回值更新终局状态并播放对应音效
    private void handleMoveResult(Board.MoveResult result, boolean captured) {
        String winner = board.isRedTurn() ? "黑方" : "红方"; // tryMove 后已换手，故上一手行棋方为胜方
        switch (result) {
            case CHECKMATE -> {
                finished = true;
                endReason = "将死！" + winner + "获胜";
                playSound(SoundEffect.CHECKMATE);
                showInfo("对局结束", endReason + "。可点击「重新开始」再战一局。");
            }
            case STALEMATE -> {
                finished = true;
                endReason = "困毙！" + winner + "获胜";
                playSound(SoundEffect.STALEMATE);
                showInfo("对局结束", endReason + "。可点击「重新开始」再战一局。");
            }
            case CHECK -> {
                endReason = (board.isRedTurn() ? "红方" : "黑方") + "被将军！必须应将";
                playSound(SoundEffect.CHECK);
            }
            case MOVED -> {
                endReason = captured ? "吃子成功 · 对局进行中" : "对局进行中";
                playSound(captured ? SoundEffect.CAPTURE : SoundEffect.MOVE);
            }
            default -> { }
        }
    }

    // 悔棋：弹出上一步 FEN 快照回滚棋盘与历史列表
    public void onUndo() {
        if (undoStack.isEmpty()) {
            return;
        }
        UndoSnapshot prev = undoStack.pop();
        board.loadFromFEN(prev.fen());
        lastMove = prev.lastMove();
        lastMoveDesc = prev.lastDesc();
        finished = false;
        endReason = "已悔棋一步";
        if (!view.moveHistory.getItems().isEmpty()) {
            view.moveHistory.getItems().removeLast();
        }
        clearSelection();
        render(false);
    }

    // 双方协议和棋（弹窗确认后锁定棋盘）
    public void onOfferDraw() {
        if (finished) return;
        if (confirm("双方提和", "确认双方同意本局和棋吗？")) {
            finished = true;
            endReason = "双方协议和棋";
            clearSelection();
            render(false);
        }
    }

    // 当前行棋方认输，判对方获胜
    public void onResign() {
        if (finished) return;
        String loser = board.isRedTurn() ? "红方" : "黑方";
        String winner = board.isRedTurn() ? "黑方" : "红方";
        if (confirm(loser + "认输", "确认" + loser + "认输并由" + winner + "获胜吗？")) {
            finished = true;
            endReason = loser + "认输，" + winner + "获胜";
            playSound(SoundEffect.RESIGN);
            clearSelection();
            render(false);
        }
    }

    // 重置棋盘与悔棋栈，开启新一局
    public void onRestart() {
        board.reset();
        undoStack.clear();
        view.moveHistory.getItems().clear();
        clearSelection();
        lastMove = null;
        lastMoveDesc = "上一步：尚未落子";
        finished = false;
        endReason = "已重新开始新对局";
        render(false);
    }

    // 保存存档（仅登录用户可用，游客禁用
    public void onSave() {
        if (!SaveManager.canUseSave()) {
            showInfo("游客模式", "游客模式不支持存档，请先点击右上角「切换账户」登录。");
            return;
        }
        try {
            int fr = lastMove == null ? -1 : lastMove.fromRow();
            int fc = lastMove == null ? -1 : lastMove.fromCol();
            int tr = lastMove == null ? -1 : lastMove.toRow();
            int tc = lastMove == null ? -1 : lastMove.toCol();
            GameState state = new GameState(board.toFEN(), fr, fc, tr, tc, endReason, finished);
            SaveManager.save(SaveManager.DEFAULT_SLOT, state);
            view.statusLabel.setText("存档已保存（账户：" + SessionManager.getCurrentUser() + "）");
        } catch (Exception e) {
            showInfo("保存失败", "无法写入存档：" + e.getMessage());
        }
    }

    // 读取存档：捕获损坏、格式错误或被人为篡改的存档，以防程序崩溃
    public void onLoad() {
        if (!SaveManager.canUseSave()) {
            showInfo("游客模式", "游客模式不支持读档，请先登录个人账户。");
            return;
        }
        try {
            GameState state = SaveManager.load(SaveManager.DEFAULT_SLOT, GameState.class);
            if (state == null) {
                showInfo("暂无存档", "当前账户下还没有保存过对局存档。");
                return;
            }
            if (!state.isIntact()) {
                showInfo("存档已损坏", "检测到存档文件已被人为篡改或内容损坏，已安全拒绝加载。");
                return;
            }
            board.loadFromFEN(state.getFen());
            undoStack.clear();
            view.moveHistory.getItems().clear();
            clearSelection();
            lastMove = state.hasLastMove()
                    ? new Move(state.getLastFromRow(), state.getLastFromCol(), state.getLastToRow(), state.getLastToCol())
                    : null;
            lastMoveDesc = lastMove == null ? "上一步：已从存档恢复" : "上一步（存档恢复）：" + lastMove.code();
            finished = state.isFinished();
            endReason = state.getStatusText().isBlank() ? "已成功读取存档" : state.getStatusText();
            render(false);
        } catch (Exception e) {
            showInfo("读取失败", "存档文件格式异常或已损坏，程序已安全拦截（不会崩溃）。\n详情：" + e.getMessage());
        }
    }

    // 切换账户后刷新存档权限并重开对局
    public void onSwitchAccount() {
        if (FxLoginDialog.show(stage, css, true)) {
            syncAccountState();
            onRestart();
        }
    }

    // 切换皮肤主题并立即重绘棋盘
    public void onSkinChanged(ThemeProfile next) {
        if (next != null) {
            theme = next;
            render(false);
        }
    }

    // 翻转棋盘视角并同步上下席位条
    public void onFlipChanged(boolean flipped) {
        this.flipped = flipped;
        view.updateSeats(flipped);
        render(false);
    }

    // 停止棋盘所有进行中的补间与粒子动画
    public void stop() {
        if (view != null) {
            view.board.stopAnimations();
        }
    }

    // 同步顶栏账户徽章与存/读档按钮禁用状态（游客禁用）
    private void syncAccountState() {
        boolean loggedIn = SaveManager.canUseSave();
        view.userBadge.setText(loggedIn ? "账户：" + SessionManager.getCurrentUser() : "游客模式");
        view.saveBtn.setDisable(!loggedIn);
        view.loadBtn.setDisable(!loggedIn);
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        legalChoices = List.of();
    }

    // 统一刷新侧栏文案、按钮状态与四层棋盘快照
    private void render(boolean animateLast) {
        view.turnLabel.setText(finished ? "对局已结束" : (board.isRedTurn() ? "当前回合：红方" : "当前回合：黑方"));
        view.statusLabel.setText(endReason.isEmpty() ? "请点选己方棋子落子" : endReason);
        view.lastMoveLabel.setText(lastMoveDesc);
        view.undoBtn.setDisable(undoStack.isEmpty());
        view.drawBtn.setDisable(finished);
        view.resignBtn.setDisable(finished);
        view.board.show(BoardBridge.toPosition(board), selectedRow, selectedCol,
                legalChoices, lastMove, flipped, theme, animateLast);
    }

    // 勾选音效开关时异步播放合成木质音效
    private void playSound(SoundEffect effect) {
        if (view != null && view.soundToggle.isSelected()) {
            SoundSynthesizer.play(effect, .7).exceptionally(failure -> null);
        }
    }

    // 通用二次确认弹窗（用于提和、认输）
    private boolean confirm(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, content, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    // 通用提示信息弹窗（用于终局与存读档反馈）
    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, content, ButtonType.OK);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
