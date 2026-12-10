package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.auth.SaveManager;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameState;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;
import edu.sustech.xiangqi.view.SaveSlotDialog;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

// Swing 界面控制器：行棋输入（点击 / 拖动）、存档读档、FEN 导入导出与终局状态
public class ChessController extends MouseAdapter {
    // 按住后移动超过这个距离（像素）才算拖动，否则仍然按点击处理
    private static final int DRAG_THRESHOLD = 5;
    private static final String QUICK_SLOT = "quick";

    private final Board board;
    private final BoardPanel boardPanel;

    // 默认 -1 没有选中任何棋子
    private int selectedRow = -1;
    private int selectedCol = -1;

    // 本次按下的位置，用来区分“点击”和“拖动”
    private Point pressPoint;
    private int pressedRow = -1;
    private int pressedCol = -1;
    private boolean dragging;

    private boolean gameOver;

    // 上一步（存档时一并写入 GameState）
    private int lastFromRow = -1;
    private int lastFromCol = -1;
    private int lastToRow = -1;
    private int lastToCol = -1;

    public ChessController(Board board, BoardPanel boardPanel) {
        this.board = board;
        this.boardPanel = boardPanel;
        updateStatus();
    }

    // ---------------- 鼠标事件 ----------------

    @Override
    public void mousePressed(MouseEvent event) {
        if (gameOver) {
            return;
        }
        if (event.getButton() == MouseEvent.BUTTON3) {   // 右键取消当前选择
            clearSelection();
            return;
        }
        if (event.getButton() != MouseEvent.BUTTON1) {
            return;
        }

        pressPoint = event.getPoint();
        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        pressedRow = position == null ? -1 : position.y;
        pressedCol = position == null ? -1 : position.x;
        dragging = false;
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        if (gameOver || pressPoint == null) {
            return;
        }
        if ((event.getModifiersEx() & InputEvent.BUTTON1_DOWN_MASK) == 0) {
            return;
        }

        if (!dragging) {
            int dx = event.getX() - pressPoint.x;
            int dy = event.getY() - pressPoint.y;
            if (dx * dx + dy * dy <= DRAG_THRESHOLD * DRAG_THRESHOLD) {
                return;     // 还没超过阈值，先当作点击，避免手抖被误判成拖动
            }
            if (pressedRow < 0 || !isOwnPiece(pressedRow, pressedCol)) {
                return;     // 只有按住本方棋子才能拖动
            }
            dragging = true;
            select(pressedRow, pressedCol);
            boardPanel.beginDrag(pressedRow, pressedCol, event.getX(), event.getY());
        }
        boardPanel.updateDrag(event.getX(), event.getY());
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (event.getButton() != MouseEvent.BUTTON1) {
            return;
        }

        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        int row = position == null ? -1 : position.y;
        int col = position == null ? -1 : position.x;

        boolean wasDragging = dragging;
        dragging = false;
        pressPoint = null;

        if (gameOver) {
            boardPanel.endDrag();
            return;
        }

        if (wasDragging) {
            boardPanel.endDrag();
            if (row < 0) {          // 拖出棋盘后松手：棋子放回原处，选中状态保留
                boardPanel.repaint();
                return;
            }
            attemptMove(row, col);
            return;
        }

        // 没有拖动，按“点击拿起 / 点击放下”处理
        if (row < 0) {              // 点到棋盘外：取消选择
            clearSelection();
            return;
        }
        if (selectedRow == -1) {
            if (isOwnPiece(row, col)) {
                select(row, col);   // 拿起
            }
            return;
        }
        if (row == selectedRow && col == selectedCol) {
            clearSelection();       // 再点一次同一枚棋子：放下
            return;
        }
        if (isOwnPiece(row, col)) {
            select(row, col);       // 改选另一枚己方棋子
            return;
        }
        attemptMove(row, col);      // 放到目标格
    }

