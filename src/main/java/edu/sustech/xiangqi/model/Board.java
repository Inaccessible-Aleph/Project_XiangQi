package edu.sustech.xiangqi.model;

// 保存棋盘数据，并统一检查和执行移动

import edu.sustech.xiangqi.model.Pieces.*;

public class Board {
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;

    // 存储棋子位置
    private final Piece[][] pieces = new Piece[ROWS][COLS];

    public Board() {
        initializePieces();
    }

    private void initializePieces() {
        pieces[9][0] = new RookPiece();
        pieces[9][1] = new HorsePiece();
        pieces[9][2] = new ElephantPiece();
        pieces[9][3] = new AdvisorPiece();
        pieces[9][4] = new GeneralPiece();
        pieces[9][5] = new AdvisorPiece();
        pieces[9][6] = new ElephantPiece();
        pieces[9][7] = new HorsePiece();
        pieces[9][8] = new RookPiece();
        pieces[6][0] = new SoldierPiece();
        pieces[7][1] = new CannonPiece();
        pieces[6][2] = new SoldierPiece();
        pieces[6][4] = new SoldierPiece();
        pieces[6][6] = new SoldierPiece();
        pieces[7][7] = new CannonPiece();
        pieces[6][8] = new SoldierPiece();

        pieces[0][0] = new RookPieceB();
        pieces[0][1] = new HorsePieceB();
        pieces[0][2] = new ElephantPieceB();
        pieces[0][3] = new AdvisorPieceB();
        pieces[0][4] = new GeneralPieceB();
        pieces[0][5] = new AdvisorPieceB();
        pieces[0][6] = new ElephantPieceB();
        pieces[0][7] = new HorsePieceB();
        pieces[0][8] = new RookPieceB();
        pieces[3][0] = new SoldierPieceB();
        pieces[2][1] = new CannonPieceB();
        pieces[3][2] = new SoldierPieceB();
        pieces[3][4] = new SoldierPieceB();
        pieces[3][6] = new SoldierPieceB();
        pieces[2][7] = new CannonPieceB();
        pieces[3][8] = new SoldierPieceB();
    }

    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }
    private boolean isRedTurn = true;

    // 检查指定颜色的将帅是否被将军
    public boolean isKingInCheck(boolean isRedKing) {
        // 1. 找到己方将帅的位置
        int[] myKingPos = findKingPos(isRedKing);
        int kingRow = myKingPos[0], kingCol = myKingPos[1];

        if (kingRow == -1) return true; // 己方将帅都没了，判定为被将军

        // 2. 遍历全盘，看敌方棋子能不能打到己方将帅
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Piece enemy = getPieceAt(r, c);
                // 如果是敌方棋子，且能走到己方将帅的位置（这里顺便过滤了敌方将帅的飞将，因为敌方将帅canMove走不到己方九宫格）
                if (enemy != null && enemy.isRed() != isRedKing) {
                    if (enemy.canMove(this, r, c, kingRow, kingCol)) {
                        return true;
                    }
                }
            }
        }

        // 3. 额外注意：飞将（老将照面）规则
        int[] enemyKingPos = findKingPos(!isRedKing);
        int enemyKingRow = enemyKingPos[0], enemyKingCol = enemyKingPos[1];

        // 只有当敌方老将存在，且双方在同一列时才需要判断飞将
        if (enemyKingRow != -1 && kingCol == enemyKingCol) {
            int minRow = Math.min(kingRow, enemyKingRow);
            int maxRow = Math.max(kingRow, enemyKingRow);
            for (int r = minRow + 1; r < maxRow; r++) {
                if (getPieceAt(r, kingCol) != null) {
                    return false;
                }
            }
            return true;
        }

        return false;
    }

    // 辅助方法：只遍历九宫格寻找将帅坐标
    // 返回 int[]{row, col}，如果没找到返回 {-1, -1}
    private int[] findKingPos(boolean isRed) {
        int startRow = isRed ? 7 : 0;
        int endRow = isRed ? 9 : 2;

        for (int r = startRow; r <= endRow; r++) {
            for (int c = 3; c <= 5; c++) {
                Piece p = getPieceAt(r, c);
                if (p != null && p.isRed() == isRed &&
                        (p instanceof GeneralPiece || p instanceof GeneralPieceB)) {
                    return new int[]{r, c};
                }
            }
        }
        return new int[]{-1, -1};
    }

    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;
        }
        return pieces[row][col];
    }

    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null) {
            return false;
        }

        if (piece.isRed() != isRedTurn) return false;

        boolean capture = false;
        if (getPieceAt(toRow, toCol) != null) {
            if (getPieceAt(toRow, toCol).isRed() == piece.isRed()) {
                return false;
            } else {
                capture = true;
            }
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        // ================= 开始试走 =================
        // 1. 模拟落子
        Piece tmp = pieces[toRow][toCol];
        pieces[toRow][toCol] = piece;
        pieces[fromRow][fromCol] = null;

        // 2. 检查走完这步后，己方是否被将军（送将）
        boolean isRed = piece.isRed();
        if (isKingInCheck(isRed)) {
            // 3. 如果被将军，说明这步棋不合法，撤销走子
            pieces[toRow][toCol] = tmp;
            pieces[fromRow][fromCol] = piece;
            return false;
        }
        // ================= 试走结束，确认安全 =================

        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;
        isRedTurn = !isRedTurn;
        // TODO: 仅在成功移动后判断将军、胜负等状态
        return true;
    }

    //TODO: 提供导入、导出棋盘状态的接口
}
