package edu.sustech.xiangqi.model;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * 可序列化的防篡改棋局存档快照（补齐原仓库的 GameState.java）。
 * 与原有 SaveManager 无缝配合：保存 FEN 局面、上一步坐标、终局状态以及 SHA-256 完整性校验码，
 * 读取时可检测存档是否被人恶意修改或格式损坏，且绝不让程序崩溃。
 */
public final class GameState implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String SALT = "sustech-xiangqi-v1";

    private final String fen;
    private final int lastFromRow;
    private final int lastFromCol;
    private final int lastToRow;
    private final int lastToCol;
    private final String statusText;
    private final boolean finished;
    private final String checksum;

    public GameState(String fen, int lastFromRow, int lastFromCol, int lastToRow, int lastToCol,
                     String statusText, boolean finished) {
        this.fen = Objects.requireNonNull(fen, "fen");
        this.lastFromRow = lastFromRow;
        this.lastFromCol = lastFromCol;
        this.lastToRow = lastToRow;
        this.lastToCol = lastToCol;
        this.statusText = statusText == null ? "" : statusText;
        this.finished = finished;
        this.checksum = computeChecksum(this.fen, lastFromRow, lastFromCol, lastToRow, lastToCol,
                this.statusText, finished);
    }

    // 校验存档内容是否被篡改
    public boolean isIntact() {
        if (fen == null || checksum == null) {
            return false;
        }
        String expected = computeChecksum(fen, lastFromRow, lastFromCol, lastToRow, lastToCol,
                statusText == null ? "" : statusText, finished);
        return MessageDigest.isEqual(
                checksum.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }

    public String getFen() { return fen; }
    public boolean hasLastMove() { return lastFromRow >= 0 && lastToRow >= 0; }
    public int getLastFromRow() { return lastFromRow; }
    public int getLastFromCol() { return lastFromCol; }
    public int getLastToRow() { return lastToRow; }
    public int getLastToCol() { return lastToCol; }
    public String getStatusText() { return statusText; }
    public boolean isFinished() { return finished; }

    private static String computeChecksum(String fen, int fr, int fc, int tr, int tc,
                                          String status, boolean finished) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String payload = SALT + "|" + fen + "|" + fr + "," + fc + "->" + tr + "," + tc
                    + "|" + status + "|" + finished;
            return HexFormat.of().formatHex(md.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("缺少 SHA-256 算法", e);
        }
    }
}
