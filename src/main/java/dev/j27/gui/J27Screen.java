package dev.j27.gui;

import dev.j27.J27Mod;
import dev.j27.compat.Mc;
import dev.j27.config.J27Config;
import dev.j27.config.SpeedAnchors.Anchor;
import dev.j27.config.SpeedAnchors.Direction;
import dev.j27.render.Gfx;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 설정 화면 (원본의 ModMenu 설정 화면 대체). k27 의 EditorScreen 방식:
 *  - 행의 왼쪽 절반 클릭 = 값 감소/이전, 오른쪽 절반 클릭 = 값 증가/다음 (Shift = 큰 단위)
 *  - 마우스 휠로 스크롤, ESC 로 닫기
 */
public class J27Screen extends Screen {
    private static final int PANEL_W = 230, ROW_H = 12, TOP = 28;

    private interface Adjust { void apply(int dir, boolean big); }
    private interface Label { String get(); }

    private static final class Row {
        final String title;
        final Label label;
        final Adjust adjust;
        final boolean header;

        Row(String title, Label label, Adjust adjust, boolean header) {
            this.title = title; this.label = label; this.adjust = adjust; this.header = header;
        }
    }

    private final List<Row> rows = new ArrayList<Row>();
    private int scroll;

    public J27Screen() {
        header("Speedometer");
        toggle("Enabled", () -> J27Mod.enabled, v -> J27Mod.enabled = v);
        toggle("Show bar", () -> J27Mod.showBar, v -> J27Mod.showBar = v);
        toggle("Smooth bar", () -> J27Mod.smoothBar, v -> J27Mod.smoothBar = v);
        toggle("Show speed text", () -> J27Mod.showTexts, v -> J27Mod.showTexts = v);
        toggle("Show chart", () -> J27Mod.showChart, v -> J27Mod.setShowChart(v));
        number("Hide bar after XP (ticks)", () -> "" + J27Mod.hideTicksAfterXp,
            (d, big) -> J27Mod.hideTicksAfterXp = clamp(J27Mod.hideTicksAfterXp + d * (big ? 10 : 1), 0, 200));

        header("Velocity mode");
        toggle("Total velocity (3D)", () -> J27Mod.totalVelocity, v -> J27Mod.totalVelocity = v);
        toggle("Objective velocity (ignore facing)", () -> J27Mod.objectiveVelocity, v -> J27Mod.objectiveVelocity = v);
        toggle("Relative to speed", () -> J27Mod.relativeToSpeed, v -> J27Mod.relativeToSpeed = v);

        header("Text");
        number("Opacity", () -> "" + J27Mod.textOpacity,
            (d, big) -> J27Mod.textOpacity = clamp(J27Mod.textOpacity + d * (big ? 25 : 5), 26, 255));
        number("Offset X", () -> fmt(J27Mod.speedOffsetX),
            (d, big) -> J27Mod.speedOffsetX = J27Mod.speedOffsetX + d * (big ? 10 : 1));
        number("Offset Y", () -> fmt(J27Mod.speedOffsetY),
            (d, big) -> J27Mod.speedOffsetY = J27Mod.speedOffsetY + d * (big ? 10 : 1));

        header("Chart");
        number("Position", () -> J27Mod.chartPosition.display(),
            (d, big) -> J27Mod.chartPosition = J27Mod.chartPosition.step(d));
        number("Padding X", () -> fmt(J27Mod.chartPaddingX),
            (d, big) -> J27Mod.chartPaddingX = Math.max(0, J27Mod.chartPaddingX + d * (big ? 10 : 1)));
        number("Padding Y", () -> fmt(J27Mod.chartPaddingY),
            (d, big) -> J27Mod.chartPaddingY = Math.max(0, J27Mod.chartPaddingY + d * (big ? 10 : 1)));

        for (Direction dir : Direction.values()) {
            header("Speed anchors - " + dir.display() + " (bl/s)");
            for (Anchor a : Anchor.values()) {
                final Direction fd = dir;
                final Anchor fa = a;
                number(a.display(), () -> fmt(Math.abs(J27Mod.anchors.get(fd, fa))),
                    (d, big) -> J27Mod.anchors.set(fd, fa, Math.max(0.1, Math.abs(J27Mod.anchors.get(fd, fa)) + d * (big ? 1.0 : 0.1))));
            }
        }
        rows.add(new Row("Reset anchors to default", () -> "", (d, big) -> J27Mod.anchors.reset(), false));
    }

