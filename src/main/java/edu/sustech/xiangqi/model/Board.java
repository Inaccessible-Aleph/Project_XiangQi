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
        pieces[9][0] = new RookPiece(true);
        pieces[9][1] = new HorsePiece(true);
        pieces[9][2] = new ElephantPiece(true);
        pieces[9][3] = new AdvisorPiece(true);
        pieces[9][4] = new GeneralPiece(true);
        pieces[9][5] = new AdvisorPiece(true);
        pieces[9][6] = new ElephantPiece(true);
        pieces[9][7] = new HorsePiece(true);
        pieces[9][8] = new RookPiece(true);
        pieces[6][0] = new SoldierPiece(true);
        pieces[7][1] = new CannonPiece(true);
        pieces[6][2] = new SoldierPiece(true);
        pieces[6][4] = new SoldierPiece(true);
        pieces[6][6] = new SoldierPiece(true);
        pieces[7][7] = new CannonPiece(true);
        pieces[6][8] = new SoldierPiece(true);

        pieces[0][0] = new RookPiece(false);
        pieces[0][1] = new HorsePiece(false);
        pieces[0][2] = new ElephantPiece(false);
        pieces[0][3] = new AdvisorPiece(false);
        pieces[0][4] = new GeneralPiece(false);
        pieces[0][5] = new AdvisorPiece(false);
        pieces[0][6] = new ElephantPiece(false);
        pieces[0][7] = new HorsePiece(false);
        pieces[0][8] = new RookPiece(false);
        pieces[3][0] = new SoldierPiece(false);
        pieces[2][1] = new CannonPiece(false);
        pieces[3][2] = new SoldierPiece(false);
        pieces[3][4] = new SoldierPiece(false);
        pieces[3][6] = new SoldierPiece(false);
        pieces[2][7] = new CannonPiece(false);
        pieces[3][8] = new SoldierPiece(false);
    }

    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    private boolean isRedTurn = true;

    // 检查指定颜色的将帅是否被将军
    public boolean isKingInCheck(boolean isRedKing) {
        int[] kingPos = findKingPos(isRedKing);
        int kingRow = kingPos[0], kingCol = kingPos[1];
        if (kingRow == -1) return true; // 己方将帅已失，视为被将军（负局）

        // 1. 沿上下左右四条射线扫描：第一个能打到将的敌子即构成将军。
        //    覆盖车/炮/飞将三类直线攻击：
        //    - 第一个无障碍直面上的敌子若是车（或将，此时即照面），其 canMove 直达将位；
        //    - 若中间隔了一个炮架，射线上的第二个敌子若是炮，canMove 判定成立。
        int[][] straight = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : straight) {
            for (int r = kingRow + d[0], c = kingCol + d[1]; isInside(r, c); r += d[0], c += d[1]) {
                Piece p = getPieceAt(r, c);
                if (p == null) continue;          // 空格直接穿过
                if (p.isRed() != isRedKing && p.canMove(this, r, c, kingRow, kingCol)) {
                    return true;                  // 首个阻挡子即为能打到将的敌子
                }
                break;                            // 已被阻挡，该方向结束（炮的情况由下一轮循环承接）
            }
            // 再扫一遍找“隔一个炮架的敌炮”：跳过第一个阻挡子，看第二个阻挡子
            boolean seenScreen = false;
            for (int r = kingRow + d[0], c = kingCol + d[1]; isInside(r, c); r += d[0], c += d[1]) {
                if (getPieceAt(r, c) == null) continue;
                if (!seenScreen) {
                    seenScreen = true;
                    continue;
                }        // 第一个子：当炮架
                Piece p = getPieceAt(r, c);                              // 第二个子：只有炮能隔着打
                if (p.isRed() != isRedKing && p.canMove(this, r, c, kingRow, kingCol)) return true;
                break;
            }
        }

        // 2. 逆向检查 8 个“日”字位上的敌马：蹩马腿等细节交给 HorsePiece.canMove 判断
        int[][] horseDelta = {{1, 2}, {1, -2}, {-1, 2}, {-1, -2}, {2, 1}, {2, -1}, {-2, 1}, {-2, -1}};
        for (int[] d : horseDelta) {
            int r = kingRow + d[0], c = kingCol + d[1];
            Piece p = getPieceAt(r, c);
            if (p != null && p.isRed() != isRedKing && p.canMove(this, r, c, kingRow, kingCol)) {
                return true;
            }
        }

        // 3. 将的 6 个相邻位上的敌兵：过河横行、前进方向同样交给 SoldierPiece.canMove
        for (int r = kingRow - 1; r <= kingRow + 1; r++) {
            for (int c = kingCol - 1; c <= kingCol + 1; c++) {
                if (r == kingRow && c == kingCol) continue;
                if (Math.abs(r - kingRow) + Math.abs(c - kingCol) > 1) continue; // 只查十字相邻
                Piece p = getPieceAt(r, c);
                if (p != null && p.isRed() != isRedKing && p.canMove(this, r, c, kingRow, kingCol)) {
                    return true;
                }
            }
        }

        return false; // 注：照面（飞将）已由第 1 步射线扫描覆盖，无需单独判断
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
                        (p instanceof GeneralPiece)) {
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

    public enum MoveResult {INVALID, MOVED, CHECK, CHECKMATE}

    /**
     * 纯校验：规则合法且走完不被将军；不改棋盘、不切回合。
     */
    public boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) return false;
        if (fromRow == toRow && fromCol == toCol) return false;

        Piece p = getPieceAt(fromRow, fromCol);
        if (p == null) return false;
        if (!p.canMove(this, fromRow, fromCol, toRow, toCol)) return false;

        Piece targetPiece = getPieceAt(toRow, toCol);
        if (targetPiece != null && targetPiece.isRed() == p.isRed()) return false;

        // 模拟落子 -> 判将 -> 原地回退
        pieces[toRow][toCol] = p;
        pieces[fromRow][fromCol] = null;
        boolean selfChecked = isKingInCheck(p.isRed());   // 注意：用移动方的阵营，不要用字段 isRed
        pieces[fromRow][fromCol] = p;
        pieces[toRow][toCol] = targetPiece;
        return !selfChecked;
    }

    /**
     * 提交着法：真正的落子与回合切换。
     */
    private void applyMove(int fromRow, int fromCol, int toRow, int toCol) {
        pieces[toRow][toCol] = getPieceAt(fromRow, fromCol);
        pieces[fromRow][fromCol] = null;
        isRedTurn = !isRedTurn;
    }

    public MoveResult tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        Piece p = pieces[fromRow][fromCol];
        if (p == null || p.isRed() != isRedTurn) return MoveResult.INVALID;             // 回合校验只留在公开入口
        if (!isLegalMove(fromRow, fromCol, toRow, toCol)) return MoveResult.INVALID;
        applyMove(fromRow, fromCol, toRow, toCol);
        return MoveResult.MOVED;
    }

    /**
     * 指定一方是否存在至少一个合法着法。用 isLegalMove，无需回退，也无需篡改 isRedTurn。
     */
    private boolean hasAnyLegalMove(boolean side) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Piece p = getPieceAt(r, c);
                if (p == null || p.isRed() != side) continue;
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (isLegalMove(r, c, tr, tc)) return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 导出为 FEN 串：第 0 行（黑方底线）在上，行间用 '/'，末尾追加回合位 w/b。
     */
    public String toFEN() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < ROWS; r++) {
            int empty = 0;
            for (int c = 0; c < COLS; c++) {
                Piece p = pieces[r][c];
                if (p == null) {
                    empty++;
                    continue;
                }
                if (empty > 0) {
                    sb.append(empty);
                    empty = 0;
                }
                sb.append(pieceToChar(p));
            }
            if (empty > 0) sb.append(empty);
            if (r < ROWS - 1) sb.append('/');
        }
        return sb.append(' ').append(isRedTurn ? 'w' : 'b').toString();
    }

    private static char pieceToChar(Piece p) {
        char base = switch (p) {
            case GeneralPiece _ -> 'k';
            case AdvisorPiece _ -> 'a';
            case ElephantPiece _ -> 'e';
            case HorsePiece _ -> 'h';
            case RookPiece _ -> 'r';
            case CannonPiece _ -> 'c';
            default -> 'p';   // SoldierPiece
        };
        return p.isRed() ? Character.toUpperCase(base) : base;
    }

    /**
     * 从 FEN 串重建棋盘，覆盖当前 pieces 与 isRedTurn。
     */
    public void loadFromFEN(String fen) {
        for (Piece[] row : pieces) java.util.Arrays.fill(row, null);

        String[] parts = fen.trim().split("\\s+");
        String[] rows = parts[0].split("/");
        if (rows.length != ROWS) {
            throw new IllegalArgumentException("行数不符: 期望 " + ROWS + ", 实际 " + rows.length);
        }
        for (int r = 0; r < ROWS; r++) {
            int c = 0;
            for (char ch : rows[r].toCharArray()) {
                if (Character.isDigit(ch)) {
                    c += ch - '0';                       // 数字代表连续空格
                } else {
                    if (c >= COLS) throw new IllegalArgumentException("列越界 at row " + r);
                    pieces[r][c] = charToPiece(ch);
                    c++;
                }
            }
            if (c != COLS) throw new IllegalArgumentException("该行宽不符 at row " + r);
        }
        if (parts.length > 1) isRedTurn = parts[1].equalsIgnoreCase("w");
    }

    private static Piece charToPiece(char ch) {
        boolean red = Character.isUpperCase(ch);
        switch (Character.toLowerCase(ch)) {
            case 'k':
                return new GeneralPiece(red);
            case 'a':
                return new AdvisorPiece(red);
            case 'e':
                return new ElephantPiece(red);
            case 'h':
                return new HorsePiece(red);
            case 'r':
                return new RookPiece(red);
            case 'c':
                return new CannonPiece(red);
            case 'p':
                return new SoldierPiece(red);
            default:
                throw new IllegalArgumentException("未知棋子字符: " + ch);
        }
    }
}
