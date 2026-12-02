package edu.sustech.xiangqi.model.Pieces;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

// 马：走日字，蹩马腿则不可走（走法颜色无关）
public class HorsePiece extends Piece {
    public HorsePiece(boolean isRed) {
        super("马", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int dRow = Math.abs(toRow - fromRow);
        int dCol = Math.abs(toCol - fromCol);
        if (!((dRow == 2 && dCol == 1) || (dRow == 1 && dCol == 2))) {
            return false;
        }
        if (dRow == 2) {
            int legRow = fromRow + (toRow > fromRow ? 1 : -1);
            return board.getPieceAt(legRow, fromCol) == null;   // 直腿
        } else {
            int legCol = fromCol + (toCol > fromCol ? 1 : -1);
            return board.getPieceAt(fromRow, legCol) == null;   // 横腿
        }
    }
}
