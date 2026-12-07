package edu.sustech.xiangqi.model.Pieces;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;

// 兵 / 卒：未过河只能直进，过河后可直进或横移一格
public class SoldierPiece extends Piece {
    public SoldierPiece(boolean isRed) {
        super(isRed ? "兵" : "卒", isRed);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int dRow = toRow - fromRow;
        int dCol = toCol - fromCol;
        if (isRed()) {
            // 红兵向 row 减小方向(黑方)推进；fromRow>=5 在本方未过河，只能直进
            if (fromRow >= 5) {
                return dCol == 0 && dRow == -1;
            } else {
                return (dCol == 1 && dRow == 0) || (dCol == 0 && dRow == -1) || (dCol == -1 && dRow == 0);
            }
        } else {
            // 黑卒向 row 增大方向(红方)推进；fromRow<=4 在本方未过河，只能直进
            if (fromRow <= 4) {
                return dCol == 0 && dRow == 1;
            } else {
                return (dCol == 1 && dRow == 0) || (dCol == 0 && dRow == 1) || (dCol == -1 && dRow == 0);
            }
        }
    }
}
