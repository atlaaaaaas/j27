package dev.j27.render;

import dev.j27.config.SpeedAnchors;
import dev.j27.config.SpeedAnchors.Anchor;

public final class SpeedColors {
    private static final int BLUE = 0x0000FF;
    private static final int PINK = 0xFFAACC;
    private static final int PURPLE = 0x9900FF;
    private static final int RED = 0xFF0000;
    private static final int WHITE = 0xFFFFFF;
    private static final int ORANGE = 0xFFA500;
    private static final int YELLOW = 0xFFFF00;
    private static final int GREEN = 0x00FF00;
    private static final int CYAN = 0x00FFFF;

    private SpeedColors() {}

    public static int rgb(double blocksPerSecond, SpeedAnchors.Resolved anchors) {
        if (blocksPerSecond < 0.0) {
            double crouch = anchors.backward(Anchor.CROUCH);
            if (blocksPerSecond >= -crouch) {
                return lerp(blocksPerSecond, -crouch, RED, 0.0, WHITE, anchors.forward(Anchor.CROUCH), ORANGE);
            }

            double sprint = anchors.backward(Anchor.SPRINT);
            if (blocksPerSecond >= -sprint) {
                return lerp(blocksPerSecond, -sprint, PINK, -anchors.backward(Anchor.WALK), PURPLE, -crouch, RED);
            }

            double max = anchors.backward(Anchor.MAX);
            return blocksPerSecond > -max
                    ? lerp(blocksPerSecond, -max, BLUE, -sprint, PINK)
                    : BLUE;
        }

        double crouch = anchors.forward(Anchor.CROUCH);
        if (blocksPerSecond < crouch) {
            return lerp(blocksPerSecond, -anchors.backward(Anchor.CROUCH), RED, 0.0, WHITE, crouch, ORANGE);
        }

        double sprint = anchors.forward(Anchor.SPRINT);
        if (blocksPerSecond < sprint) {
            return lerp(blocksPerSecond, crouch, ORANGE, anchors.forward(Anchor.WALK), YELLOW, sprint, GREEN);
        }

        double max = anchors.forward(Anchor.MAX);
        return blocksPerSecond < max
                ? lerp(blocksPerSecond, sprint, GREEN, max, CYAN)
                : CYAN;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** sRGB 값을 채널별로 그대로 보간 (원본 ARGB.srgbLerp 와 동일한 방식) */
    private static int mix(float t, int a, int b) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int lerp(double value, double min, int minColor, double max, int maxColor) {
        value = clamp(value, min, max);
        return mix((float) ((value - min) / (max - min)), minColor, maxColor);
    }

    private static int lerp(double value, double min, int minColor, double median, int medianColor, double max, int maxColor) {
        value = clamp(value, min, max);
        return value < median
                ? mix((float) ((value - min) / (median - min)), minColor, medianColor)
                : mix((float) ((value - median) / (max - median)), medianColor, maxColor);
    }
}
