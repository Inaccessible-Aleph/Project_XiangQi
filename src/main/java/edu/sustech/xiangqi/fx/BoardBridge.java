package edu.sustech.xiangqi.fx;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.model.Pieces.*;
import studio.xiangqi.core.Move;
import studio.xiangqi.core.Position;
import studio.xiangqi.core.Side;

import java.util.ArrayList;
import java.util.List;

// 适配器：将原项目 Board 投影为 BoardCanvas 所需的只读快照与合法落点
public final class BoardBridge {
    private BoardBridge() {}

    // 将原项目 Board 的二维 Piece[][]、回合标志与将军状态转换为 BoardCanvas 可渲染的不可变 Position 快照
    public static Position toPosition(Board board) {
        char[] cells = new char[Board.ROWS * Board.COLS];
        for (int r = 0; r < Board.ROWS; r++) {
            for (int c = 0; c < Board.COLS; c++) {
                Piece p = board.getPieceAt(r, c);
                cells[r * Board.COLS + c] = p == null ? '.' : toFenChar(p);
            }
        }
        boolean redTurn = board.isRedTurn();
        return Position.snapshot(cells, redTurn ? Side.RED : Side.BLACK, board.isKingInCheck(redTurn));
    }

    // 借用 Board.isLegalMove() 枚举指定棋子的全部合法落点，给 BoardCanvas 绘制绿色合法落点提示
    public static List<Move> legalMovesFrom(Board board, int fromRow, int fromCol) {
        Piece p = board.getPieceAt(fromRow, fromCol);
        if (p == null || p.isRed() != board.isRedTurn()) {
            return List.of();
        }
        List<Move> moves = new ArrayList<>();
        for (int r = 0; r < Board.ROWS; r++) {
            for (int c = 0; c < Board.COLS; c++) {
                if (board.isLegalMove(fromRow, fromCol, r, c)) {
                    moves.add(new Move(fromRow, fromCol, r, c));
                }
            }
        }
        return List.copyOf(moves);
    }

    // 统一把原项目 Piece 子类映射为标准国际象棋 FEN 字母
    private static char toFenChar(Piece p) {
        char base = switch (p) {
            case GeneralPiece _ -> 'k';
            case AdvisorPiece _ -> 'a';
            case ElephantPiece _ -> 'b';
            case HorsePiece _ -> 'n';
            case RookPiece _ -> 'r';
            case CannonPiece _ -> 'c';
            default -> 'p';
        };
        return p.isRed() ? Character.toUpperCase(base) : base;
    }

    // 将一步棋翻译为简洁直观的中文提示文本
    public static String describeMove(Piece moved, int fr, int fc, int tr, int tc, Piece captured) {
        String side = moved.isRed() ? "红" : "黑";
        String base = side + moved.getName() + " (" + fr + "," + fc + ") → (" + tr + "," + tc + ")";
        if (captured != null) {
            return base + "，吃" + (captured.isRed() ? "红" : "黑") + captured.getName();
        }
        return base;
    }
}
