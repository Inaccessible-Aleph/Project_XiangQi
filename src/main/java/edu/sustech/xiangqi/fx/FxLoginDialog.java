package edu.sustech.xiangqi.fx;

import edu.sustech.xiangqi.auth.SessionManager;
import edu.sustech.xiangqi.auth.UserService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

// JavaFX 登录/注册/游客模式弹窗，复用项目 UserService 与 SessionManager
public final class FxLoginDialog {
    private FxLoginDialog() {}

    // 显示模态登录弹窗
    public static boolean show(Window owner, String css, boolean allowBack) {
        Dialog<Boolean> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("玩家登录");
        dialog.getDialogPane().getStylesheets().add(css);

        UserService userService = new UserService();
        TextField userField = new TextField();
        userField.setPromptText("字母、数字、中文、下划线（1~32字）");
        PasswordField passField = new PasswordField();
        passField.setPromptText("请输入密码");

        Label feedback = new Label("登录后支持存读档；游客模式免登录即玩但不可存档。");
        feedback.getStyleClass().add("subtle");
        feedback.setWrapText(true);
        feedback.setMaxWidth(340);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("用户名："), 0, 0);
        form.add(userField, 1, 0);
        form.add(new Label("密　码："), 0, 1);
        form.add(passField, 1, 1);

        Button loginBtn = new Button("登录");
        loginBtn.getStyleClass().add("primary");
        Button regBtn = new Button("注册新账户");
        regBtn.getStyleClass().add("action-card");
        Button guestBtn = new Button("游客模式");
        guestBtn.getStyleClass().add("action-card");

        boolean[] accepted = {false};

        // 账号登录：校验密码并写入全局 SessionManager
        loginBtn.setOnAction(e -> {
            String u = userField.getText().trim();
            String p = passField.getText();
            if (u.isEmpty() || p.isEmpty()) {
                feedback.setText("请输入用户名和密码。");
                return;
            }
            if (userService.login(u, p)) {
                SessionManager.login(u);
                accepted[0] = true;
                dialog.setResult(Boolean.TRUE);
                dialog.close();
            } else {
                feedback.setText("用户名或密码错误，请重试或先注册。");
            }
        });

        // 注册新账号：前置正则与 SaveManager 存档目录规则保持一致
        regBtn.setOnAction(e -> {
            String u = userField.getText().trim();
            String p = passField.getText();
            if (u.isEmpty() || p.isEmpty()) {
                feedback.setText("用户名和密码不能为空。");
                return;
            }
            if (!u.matches("[\\p{L}\\p{N}_-]{1,32}")) {
                feedback.setText("用户名仅支持中文、字母、数字、下划线或短横线（1~32位）。");
                return;
            }
            if (userService.register(u, p)) {
                feedback.setText("注册成功！现在可直接点击「登录」进入游戏。");
            } else {
                feedback.setText("该用户名已存在，请换一个用户名。");
            }
        });

        // 游客模式：直接进局但禁用存读档按钮
        guestBtn.setOnAction(e -> {
            SessionManager.loginAsGuest();
            accepted[0] = true;
            dialog.setResult(Boolean.TRUE);
            dialog.close();
        });

        HBox actions = new HBox(8, loginBtn, regBtn, guestBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox content = new VBox(12, form, feedback, actions);
        content.setPadding(new Insets(12, 8, 4, 8));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(
                new ButtonType(allowBack ? "取消" : "退出程序", ButtonBar.ButtonData.CANCEL_CLOSE));
        // 仅在点击登录/游客成功时返回 true，点取消或右上角关闭返回 false
        dialog.setResultConverter(btn -> accepted[0]);
        return Boolean.TRUE.equals(dialog.showAndWait().orElse(false));
    }
}
