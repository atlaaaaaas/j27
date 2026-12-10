package dev.j27.render;

import dev.j27.J27Mod;
import dev.j27.config.ChartPosition;
import dev.j27.config.SpeedAnchors;
import dev.j27.config.SpeedAnchors.Anchor;

import java.util.Locale;

public final class VelocityChart {
    public static final int CAPACITY = 100;

    private static final int CHART_HEIGHT = 60;
    private static final int LABEL_HEIGHT = 9;
    private static final int ZERO_OFFSET = 20;
    private static final int ABOVE = CHART_HEIGHT - ZERO_OFFSET;
    private static final int BORDER_INSET = 1;
    private static final int MIN_WIDTH = 2 * BORDER_INSET + 1;

    private static final double MIN_SCALE = 0.05;
    private static final double STEADY_EPSILON = 1.0e-6;

    private static final int BACKGROUND = 0x90505050;
    private static final int BORDER = 0xFFFFFFFF;
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int ZERO_LINE_COLOR = 0xFF000000;
    private static final int SPRINT_LINE_COLOR = 0xFF00FFFF;

    private static final History HISTORY = new History(CAPACITY);

    private VelocityChart() {}

    public static void push(double blocksPerSecond, double scale) {
        HISTORY.push(blocksPerSecond, scale);
    }

    public static void reset() {
        HISTORY.clear();
    }

    public static void renderHud(int guiW, int guiH) {
        if (!J27Mod.showChart || !J27Mod.enabled) return;

        int width = Math.min(CAPACITY + 2 * BORDER_INSET, guiW / 2);
        ChartPosition position = J27Mod.chartPosition;
        int left = leftFor(position, guiW, width, (int) J27Mod.chartPaddingX);
        int bottom = bottomFor(position, guiH, (int) J27Mod.chartPaddingY);
        drawChart(guiH, left, bottom, width);
    }

    private static int leftFor(ChartPosition position, int guiWidth, int width, int padX) {
        switch (position.horizontal) {
            case LEFT: return padX;
            case MIDDLE: return Math.max(0, (guiWidth - width) / 2) + padX;
            default: return Math.max(0, guiWidth - width) - padX;
        }
    }

    private static int bottomFor(ChartPosition position, int guiHeight, int padY) {
        switch (position.vertical) {
            case TOP: return LABEL_HEIGHT + CHART_HEIGHT + padY;
            case CENTER: return (guiHeight + CHART_HEIGHT) / 2 - padY;
            default: return guiHeight - padY;
        }
    }

    private static void drawChart(int guiH, int x, int bottom, int width) {
        if (width < MIN_WIDTH) return;
        if (guiH < CHART_HEIGHT + LABEL_HEIGHT || bottom < CHART_HEIGHT) return;

        int left = x;
        int right = x + width - 1;
        int top = bottom - CHART_HEIGHT;
        int baseline = bottom - ZERO_OFFSET;
        int plotLeft = x + BORDER_INSET;
        int plotWidth = width - 2 * BORDER_INSET;

        SpeedAnchors.Resolved anchors = J27Mod.anchors.resolved();
        int skip = Math.max(0, CAPACITY - plotWidth);
        int from = skip;
        int count = Math.max(0, HISTORY.size - skip);
        int sprintY = baseline - heightFor(anchors.forward(Anchor.SPRINT), anchors);

        // 배경
        Gfx.rect(left, top, right + 1, bottom, BACKGROUND);
        // 스프린트 기준선
        Gfx.hLine(left, right, sprintY, SPRINT_LINE_COLOR);

        // 막대
        double total = 0.0, max = 0.0, maxMagnitude = 0.0;
        for (int i = 0; i < count; i++) {
            int slot = HISTORY.slot(from + i);
            double value = HISTORY.values[slot];
            double scale = HISTORY.scales[slot];
            drawBar(plotLeft + i, baseline, value, scale, anchors);

            double magnitude = Math.abs(value);
            if (magnitude > maxMagnitude) {
                maxMagnitude = magnitude;
                max = value;
            }
            total += value;
        }

        // 테두리
        Gfx.hLine(left, right, top, BORDER);
        Gfx.hLine(left, right, bottom - 1, BORDER);
        Gfx.vLine(left, top, bottom, BORDER);
        Gfx.vLine(right, top, bottom, BORDER);

        // 평균/최대
        if (count > 0) {
            String avgText = format(total / count) + " avg";
            String maxText = format(max) + " max";
            int y = top - LABEL_HEIGHT;
            Gfx.text(avgText, left + 2, y, LABEL_COLOR);
            Gfx.text(maxText, right - Gfx.textWidth(maxText) - 1, y, LABEL_COLOR);
        }

        // 가이드
        Gfx.hLine(left + 1, right - 1, baseline - 1, ZERO_LINE_COLOR);
        shaded(format(anchors.forward(Anchor.SPRINT) * HISTORY.latestScale()) + " bl/s", left + 1, sprintY + 1);
        shaded("0 bl/s", left + 1, baseline + 1);
    }

