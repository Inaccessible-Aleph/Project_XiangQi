package studio.xiangqi.skin;

// 矢量书法笔画语义类型枚举（横/竖/撇/捺/点/牵丝/篆弧）
enum StrokeKind {
    H, // 普通横画
    MAIN_H,
    V, // 竖画
    VH, // 竖钩
    HZ, // 横折
    HZG, // 横折钩
    P, // 撇（起笔重、收笔出尖）
    N, // 捺（起笔轻、收笔重按）
    D, // 点画
    CURVE, // 弯钩 / 竖弯钩
    SILK,
    SEAL_ARC, // 战国古篆专属：纯圆滑弧线铁线笔
    SEAL_POLY // 战国古篆专属：大半径圆角转折铁线框
}