    // ---------------- 行棋与终局 ----------------

    private void attemptMove(int row, int col) {
        Piece target = board.getPieceAt(row, col);   // 可能被吃掉的棋子
        boolean moverIsRed = board.isRedTurn();
        Board.MoveResult result = board.tryMove(selectedRow, selectedCol, row, col);

        if (result == Board.MoveResult.INVALID) {
            // 走不通就保留选中，玩家可以直接再点别的落点
            boardPanel.repaint();
            return;
        }

        if (target != null) {
            boardPanel.addCapturedPiece(target);
        }
        lastFromRow = selectedRow;
        lastFromCol = selectedCol;
        lastToRow = row;
        lastToCol = col;
        boardPanel.setLastMove(selectedRow, selectedCol, row, col);
        clearSelection();           // 走完之后必须清掉选中并重绘，否则界面会停在旧局面

        String mover = moverIsRed ? "红方" : "黑方";
        switch (result) {
            case CHECKMATE -> endGame(mover + "胜  ——  将死", mover + "获胜（将死）");
            case STALEMATE -> endGame(mover + "胜  ——  对方困毙", mover + "获胜（对方无子可动）");
            default -> updateStatus();
        }
    }

    /** 认输：当前走棋的一方认输，另一方获胜。 */
    public void applyResign() {
        if (gameOver) {
            return;
        }
        boolean red = board.isRedTurn();
        String winner = red ? "黑方" : "红方";
        endGame(winner + "胜  ——  对方认输", winner + "获胜（对方认输）");
    }

    /** 和棋。 */
    public void applyDraw() {
        if (gameOver) {
            return;
        }
        endGame("和棋", "双方和棋");
    }

    public void resignWithConfirm() {
        if (gameOver) {
            info("对局已经结束。");
            return;
        }
        if (ask("确定认输吗？", "认输")) {
            applyResign();
        }
    }

    public void offerDrawWithConfirm() {
        if (gameOver) {
            info("对局已经结束。");
            return;
        }
        if (ask("双方是否和棋？", "和棋")) {
            applyDraw();
        }
    }

