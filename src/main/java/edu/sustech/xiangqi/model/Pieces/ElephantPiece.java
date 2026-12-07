package edu.sustech.xiangqi.model.Pieces;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

// 相 / 象：走田字，不可过河，象眼被塞则不可走
public class ElephantPiece extends Piece {
    public ElephantPiece(boolean isRed) {
        super(isRed ? "相" : "象", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (Math.abs(toRow - fromRow) != 2 || Math.abs(toCol - fromCol) != 2) {
            return false;   // 必须是田字对角
        }
        int minRow = isRed() ? 5 : 0;      // 不过河：红在本方 5-9，黑在本方 0-4
        int maxRow = isRed() ? 9 : 4;
        if (toRow < minRow || toRow > maxRow) {
            return false;
        }
        int eyeRow = (fromRow + toRow) / 2;   // 塞象眼判断
        int eyeCol = (fromCol + toCol) / 2;
        return board.getPieceAt(eyeRow, eyeCol) == null;
    }
}
