package studio.xiangqi.core;

import java.util.Objects;

// 仅供 BoardCanvas 渲染的不可变局面快照
public final class Position {
    private final char[] board;
    private final Side turn;
    private final int redKing;
    private final int blackKing;
    private final boolean inCheck;

    private Position(char[] board, Side turn, int redKing, int blackKing, boolean inCheck) {
        this.board = board;
        this.turn = turn;
        this.redKing = redKing;
        this.blackKing = blackKing;
        this.inCheck = inCheck;
    }

    // 根据 90 格字符数组、当前行棋方与原项目 Board 算出的将军标志，创建不可变渲染快照
    public static Position snapshot(char[] cells, Side turn, boolean inCheck) {
        if (cells == null || cells.length != 90) {
            throw new IllegalArgumentException("棋盘须为 90 格");
        }
        char[] copy = cells.clone();
        String ranks = new String(copy);
        return new Position(copy, Objects.requireNonNull(turn),
                ranks.indexOf('K'), ranks.indexOf('k'), inCheck);
    }

    public Side turn() {
        return turn;
    }

    public char at(int row, int col) {
        return board[row * 9 + col];
    }

    public int kingIndex(Side side) {
        return side == Side.RED ? redKing : blackKing;
    }

    public boolean inCheck() {
        return inCheck;
    }
}
