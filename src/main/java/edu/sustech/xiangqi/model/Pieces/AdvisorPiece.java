package edu.sustech.xiangqi.model.Pieces;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

// 仕 / 士：只能在九宫内斜走一格
public class AdvisorPiece extends Piece {
    public AdvisorPiece(boolean isRed) {
        super(isRed ? "仕" : "士", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (Math.abs(toRow - fromRow) != 1 || Math.abs(toCol - fromCol) != 1) {
            return false;   // 只能斜走一格，不能直走/原地/跨格
        }
        if (toCol < 3 || toCol > 5) {
            return false;
        }
        int minRow = isRed() ? 7 : 0;      // 九宫行范围随颜色切换
        int maxRow = minRow + 2;
        return toRow >= minRow && toRow <= maxRow;
    }
}
