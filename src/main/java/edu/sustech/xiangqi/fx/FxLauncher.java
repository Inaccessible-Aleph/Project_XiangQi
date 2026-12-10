package edu.sustech.xiangqi.fx;

import javafx.application.Application;

// 非模块化启动包装类，供 IDE 直接右键运行 JavaFX 入口
public final class FxLauncher {
    public static void main(String[] args) {
        Application.launch(FxApp.class, args);
    }
}
