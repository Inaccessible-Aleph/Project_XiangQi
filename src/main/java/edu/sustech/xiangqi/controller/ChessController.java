package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// 处理行棋输入：支持“点击拿起 / 点击放下”和“按住拖动”，并接住 Board 的将军、将死、困毙结果
public class ChessController extends MouseAdapter {
    // 按住后移动超过这个距离（像素）才算拖动，否则仍然按点击处理
    private static final int DRAG_THRESHOLD = 5;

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

    // 轮到哪一方。Board 没有暴露回合字段，这里与 tryMove 的提交保持同步
    private boolean redToMove = true;
    private boolean gameOver;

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

    // ---------------- 行棋 ----------------

    private void attemptMove(int row, int col) {
        boolean moverIsRed = redToMove;
        Board.MoveResult result = board.tryMove(selectedRow, selectedCol, row, col);

        if (result == Board.MoveResult.INVALID) {
            // 走不通就保留选中，玩家可以直接再点别的落点
            boardPanel.repaint();
            return;
        }

        redToMove = !redToMove;
        clearSelection();           // 走完之后必须清掉选中并重绘，否则界面会停在旧局面

        if (result == Board.MoveResult.CHECKMATE || result == Board.MoveResult.STALEMATE) {
            finishGame(moverIsRed, result == Board.MoveResult.CHECKMATE);
            return;
        }
        updateStatus();
    }

    private void finishGame(boolean redWon, boolean byCheckmate) {
        gameOver = true;
        String reason = byCheckmate ? "将死" : "困毙（无子可动）";
        String winner = redWon ? "红方" : "黑方";
        boardPanel.setStatus(winner + "胜  ——  " + reason);
        boardPanel.repaint();

        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    boardPanel, winner + "获胜（" + reason + "）", "游戏结束",
                    JOptionPane.INFORMATION_MESSAGE));
        }
    }

    private void updateStatus() {
        String side = redToMove ? "红方" : "黑方";
        String suffix = board.isKingInCheck(redToMove) ? "   将军！" : "";
        boardPanel.setStatus(side + "走棋" + suffix);
    }

    private boolean isOwnPiece(int row, int col) {
        Piece piece = board.getPieceAt(row, col);
        return piece != null && piece.isRed() == redToMove;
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
}
