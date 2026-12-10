package edu.sustech.xiangqi.fx;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

// JavaFX 主入口
public final class FxApp extends Application {
    private FxController controller;

    // 启动阶段：先弹登录窗，通过后装配主棋室窗口
    @Override
    public void start(Stage stage) {
        String css = FxApp.class.getResource("/studio/xiangqi/room.css").toExternalForm();
        if (!FxLoginDialog.show(null, css, false)) {
            Platform.exit();
            return;
        }
        controller = new FxController(stage, css);
        FxMainView view = new FxMainView(controller);
        var screen = Screen.getPrimary().getVisualBounds();

        Scene scene = new Scene(view.root,
                Math.min(1080, screen.getWidth() - 24),
                Math.min(760, screen.getHeight() - 60));
        scene.getStylesheets().add(css);

        stage.setScene(scene);
        stage.setTitle("中国象棋 · SUSTech CS109 (JavaFX)");
        stage.setMinWidth(Math.min(780, screen.getWidth()));
        stage.setMinHeight(Math.min(560, screen.getHeight()));

        controller.attach(view);
        stage.show();
    }

    // 窗口关闭时停止棋盘动画线程，防止后台残留
    @Override
    public void stop() {
        if (controller != null) {
            controller.stop();
        }
    }
}
