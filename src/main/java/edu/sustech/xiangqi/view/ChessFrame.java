package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.auth.SaveManager;
import edu.sustech.xiangqi.auth.SessionManager;
import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.model.Board;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import java.awt.event.ActionListener;

// 主窗口：棋盘 + 菜单（新局、认输、和棋、存档、导入导出 FEN）
public final class ChessFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final BoardPanel boardPanel;
    private ChessController controller;

    public ChessFrame(Board board) {
        super(windowTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        boardPanel = new BoardPanel(board);
        boardPanel.setLayout(null);  // 关键：关闭布局管理器

        setContentPane(boardPanel);
        setSize(1000, 1000);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private static String windowTitle() {
        if (SessionManager.isGuest()) {
            return "中国象棋（游客）";
        }
        String user = SessionManager.getCurrentUser();
        return user == null ? "中国象棋" : "中国象棋 - " + user;
    }

    /** 控制器创建后注入，并生成菜单栏。 */
    public void setController(ChessController controller) {
        this.controller = controller;
        setJMenuBar(buildMenuBar());
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        // ---- 游戏 ----
        JMenu gameMenu = new JMenu("游戏");
        gameMenu.add(menuItem("新局", e -> controller.newGameWithConfirm()));
        gameMenu.add(menuItem("认输", e -> controller.resignWithConfirm()));
        gameMenu.add(menuItem("和棋", e -> controller.offerDrawWithConfirm()));
        gameMenu.addSeparator();
        gameMenu.add(menuItem("退出", e -> System.exit(0)));
        bar.add(gameMenu);

        // ---- 存档（游客不可用）----
        JMenu saveMenu = new JMenu("存档");
        boolean canSave = SaveManager.canUseSave();

        JMenuItem manage = menuItem("存档管理…", e -> controller.openSaveManager());
        JMenuItem quickSave = menuItem("快速保存", e -> controller.quickSave());
        JMenuItem quickLoad = menuItem("快速读取", e -> controller.quickLoad());
        quickSave.setAccelerator(KeyStroke.getKeyStroke("F5"));
        quickLoad.setAccelerator(KeyStroke.getKeyStroke("F9"));

        for (JMenuItem item : new JMenuItem[]{manage, quickSave, quickLoad}) {
            item.setEnabled(canSave);
            if (!canSave) {
                item.setToolTipText("游客模式无法存档，请登录后再试");
            }
        }

        saveMenu.add(manage);
        saveMenu.add(quickSave);
        saveMenu.add(quickLoad);
        bar.add(saveMenu);

        // ---- 棋谱（FEN 导入导出）----
        JMenu fenMenu = new JMenu("棋谱");
        fenMenu.add(menuItem("导入 FEN…", e -> controller.importFen()));
        fenMenu.add(menuItem("导出 FEN…", e -> controller.exportFen()));
        bar.add(fenMenu);

        // ---- 帮助 ----
        JMenu helpMenu = new JMenu("帮助");
        helpMenu.add(menuItem("操作说明", e -> JOptionPane.showMessageDialog(this,
                "走棋：点击拿起棋子，再点击目标格放下；也可以按住棋子直接拖到目标格。\n"
                        + "右键取消选择。\n\n"
                        + "存档：F5 快速保存，F9 快速读取；游客模式不能存档。\n"
                        + "棋谱：菜单“棋谱”里可以导入/导出 FEN 局面。",
                "操作说明", JOptionPane.INFORMATION_MESSAGE)));
        bar.add(helpMenu);

        return bar;
    }

    private JMenuItem menuItem(String text, ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(action);
        return item;
    }
}