    private static void drawBar(int x, int baseline, double value, double scale, SpeedAnchors.Resolved anchors) {
        double normalized = value / Math.max(scale, MIN_SCALE);
        int color = 0xFF000000 | SpeedColors.rgb(normalized, anchors);
        int height = heightFor(normalized, anchors);

        if (height >= 0) {
            Gfx.rect(x, baseline - Math.max(height, 1), x + 1, baseline, color);
        } else {
            Gfx.rect(x, baseline, x + 1, baseline - height, color);
        }
    }

    private static void shaded(String text, int x, int y) {
        Gfx.rect(x, y, x + Gfx.textWidth(text) + 1, y + LABEL_HEIGHT, BACKGROUND);
        Gfx.text(text, x + 1, y + 1, LABEL_COLOR);
    }

    private static int heightFor(double blocksPerSecond, SpeedAnchors.Resolved anchors) {
        if (blocksPerSecond >= 0.0) {
            return (int) Math.round(blocksPerSecond * ABOVE / anchors.forward(Anchor.MAX));
        }
        int h = (int) Math.round(-blocksPerSecond * ZERO_OFFSET / anchors.backward(Anchor.MAX));
        return -Math.max(0, Math.min(ZERO_OFFSET, h));
    }

    private static String format(double blocksPerSecond) {
        return String.format(Locale.ROOT, "%.2f", blocksPerSecond);
    }

    private static final class History {
        final double[] values;
        final double[] scales;
        final int capacity;
        int start;
        int size;
        int uniformRun;

        History(int capacity) {
            this.capacity = capacity;
            this.values = new double[capacity];
            this.scales = new double[capacity];
        }

        void push(double value, double scale) {
            if (isSteady(value, scale)) return;

            uniformRun = matchesNewest(value, scale) ? Math.min(uniformRun + 1, capacity) : 1;

            int i = wrap(start + size);
            values[i] = value;
            scales[i] = scale;
            if (size < capacity) {
                size++;
            } else {
                start = wrap(start + 1);
            }
        }

        private boolean isSteady(double value, double scale) {
            return size == capacity && uniformRun >= capacity && matchesNewest(value, scale);
        }

        private boolean matchesNewest(double value, double scale) {
            if (size == 0) return false;
            int newest = slot(size - 1);
            return same(values[newest], value) && same(scales[newest], scale);
        }

        private static boolean same(double a, double b) {
            return Math.abs(a - b) < STEADY_EPSILON;
        }

        void clear() {
            start = 0;
            size = 0;
            uniformRun = 0;
        }

        int slot(int index) {
            return wrap(start + index);
        }

        double latestScale() {
            return size == 0 ? 1.0 : scales[slot(size - 1)];
        }

        private int wrap(int index) {
            return index >= capacity ? index - capacity : index;
        }
    }
}
