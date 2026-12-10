package dev.j27.render;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * 원본 모드의 HUD 스프라이트(182x5 PNG)를 클래스패스에서 직접 읽어 GL 텍스처로 올림.
 * 리소스팩/텍스처 매니저 매핑 이름에 의존하지 않기 위함. (렌더 스레드에서 지연 로드)
 */
public final class Sprites {
    private Sprites() {}

    public static final int WIDTH = 182, HEIGHT = 5;

    public static int background, progress, progress2, regress, regress2;
    private static boolean loaded;
    public static boolean ok;

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
        try {
            background = load("sprint_bar_background");
            progress = load("sprint_bar_progress");
            progress2 = load("sprint_bar_progress_2");
            regress = load("sprint_bar_regress");
            regress2 = load("sprint_bar_regress_2");
        } finally {
            GL11.glPopAttrib();
        }
        ok = background >= 0 && progress >= 0 && progress2 >= 0 && regress >= 0 && regress2 >= 0;
    }

    private static int load(String name) {
        InputStream in = null;
        try {
            in = Sprites.class.getResourceAsStream("/assets/j27/hud/" + name + ".png");
            if (in == null) return -1;
            BufferedImage img = ImageIO.read(in);
            int w = img.getWidth(), h = img.getHeight();
            int[] px = img.getRGB(0, 0, w, h, null, 0, w);
            ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
            for (int p : px) {
                buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
            }
            buf.flip();
            int id = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            return id;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
        }
    }
}
