package edu.sustech.xiangqi.model.Pieces;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

// 炮：直线移动，吃子须隔恰好一个炮架（走法颜色无关）
public class CannonPiece extends Piece {
    public CannonPiece(boolean isRed) {
        super("炮", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (fromRow != toRow && fromCol != toCol) return false;

        int count = 0;   // 起点与终点之间的棋子数量（炮架）
        if (fromRow == toRow) {
            int min = Math.min(fromCol, toCol), max = Math.max(fromCol, toCol);
            for (int c = min + 1; c < max; c++) {
                if (board.getPieceAt(fromRow, c) != null) count++;
            }
        } else {
            int min = Math.min(fromRow, toRow), max = Math.max(fromRow, toRow);
            for (int r = min + 1; r < max; r++) {
                if (board.getPieceAt(r, fromCol) != null) count++;
            }
        }

        if (board.getPieceAt(toRow, toCol) == null) {
            return count == 0;   // 移动：不能有炮架
        } else {
            return count == 1;   // 吃子：有且仅有一个炮架
        }
    }
}