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

    // 返回当前是否轮到红方行棋
    public boolean isRedTurn() {
        return isRedTurn;
    }

    // 重置为初始开局并切回红先
    public void reset() {
        for (Piece[] row : pieces) {
            java.util.Arrays.fill(row, null);
        }
        initializePieces();
        isRedTurn = true;
    }

    // 检查指定颜色的将帅是否被将军
    // 注意：这里不再借用敌方棋子的 canMove 去“反推”直线攻击，而是直接按几何关系判定。
    //       canMove 只用于马、兵这两种“走法 == 攻击方式”的棋子，避免飞将这类特殊规则被漏掉。
    public boolean isKingInCheck(boolean isRedKing) {
        int[] kingPos = findKingPos(isRedKing);
        if (kingPos == null) {
            return true; // 将帅不在盘上（残局 FEN，或已经被吃），视为无法脱困
        }
        int kingRow = kingPos[0], kingCol = kingPos[1];

        // 1. 四条直线：车、炮，以及“飞将”（将帅照面）
        int[][] straight = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : straight) {
            int blockers = 0; // 从将位出发已经遇到的阻挡子个数
            for (int r = kingRow + d[0], c = kingCol + d[1]; isInside(r, c); r += d[0], c += d[1]) {
                Piece p = getPieceAt(r, c);
                if (p == null) continue; // 空格直接穿过

                boolean enemy = p.isRed() != isRedKing;

                if (blockers == 0) {
                    // 第一个遇到的子：车可以直接打到将位；敌方将帅则构成“照面”（同列无遮挡）
                    if (enemy) {
                        if (p instanceof RookPiece) return true;
                        if (p instanceof GeneralPiece) {
                            boolean sameFile = (c == kingCol);            // 同一纵线且中间无子 → 飞将
                            boolean adjacent = Math.abs(r - kingRow) + Math.abs(c - kingCol) == 1;
                            if (sameFile || adjacent) return true;
                        }
                    }
                    blockers = 1; // 不论敌我，这个子都可能当炮架
                    continue;
                }

                // 中间恰好隔了一个子：此时只有炮能打到将位（第二个子若是车等已被挡住）
                if (enemy && p instanceof CannonPiece) return true;
                break; // 第二个子之后，车被挡、炮的炮架也超过一个，不必再看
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

        // 3. 十字相邻 4 格上的敌兵：过河横行、前进方向同样交给 SoldierPiece.canMove
        int[][] pawnDelta = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : pawnDelta) {
            int r = kingRow + d[0], c = kingCol + d[1];
            Piece p = getPieceAt(r, c);
            if (p != null && p.isRed() != isRedKing && p.canMove(this, r, c, kingRow, kingCol)) {
                return true;
            }
        }

        return false;
    }

    // 辅助方法：在整张棋盘上寻找将帅坐标（不再只扫九宫，避免自定义残局/九宫外的帅漏找）
    // 返回 int[]{row, col}，如果没找到返回 null
    private int[] findKingPos(boolean isRed) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Piece p = pieces[r][c];
                if (p instanceof GeneralPiece && p.isRed() == isRed) {
                    return new int[]{r, c};
                }
            }
        }
        return null;
    }

    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;
        }
        return pieces[row][col];
    }

    public enum MoveResult {INVALID, MOVED, CHECK, CHECKMATE, STALEMATE}

    /**
     * 纯校验：规则合法且走完不被将军；不改棋盘、不切回合。
     * 将帅不允许被直接吃掉（终局由 tryMove 返回 CHECKMATE 表示）。
     */
    public boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) return false;
        if (fromRow == toRow && fromCol == toCol) return false;

        Piece p = getPieceAt(fromRow, fromCol);
        if (p == null) return false;

        Piece targetPiece = getPieceAt(toRow, toCol);
        if (targetPiece != null) {
            if (targetPiece.isRed() == p.isRed()) return false;       // 不能吃己方棋子
            if (targetPiece instanceof GeneralPiece) return false;    // 将帅不作为可吃目标
        }

        if (!p.canMove(this, fromRow, fromCol, toRow, toCol)) return false;

        // 模拟落子 -> 判将 -> 原地回退
        pieces[toRow][toCol] = p;
        pieces[fromRow][fromCol] = null;
        try {
            return !isKingInCheck(p.isRed());   // 注意：用移动方的阵营，不要用字段 isRed
        } finally {
            pieces[fromRow][fromCol] = p;
            pieces[toRow][toCol] = targetPiece;
        }
    }

    /**
     * 提交着法：真正的落子与回合切换。
     */
    private void applyMove(int fromRow, int fromCol, int toRow, int toCol) {
        pieces[toRow][toCol] = getPieceAt(fromRow, fromCol);
        pieces[fromRow][fromCol] = null;
        isRedTurn = !isRedTurn;
    }

    /**
     * 提交着法，并给出落子后对手的状态：
     * INVALID 非法；MOVED 正常；CHECK 将军；CHECKMATE 将死；STALEMATE 困毙（无子可动，亦判负）。
     */
    public MoveResult tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) return MoveResult.INVALID; // 先挡越界
        Piece p = pieces[fromRow][fromCol];
        if (p == null || p.isRed() != isRedTurn) return MoveResult.INVALID;             // 回合校验只留在公开入口
        if (!isLegalMove(fromRow, fromCol, toRow, toCol)) return MoveResult.INVALID;

        applyMove(fromRow, fromCol, toRow, toCol);

        // 此时 isRedTurn 已经切换到对手
        boolean opponentInCheck = isKingInCheck(isRedTurn);
        if (!hasAnyLegalMove(isRedTurn)) {
            return opponentInCheck ? MoveResult.CHECKMATE : MoveResult.STALEMATE;
        }
        return opponentInCheck ? MoveResult.CHECK : MoveResult.MOVED;
    }

    /**
     * 指定一方是否存在至少一个合法着法。用 isLegalMove，无需回退，也无需篡改 isRedTurn。
     * 先按“目标格必须为空或是敌子”做剪枝，避免每个着法都做一次模拟。
     */
    private boolean hasAnyLegalMove(boolean side) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Piece p = pieces[r][c];
                if (p == null || p.isRed() != side) continue;
                for (int tr = 0; tr < ROWS; tr++) {
                    for (int tc = 0; tc < COLS; tc++) {
                        if (tr == r && tc == c) continue;
                        Piece target = pieces[tr][tc];
                        if (target != null
                                && (target.isRed() == side || target instanceof GeneralPiece)) {
                            continue; // 同色子、将帅都不是可选目标
                        }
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
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("FEN 不能为空");
        }
        String[] parts = fen.trim().split("\\s+");
        String[] rows = parts[0].split("/", -1);
        if (rows.length != ROWS) {
            throw new IllegalArgumentException("行数不符: 期望 " + ROWS + ", 实际 " + rows.length);
        }
        // 先解析到临时数组，全部校验通过后再原子提交，防止损坏的 FEN 半途清空原棋盘
        Piece[][] parsed = new Piece[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            int c = 0;
            for (char ch : rows[r].toCharArray()) {
                if (ch >= '1' && ch <= '9') {
                    c += ch - '0';
                } else {
                    if (c >= COLS) throw new IllegalArgumentException("列越界 at row " + r);
                    parsed[r][c] = charToPiece(ch);
                    c++;
                }
            }
            if (c != COLS) throw new IllegalArgumentException("该行宽不符 at row " + r);
        }
        boolean nextRedTurn = true;
        if (parts.length > 1) {
            if (parts[1].equalsIgnoreCase("w") || parts[1].equalsIgnoreCase("r")) {
                nextRedTurn = true;
            } else if (parts[1].equalsIgnoreCase("b")) {
                nextRedTurn = false;
            } else {
                throw new IllegalArgumentException("非法回合标记: " + parts[1]);
            }
        }
        for (int r = 0; r < ROWS; r++) {
            System.arraycopy(parsed[r], 0, pieces[r], 0, COLS);
        }
        isRedTurn = nextRedTurn;
    }

    private static Piece charToPiece(char ch) {
        boolean red = Character.isUpperCase(ch);
        switch (Character.toLowerCase(ch)) {
            case 'k':
                return new GeneralPiece(red);
            case 'a':
                return new AdvisorPiece(red);
            case 'e', 'b':
                return new ElephantPiece(red);
            case 'h', 'n':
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