    // ------------------------------------------------------------ row helpers
    private interface Getter { boolean get(); }
    private interface Setter { void set(boolean v); }
    private interface Describe { String get(); }
    private interface Step { void apply(int dir, boolean big); }

    private void header(String t) {
        rows.add(new Row(t, () -> "", (d, b) -> { }, true));
    }

    private void toggle(String name, final Getter g, final Setter s) {
        rows.add(new Row(name, () -> g.get() ? "ON" : "OFF", (d, b) -> s.set(!g.get()), false));
    }

    private void number(String name, final Describe label, final Step step) {
        rows.add(new Row(name, () -> label.get(), (d, b) -> step.apply(d, b), false));
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static String fmt(double v) { return String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", ""); }

    private int panelX() { return (width - PANEL_W) / 2; }

    private int viewBottom() { return height - 18; }

    private int maxScroll() { return Math.max(0, rows.size() * ROW_H - (viewBottom() - TOP)); }

    // ----------------------------------------------------------------- render
    @Override
    public void render(int mx, int my, float partial) {
        int wheel = Mouse.getDWheel();
        if (wheel != 0) scroll = clamp(scroll - (wheel > 0 ? 3 * ROW_H : -3 * ROW_H), 0, maxScroll());

        Gfx.rect(0, 0, width, height, 0x88000000);

        int px = panelX();
        Gfx.rect(px, 4, px + PANEL_W, height - 4, 0xCC101018);
        Gfx.outline(px, 4, PANEL_W, height - 8, 0xFF3A3A55);
        Gfx.text("j27  -  HerosGotMotion (1.8.9)", px + 6, 8, 0xFFFFFFFF);

        int y = TOP - scroll;
        for (Row r : rows) {
            if (y + ROW_H > TOP && y < viewBottom()) {
                if (r.header) {
                    Gfx.text(r.title, px + 6, y + 2, 0xFFAAAAFF);
                } else {
                    if (my >= y && my < y + ROW_H && my >= TOP && my < viewBottom() && mx >= px && mx < px + PANEL_W) {
                        Gfx.rect(px + 2, y, px + PANEL_W - 2, y + ROW_H, 0x33FFFFFF);
                    }
                    Gfx.text("<", px + 5, y + 2, 0x88FFFFFF);
                    Gfx.text(">", px + PANEL_W - 11, y + 2, 0x88FFFFFF);
                    String label = r.label.get();
                    Gfx.text(label.isEmpty() ? r.title : r.title + ": " + label, px + 15, y + 2, 0xFFFFFFFF);
                }
            }
            y += ROW_H;
        }
        // 가려진 영역 덮기 (패널 위/아래 가장자리)
        Gfx.rect(px + 1, 5, px + PANEL_W - 1, TOP - 1, 0xCC101018);
        Gfx.text("j27  -  HerosGotMotion (1.8.9)", px + 6, 8, 0xFFFFFFFF);
        Gfx.rect(px + 1, viewBottom(), px + PANEL_W - 1, height - 5, 0xCC101018);
        Gfx.text("Click < > sides | wheel: scroll | Shift: big step | ESC: close", px + 6, height - 14, 0x99FFFFFF);
    }

    // ------------------------------------------------------------------ input
    @Override
    public void mouseClicked(int mx, int my, int button) {
        int px = panelX();
        if (mx < px || mx >= px + PANEL_W || my < TOP || my >= viewBottom()) return;
        int index = (my - TOP + scroll) / ROW_H;
        if (index < 0 || index >= rows.size()) return;
        Row r = rows.get(index);
        if (r.header) return;
        int dir = mx < px + PANEL_W / 2 ? -1 : 1;
        boolean big = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        r.adjust.apply(dir, big);
        J27Config.saveCurrent();
    }

    @Override
    public void keyPressed(char c, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            J27Config.saveCurrent();
            Mc.open(null);
        }
    }
}
