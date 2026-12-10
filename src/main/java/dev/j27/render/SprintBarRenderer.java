package dev.j27.render;

import dev.j27.J27Mod;
import dev.j27.compat.Mc;
import dev.j27.config.SpeedAnchors;
import dev.j27.config.SpeedAnchors.Anchor;
import net.minecraft.entity.player.PlayerEntity;

public final class SprintBarRenderer {
    private static final double MIN_SCALE = 0.05;

    private static final double FILL_AT_CROUCH = Anchor.CROUCH.defaultValue / Anchor.SPRINT.defaultValue;
    private static final double FILL_AT_WALK = Anchor.WALK.defaultValue / Anchor.SPRINT.defaultValue;
    private static final double FILL_AT_SPRINT = 1.0;
    private static final double FILL_AT_MAX = Anchor.MAX.defaultValue / Anchor.SPRINT.defaultValue;

    private static float mainBarFill = 0f;
    private static float secondBarFill = 0f;

    private SprintBarRenderer() {}

    public static double relativeVelocity(PlayerEntity player) {
        float yaw = Mc.yaw(player) * ((float) Math.PI / 180F);
        double dx = Mc.x(player) - Mc.prevX(player);
        double dz = Mc.z(player) - Mc.prevZ(player);

        if (J27Mod.objectiveVelocity) {
            double squared = dx * dx + dz * dz;
            if (J27Mod.totalVelocity) {
                double dy = Mc.y(player) - Mc.prevY(player);
                squared += dy * dy;
            }
            return Math.sqrt(squared) * 20.0;
        }

        if (!J27Mod.totalVelocity) {
            double facingX = -Math.sin(yaw);
            double facingZ = Math.cos(yaw);
            return (dx * facingX + dz * facingZ) * 20.0;
        }

        float pitch = Mc.pitch(player) * ((float) Math.PI / 180F);
        double cosPitch = Math.cos(pitch);
        double facingX = -Math.sin(yaw) * cosPitch;
        double facingY = -Math.sin(pitch);
        double facingZ = Math.cos(yaw) * cosPitch;
        double dy = Mc.y(player) - Mc.prevY(player);
        return (dx * facingX + dy * facingY + dz * facingZ) * 20.0;
    }

    public static float movementSpeedScale(PlayerEntity player) {
        if (!J27Mod.relativeToSpeed) return 1.0F;
        return (float) Math.max(Mc.movementScale(player), MIN_SCALE);
    }

    public static double barFill(double blocksPerSecond, double scale, SpeedAnchors.Resolved anchors) {
        boolean forward = blocksPerSecond >= 0.0;
        double magnitude = Math.abs(blocksPerSecond) / Math.max(scale, MIN_SCALE);

        double crouch = anchor(anchors, forward, Anchor.CROUCH);
        double walk = anchor(anchors, forward, Anchor.WALK);
        double sprint = anchor(anchors, forward, Anchor.SPRINT);
        double max = anchor(anchors, forward, Anchor.MAX);

        double fill;
        if (magnitude < crouch) {
            fill = segment(magnitude, 0.0, 0.0, crouch, FILL_AT_CROUCH);
        } else if (magnitude < walk) {
            fill = segment(magnitude, crouch, FILL_AT_CROUCH, walk, FILL_AT_WALK);
        } else if (magnitude < sprint) {
            fill = segment(magnitude, walk, FILL_AT_WALK, sprint, FILL_AT_SPRINT);
        } else {
            fill = segment(magnitude, sprint, FILL_AT_SPRINT, max, FILL_AT_MAX);
        }

        return forward ? fill : -fill;
    }

    private static double anchor(SpeedAnchors.Resolved anchors, boolean forward, Anchor anchor) {
        return forward ? anchors.forward(anchor) : anchors.backward(anchor);
    }

    private static double segment(double value, double fromSpeed, double fromFill, double toSpeed, double toFill) {
        return fromFill + (value - fromSpeed) / (toSpeed - fromSpeed) * (toFill - fromFill);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** 속도/스케일을 갱신하고, 바를 그려야 하면 그림. 바닐라 XP 바 위에 덮어 그리는 방식. */
    public static void render(PlayerEntity player, float partialTick, int guiW, int guiH) {
        double blocksPerSecond = relativeVelocity(player);
        float scale = movementSpeedScale(player);

        J27Mod.speedScale = scale;
        J27Mod.speed = blocksPerSecond;

        if (!J27Mod.showBar) return;
        if (J27Mod.tickCount < J27Mod.hideBarUntilTick) return; // 경험치 획득 직후엔 바닐라 XP 바를 잠깐 보여줌

        Sprites.ensureLoaded();

        float scaled = (float) barFill(blocksPerSecond, scale, J27Mod.anchors.resolved());
        float fraction = clamp(scaled, -1.0F, 1.0F);

        int width = Sprites.WIDTH;
        int height = Sprites.HEIGHT;
        int fill = (int) (Math.abs(fraction) * (width + 1));
        int x = (guiW - 182) / 2;
        int y = guiH - 29;

        int target1 = clamp(fill, 0, width);
        int target2Raw = (int) ((Math.abs(scaled) - 1.0F) / 1.1815624F * 0.75 * width);
        int target2 = clamp(target2Raw, 0, width);

        float alpha = 1.0f;
        if (J27Mod.smoothBar) {
            alpha = clamp(partialTick, 0.0f, 1.0f);
        }
        mainBarFill = mainBarFill + (target1 - mainBarFill) * alpha;
        secondBarFill = secondBarFill + (target2 - secondBarFill) * alpha;

        boolean goingForwards = fraction >= 0f;
        int draw1 = (int) Math.floor(mainBarFill);
        int draw2 = (int) Math.floor(secondBarFill);

        if (!Sprites.ok) { // 텍스처 로드 실패 시 단색 바로 대체
            Gfx.rect(x, y, x + width, y + height, 0xFF1D1226);
            if (draw1 > 0) Gfx.rect(x + 1, y + 1, x + draw1, y + height - 1, goingForwards ? 0xFF9FB000 : 0xFFA3031A);
            if (draw2 > 0) Gfx.rect(x + width - draw2, y + 1, x + width - 1, y + height - 1, goingForwards ? 0xFF00AEF4 : 0xFF2C34D7);
            return;
        }

        Gfx.sprite(Sprites.background, width, height, 0, 0, x, y, width, height);

        if (draw1 > 0) {
            int tex = goingForwards ? Sprites.progress : Sprites.regress;
            Gfx.sprite(tex, width, height, 0, 0, x, y, draw1, height);
        }
        if (draw2 > 0) {
            int tex = goingForwards ? Sprites.progress2 : Sprites.regress2;
            Gfx.sprite(tex, width, height, width - draw2, 0, x + (width - draw2), y, draw2, height);
        }
    }
}