    private void endGame(String status, String message) {
        gameOver = true;
        clearSelection();
        boardPanel.setStatus(status);
        boardPanel.repaint();

        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            Object[] options = {"再来一局", "关闭"};
            int choice = JOptionPane.showOptionDialog(boardPanel, message, "游戏结束",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[0]);
            if (choice == 0) {
                newGame();
            }
        });
    }

    private void updateStatus() {
        boolean red = board.isRedTurn();
        String suffix = board.isKingInCheck(red) ? "   将军！" : "";
        boardPanel.setStatus((red ? "红方" : "黑方") + "走棋" + suffix);
    }

    // ---------------- 新局 / 局面替换 ----------------

    public void newGameWithConfirm() {
        if (!gameOver && !ask("确定要重新开始吗？当前进度将丢失。", "新局")) {
            return;
        }
        newGame();
    }

    /** 不作确认直接重开（供菜单确认后与测试使用）。 */
    public void newGame() {
        board.reset();
        refreshAfterBoardChange();
    }

    /** 导入 FEN 局面：校验通过才会改动棋盘。 */
    public void applyFen(String fen) {
        checkFen(fen);
        board.loadFromFEN(fen.trim());
        refreshAfterBoardChange();
    }

    public String currentFen() {
        return board.toFEN();
    }

    /** 棋盘被整体替换（新局 / 读档 / 导入）后，重置界面上的临时状态。 */
    private void refreshAfterBoardChange() {
        selectedRow = -1;
        selectedCol = -1;
        dragging = false;
        pressPoint = null;
        gameOver = false;
        lastFromRow = -1;
        lastFromCol = -1;
        lastToRow = -1;
        lastToCol = -1;

        boardPanel.endDrag();
        boardPanel.showSelection(-1, -1);
        boardPanel.setLastMove(-1, -1, -1, -1);
        boardPanel.clearCapturedPieces();
        updateStatus();
        boardPanel.repaint();
    }

    // ---------------- 存档 / 读档 ----------------

    public boolean isGameOver() {
        return gameOver;
    }

    /** 保存到指定槽位；游客或写盘失败时抛出异常，由调用方提示。 */
    public void saveToSlot(String slot) throws IOException {
        SaveManager.save(slot, new GameState(board.toFEN(),
                lastFromRow, lastFromCol, lastToRow, lastToCol,
                boardPanel.getStatus(), gameOver));
    }

    /** 读取指定槽位；数据损坏时抛出异常，且不会改动当前棋盘。 */
    public void loadFromSlot(String slot) throws IOException {
        GameState state;
        try {
            state = SaveManager.load(slot, GameState.class);
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("存档已损坏或格式不正确", e);
        } catch (IOException e) {
            throw new IOException("存档无法读取：" + e.getMessage(), e);
        }
        if (state == null) {
            throw new IOException("槽位“" + slot + "”还没有存档");
        }
        if (!state.isIntact()) {
            throw new IOException("存档校验失败：文件已被修改或损坏");
        }
        try {
            checkFen(state.getFen());
        } catch (IllegalArgumentException e) {
            throw new IOException("存档里的棋局数据已损坏：" + e.getMessage(), e);
        }

        board.loadFromFEN(state.getFen());
        refreshAfterBoardChange();

        if (state.hasLastMove()) {
            lastFromRow = state.getLastFromRow();
            lastFromCol = state.getLastFromCol();
            lastToRow = state.getLastToRow();
            lastToCol = state.getLastToCol();
            boardPanel.setLastMove(lastFromRow, lastFromCol, lastToRow, lastToCol);
        }
        if (state.isFinished()) {
            gameOver = true;
            String text = state.getStatusText();
            boardPanel.setStatus(text == null || text.isBlank() ? "对局已结束" : text);
            boardPanel.repaint();
        }
    }

    public void quickSave() {
        if (!ensureLoggedIn()) {
            return;
        }
        try {
            saveToSlot(QUICK_SLOT);
            info("已保存到快速存档（F9 读取）。");
        } catch (Exception e) {
            error("保存失败：" + describe(e));
        }
    }

    public void quickLoad() {
        if (!ensureLoggedIn()) {
            return;
        }
        try {
            if (!SaveManager.exists(QUICK_SLOT)) {
                info("还没有快速存档，先按 F5 保存一次。");
                return;
            }
        } catch (Exception e) {
            error("读取失败：" + describe(e));
            return;
        }
        if (!ask("读取快速存档会覆盖当前进度，继续吗？", "读取存档")) {
            return;
        }
        try {
            loadFromSlot(QUICK_SLOT);
        } catch (Exception e) {
            error("读取失败：" + describe(e));
        }
    }

    /** 存档管理对话框：列表 + 保存 / 读取 / 删除。 */
    public void openSaveManager() {
        if (!ensureLoggedIn()) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(boardPanel);
        SaveSlotDialog dialog = new SaveSlotDialog(owner, new SaveSlotDialog.Actions() {
            @Override
            public List<SaveSlotDialog.Slot> listSlots() throws Exception {
                return readSlotList();
            }

            @Override
            public void save(String slot) throws Exception {
                saveToSlot(slot);
            }

            @Override
            public void load(String slot) throws Exception {
                loadFromSlot(slot);
            }

            @Override
            public void delete(String slot) throws Exception {
                SaveManager.delete(slot);
            }
        });
        dialog.setVisible(true);
    }

    private List<SaveSlotDialog.Slot> readSlotList() throws IOException {
        List<SaveSlotDialog.Slot> slots = new ArrayList<>();
        for (String name : SaveManager.listSlots()) {
            String detail = "";
            try {
                GameState state = SaveManager.load(name, GameState.class);
                if (state != null) {
                    detail = state.isFinished() ? "已结束" : "进行中";
                    if (state.getStatusText() != null && !state.getStatusText().isBlank()) {
                        detail += " · " + state.getStatusText();
                    }
                }
            } catch (Exception e) {
                detail = "（已损坏）";
            }
            slots.add(new SaveSlotDialog.Slot(name, detail));
        }
        return slots;
    }

    // ---------------- FEN 导入 / 导出 ----------------

    public void importFen() {
        JTextArea area = new JTextArea(3, 42);
        area.setLineWrap(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setToolTipText("例如：rheakaehr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RHEAKAEHR w");

        int choice = JOptionPane.showConfirmDialog(boardPanel, new JScrollPane(area),
                "导入 FEN 局面（粘贴后点确定）", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            applyFen(area.getText());
            info("局面导入成功。");
        } catch (IllegalArgumentException e) {
            error("FEN 不合法：" + e.getMessage());
        }
    }

    public void exportFen() {
        String fen = board.toFEN();
        JTextArea area = new JTextArea(fen, 3, 42);
        area.setLineWrap(true);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        Object[] options = {"复制到剪贴板", "保存到文件…", "关闭"};
        int choice = JOptionPane.showOptionDialog(boardPanel, new JScrollPane(area),
                "导出 FEN 局面", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        if (choice == 0) {
            copyToClipboard(fen);
        } else if (choice == 1) {
            saveFenToFile(fen);
        }
    }

    private void copyToClipboard(String text) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(text), null);
        info("FEN 已复制到剪贴板。");
    }

    private void saveFenToFile(String fen) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("保存 FEN 文件");
        chooser.setSelectedFile(new File("xiangqi.fen"));
        if (chooser.showSaveDialog(boardPanel) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(), fen + System.lineSeparator());
            info("已导出到 " + chooser.getSelectedFile().getName());
        } catch (IOException e) {
            error("导出失败：" + e.getMessage());
        }
    }

    // ---------------- 校验与小工具 ----------------

    /** 校验 FEN 能否构成一个可玩的局面；不合法时抛出 IllegalArgumentException。 */
    private static void checkFen(String fen) {
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("FEN 不能为空");
        }
        String[] parts = fen.trim().split("\\s+");
        String[] rows = parts[0].split("/");
        if (rows.length != Board.ROWS) {
            throw new IllegalArgumentException("应包含 " + Board.ROWS + " 行，实际 " + rows.length + " 行");
        }
        int redKings = 0;
        int blackKings = 0;
        for (char ch : parts[0].toCharArray()) {
            if (ch == 'K') redKings++;
            else if (ch == 'k') blackKings++;
        }
        if (redKings != 1 || blackKings != 1) {
            throw new IllegalArgumentException("必须恰好包含一个帅（K）和一个将（k）");
        }
        if (parts.length > 1
                && !"w".equalsIgnoreCase(parts[1])
                && !"b".equalsIgnoreCase(parts[1])) {
            throw new IllegalArgumentException("回合标记只能是 w 或 b");
        }
        try {
            new Board().loadFromFEN(fen.trim());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("棋盘数据不合法：" + e.getMessage(), e);
        }
    }

    private boolean isOwnPiece(int row, int col) {
        Piece piece = board.getPieceAt(row, col);
        return piece != null && piece.isRed() == board.isRedTurn();
    }

    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        boardPanel.showSelection(row, col);
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        boardPanel.showSelection(-1, -1);
    }

    private boolean ensureLoggedIn() {
        if (SaveManager.canUseSave()) {
            return true;
        }
        info("游客模式无法存档，请登录后再试。");
        return false;
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(boardPanel, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(boardPanel, message, "出错了", JOptionPane.ERROR_MESSAGE);
    }

    private boolean ask(String message, String title) {
        return JOptionPane.showConfirmDialog(boardPanel, message, title, JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
    }
}
