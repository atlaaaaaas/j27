package dev.j27.render;

import dev.j27.J27Mod;
import dev.j27.compat.Mc;
import net.minecraft.entity.player.PlayerEntity;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.util.Locale;

/** InGameHud.render 끝에서 호출되어 속도 바 / 속도 텍스트 / 그래프를 그림. */
public final class HudRenderer {
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private HudRenderer() {}

    public static void renderAll(float partialTick) {
        if (!J27Mod.enabled || Mc.hudHidden()) return;
        PlayerEntity player = Mc.player();
        if (player == null) return;

        int[] size = guiSize();
        int guiW = size[0], guiH = size[1];

        // 속도값 갱신 + 바 그리기 (바를 숨겨도 속도 텍스트용으로 속도는 항상 갱신)
        SprintBarRenderer.render(player, partialTick, guiW, guiH);

        if (J27Mod.showTexts) {
            String text = String.format(Locale.ROOT, "%.2f bl/s", J27Mod.speed);
            int cx = guiW / 2;
            int cy = guiH / 2;
            Gfx.text(text, cx - Gfx.textWidth(text) / 2f + (int) J27Mod.speedOffsetX, cy + (int) J27Mod.speedOffsetY, speedColor());
        }

        VelocityChart.renderHud(guiW, guiH);
    }

    private static int speedColor() {
        int alpha = Math.max(26, Math.min(255, J27Mod.textOpacity));
        double norm = J27Mod.speed / Math.max(J27Mod.speedScale, 0.05);
        return (alpha << 24) | (SpeedColors.rgb(norm, J27Mod.anchors.resolved()) & 0x00FFFFFF);
    }

    /**
     * 현재 GUI 좌표계 크기(스케일 적용된 너비/높이).
     * HUD 를 그리는 시점의 투영 행렬(ortho)에서 직접 읽어서, ScaledResolution 계열 매핑 이름에 의존하지 않음.
     */
    public static int[] guiSize() {
        try {
            MATRIX.clear();
            GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, MATRIX);
            float m0 = MATRIX.get(0), m5 = MATRIX.get(5);
            if (m0 > 0f && m5 < 0f) {
                int w = Math.round(2f / m0);
                int h = Math.round(-2f / m5);
                if (w > 0 && h > 0 && w <= 8192 && h <= 8192) return new int[] { w, h };
            }
        } catch (Throwable ignored) {
        }
        // 폴백: GUI 스케일 2 로 가정
        return new int[] { Math.max(1, Display.getWidth() / 2), Math.max(1, Display.getHeight() / 2) };
    }
}
