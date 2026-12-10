package dev.j27.render;

import dev.j27.compat.Mc;
import org.lwjgl.opengl.GL11;

/** 1.8.9 용 간단한 즉시모드 그리기 도우미. GL 상태는 attrib 로 감싸서 바닐라 상태 캐시와 어긋나지 않게 함. */
public final class Gfx {
    private Gfx() {}

    public static void rect(float x1, float y1, float x2, float y2, int argb) {
        float a = (argb >>> 24 & 255) / 255f;
        if (a <= 0f) return;
        float r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, b = (argb & 255) / 255f;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1, y2);
        GL11.glVertex2f(x2, y2);
        GL11.glVertex2f(x2, y1);
        GL11.glVertex2f(x1, y1);
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    public static void hLine(int x1, int x2, int y, int argb) { rect(x1, y, x2 + 1, y + 1, argb); }

    public static void vLine(int x, int y1, int y2, int argb) { rect(x, y1, x + 1, y2, argb); }

    public static void outline(float x, float y, float w, float h, int argb) {
        rect(x, y, x + w, y + 1, argb);
        rect(x, y + h - 1, x + w, y + h, argb);
        rect(x, y + 1, x + 1, y + h - 1, argb);
        rect(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }

    /** 텍스처의 일부분(u 부터 w 픽셀)을 (x, y) 에 그림. 텍스처 크기는 texW x texH. */
    public static void sprite(int texId, int texW, int texH, int u, int v, float x, float y, int w, int h) {
        if (texId < 0 || w <= 0 || h <= 0) return;
        float u0 = u / (float) texW, u1 = (u + w) / (float) texW;
        float v0 = v / (float) texH, v1 = (v + h) / (float) texH;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(u0, v1); GL11.glVertex2f(x, y + h);
        GL11.glTexCoord2f(u1, v1); GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(u1, v0); GL11.glVertex2f(x + w, y);
        GL11.glTexCoord2f(u0, v0); GL11.glVertex2f(x, y);
        GL11.glEnd();
        GL11.glPopAttrib(); // 텍스처 바인딩도 함께 복원됨
    }

    public static void text(String s, float x, float y, int argb) {
        if ((argb >>> 24) < 8) return; // 알파가 너무 낮으면 폰트 렌더러가 불투명으로 처리함
        Mc.font().drawWithShadow(s, x, y, argb);
    }

    public static int textWidth(String s) { return Mc.font().getStringWidth(s); }

    public static int mulAlpha(int argb, float m) {
        int a = (int) ((argb >>> 24) * Math.max(0f, Math.min(1f, m)));
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
