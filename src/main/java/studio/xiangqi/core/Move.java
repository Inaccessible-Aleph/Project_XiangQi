package studio.xiangqi.core;

// 一步着法的不可变坐标载体（row: 0~9, col: 0~8）
public record Move(int fromRow, int fromCol, int toRow, int toCol) {
    public Move {
        if (!onBoard(fromRow, fromCol) || !onBoard(toRow, toCol)
                || (fromRow == toRow && fromCol == toCol)) {
            throw new IllegalArgumentException("起点或终点无效");
        }
    }

    // 编码为四位 UCCI 坐标，用于状态栏恢复存档时的简要提示
    public String code() {
        return new String(new char[] {
                (char) ('a' + fromCol), (char) ('9' - fromRow),
                (char) ('a' + toCol), (char) ('9' - toRow)
        });
    }

    private static boolean onBoard(int row, int col) {
        return row >= 0 && row < 10 && col >= 0 && col < 9;
    }
}
