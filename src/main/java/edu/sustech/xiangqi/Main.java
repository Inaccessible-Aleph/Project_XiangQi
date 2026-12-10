package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.fx.FxApp;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.view.LoginFrame;
import javafx.application.Application;

import javax.swing.SwingUtilities;

// 程序入口。
//   java Main         -> 启动 JavaFX 版（登录窗 -> 棋室）
//   java Main swing   -> 启动 Swing 老界面（默认 JavaFX 不可用时可用）
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && "swing".equalsIgnoreCase(args[0])) {
            startSwing();
            return;
        }

        // 关键点：由“不是 Application 子类”的 Main 去调用 launch，
        // 这样用 classpath（而不是 module-path）方式运行 JavaFX 时，
        // 不会报 "JavaFX runtime components are missing"。
        Application.launch(FxApp.class, args);
    }

    /** Swing 版入口：登录窗 -> 棋盘。 */
    public static void startSwing() {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    // 登录或游客模式成功后调用（Swing 版）
    public static void startGame() {
        SwingUtilities.invokeLater(() -> {
            Board board = new Board();
            ChessFrame frame = new ChessFrame(board);
            ChessController controller = new ChessController(board, frame.getBoardPanel());
            frame.getBoardPanel().addMouseListener(controller);
            frame.getBoardPanel().addMouseMotionListener(controller); // 拖动行棋需要
            frame.setController(controller);                          // 生成菜单栏
            frame.setVisible(true);
        });
    }
}
