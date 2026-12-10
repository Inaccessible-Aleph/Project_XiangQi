package studio.xiangqi.audio;

import java.util.Objects;
import javax.sound.sampled.*;
import java.util.concurrent.CompletableFuture;

// 纯代码 PCM 音效合成器：用正弦波在虚拟线程实时合成木质落子与钟鸣声
public final class SoundSynthesizer {
    // 音频格式规格：采样率 44100 Hz（CD 音质，每秒采样 44100 次）、16 位有符号整数（每帧 2 字节）、
    public static final AudioFormat FORMAT = new AudioFormat(44100, 16, 1, true, false);

    private SoundSynthesizer() {}

    // 把指定的音效合成为 16 位小端序 PCM 原始字节数组
    public static byte[] synthesize(SoundEffect effect, double volume) {
        Objects.requireNonNull(effect);
        if (!Double.isFinite(volume) || volume < 0 || volume > 1) {
            throw new IllegalArgumentException("音量范围为 0 到 1");
        }
        // 根据不同事件设定合理的持续时长（单位：秒）
        double duration = switch (effect) {
            case MOVE, ILLEGAL -> .18;
            case CAPTURE -> .32;
            case CHECK -> .44;
            case RESIGN -> .72;
            case CHECKMATE, STALEMATE -> 1.35;
        };
        int frames = (int) (duration * FORMAT.getSampleRate());
        byte[] data = new byte[frames * 2];

        for (int i = 0; i < frames; i++) {
            double t = i / FORMAT.getSampleRate();
            // 根据事件类型组合不同的物理声波
            double sound = switch (effect) {
                case MOVE -> wood(t, 470); // 清脆单声落子木敲
                case CAPTURE -> .85 * wood(t, 330) + wood(t - .085, 270); // 厚重双声撞击吃子
                case ILLEGAL -> note(t, 98, 22) + .3 * note(t, 105, 26); // 低沉闷响提示非法落点
                case CHECK -> bell(t, 1150, 16) + bell(t - .14, 1490, 15); // 高音双钟警报“将军！”
                case RESIGN -> note(t, 330, 8) + note(t - .21, 196, 7); // 下行双音表达认输
                case CHECKMATE -> bell(t, 147, 4) + arpeggio(t - .16, 294); // 低音大钟 + 上行三和弦“将死”
                case STALEMATE -> bell(t, 131, 4.8) + arpeggio(t - .22, 220); // 略沉郁的钟声 + 和弦“困毙”
            };
            // 尾部淡出包络（最后 220 帧 ≈ 5 毫秒平滑降到 0），防止声音戛然而止产生刺耳的“咔哒”爆音
            double fade = Math.min(1, (frames - 1 - i) / 220.0);
            // Math.tanh(sound) 是软削波函数，把任意振幅温柔压缩进 (-1, 1) 之间防止破音；再放大到 16 位整数范围
            short sample = (short) Math.round(29000 * volume * fade * Math.tanh(sound));
            // 小端序拆分 16 位 short 为两个字节
            data[2 * i] = (byte) sample;
            data[2 * i + 1] = (byte) (sample >> 8);
        }
        return data;
    }

    // 单个基础正弦音符：正弦波 × 极快起音包络(防爆音) × 指数衰减(e^-decay*t)
    private static double note(double t, double hz, double decay) {
        if (t < 0) {
            return 0; // 还没到延迟起音时刻，保持静音
        }
        return Math.sin(2 * Math.PI * hz * t) * Math.min(1, t * 700) * Math.exp(-decay * t);
    }

    // 模拟金属钟磬音色：基频 + 非整数倍泛音（2.71 倍频，正是金属敲击发亮的特征）
    private static double bell(double t, double hz, double decay) {
        return note(t, hz, decay) + .38 * note(t, 2.71 * hz, decay * 1.6);
    }

    // 模拟木质棋子敲击棋盘声：低频木腔共振 + 中频泛音 + 极快衰减的高频瞬态敲击声(2870Hz)
    private static double wood(double t, double hz) {
        return note(t, hz, 30) + .65 * note(t, hz * 1.63, 70) + .45 * note(t, 2870, 140);
    }

    // 模拟大三和弦上行琶音
    private static double arpeggio(double t, double root) {
        return bell(t, root, 6) + bell(t - .18, root * 1.25, 6) + bell(t - .36, root * 1.5, 5);
    }

    // 在独立虚拟线程中异步合成并播放音效，返回 CompletableFuture 供调用方按需监听完成或忽略异常
    public static CompletableFuture<Void> play(SoundEffect effect, double volume) {
        return CompletableFuture.runAsync(() -> {
            byte[] pcm = synthesize(effect, volume);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
                line.open(FORMAT);
                line.start();
                line.write(pcm, 0, pcm.length); // 把音频数据送入声卡缓冲区
                line.drain(); // 等待缓冲区里的声音全部播完再关闭线路
            } catch (LineUnavailableException e) {
                throw new IllegalStateException("音频设备不可用", e);
            }
        }, Thread::startVirtualThread);
    }
}
