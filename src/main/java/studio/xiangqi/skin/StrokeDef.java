package studio.xiangqi.skin;

// 汉字骨架中的单根原始笔画定义（语义类型 + 交错控制点）
record StrokeDef(StrokeKind kind, double[] pts) {
    // 便捷工厂方法：利用可变参数（double...）让骨架坐标表的书写简洁直观
    static StrokeDef of(StrokeKind kind, double... pts) {
        return new StrokeDef(kind, pts);
    }
}
