package edu.sustech.xiangqi.model.Pieces;

// 将 / 帅：活动范围限制在九宫格内

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

public class GeneralPiece extends Piece {
    public GeneralPiece(boolean isRed) {
        super(isRed ? "帅" : "将", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int row = Math.abs(toRow - fromRow);
        int col = Math.abs(toCol - fromCol);
        if (!((row == 1 && col == 0) || (row == 0 && col == 1))) return false;
        if (toCol < 3 || toCol > 5) return false;
        int minRow = isRed() ? 7 : 0;      // 红帅九宫在下、黑将在上
        int maxRow = minRow + 2;
        return toRow >= minRow && toRow <= maxRow;
    }
}

