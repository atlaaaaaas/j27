package dev.j27;

import dev.j27.compat.Mc;
import dev.j27.config.ChartPosition;
import dev.j27.config.J27Config;
import dev.j27.config.SpeedAnchors;
import dev.j27.gui.J27Screen;
import dev.j27.render.SprintBarRenderer;
import dev.j27.render.VelocityChart;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.entity.player.PlayerEntity;
import org.lwjgl.input.Keyboard;

/**
 * j27 - HerosGotMotion (by HerobaneNair, GPL-3.0) 의 Minecraft 1.8.9 / Legacy Fabric 백포트.
 * XP 바 자리에 "내 시선 기준 앞으로 나가는 속도" 를 보여주는 속도계를 그림.
 */
public class J27Mod implements ClientModInitializer {
    public static boolean enabled = true;
    public static boolean smoothBar = true;
    public static boolean showBar = true;
    public static boolean showTexts = false;
    public static boolean showChart = false;
    public static double speed = 0.0;
    public static double speedScale = 1.0;
    public static int textOpacity = 255;
    public static final double DEFAULT_SPEED_OFFSET_X = 0, DEFAULT_SPEED_OFFSET_Y = 0;
    public static double speedOffsetX = DEFAULT_SPEED_OFFSET_X, speedOffsetY = DEFAULT_SPEED_OFFSET_Y;

    public static ChartPosition chartPosition = ChartPosition.DEFAULT;
    public static double chartPaddingX = 0, chartPaddingY = 0;

    public static boolean totalVelocity = false;
    public static boolean objectiveVelocity = false;
    public static boolean relativeToSpeed = true;
    public static final SpeedAnchors anchors = new SpeedAnchors();
    public static int hideTicksAfterXp = 25;

    public static int openKey = Keyboard.KEY_J;
    public static boolean requireRightShift = true;

    // 런타임 상태
    public static int tickCount = 0;
    public static int hideBarUntilTick = 0;
    public static int prevTotalExp = -1;
    private static Object lastWorld;
    private static boolean keyWasDown;

    @Override
    public void onInitializeClient() {
        J27Config.apply(J27Config.load());
    }

    public static void setShowChart(boolean show) {
        if (showChart == show) return;
        showChart = show;
        if (!show) VelocityChart.reset();
    }

    /** MinecraftClient.tick 끝에서 호출 (원본의 END_CLIENT_TICK + JOIN + 경험치 패킷 처리를 대체) */
    public static void onTick() {
        tickCount++;

        Object world = Mc.world();
        if (world != lastWorld) { // 월드 입장/이동 = 원본의 JOIN 이벤트
            lastWorld = world;
            prevTotalExp = -1;
            hideBarUntilTick = 0;
            VelocityChart.reset();
        }

        PlayerEntity player = Mc.player();
        if (player != null && world != null) {
            if (showChart) {
                VelocityChart.push(SprintBarRenderer.relativeVelocity(player), SprintBarRenderer.movementSpeedScale(player));
            }
            int cur = Mc.totalExperience(player);
            if (prevTotalExp >= 0 && cur > prevTotalExp && hideTicksAfterXp > 0) {
                hideBarUntilTick = tickCount + hideTicksAfterXp;
            }
            prevTotalExp = cur;
        }

        // 설정 화면 단축키 (기본: 오른쪽 Shift + J)
        boolean down = Keyboard.isKeyDown(openKey) && (!requireRightShift || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
        if (down && !keyWasDown && Mc.inWorld() && Mc.noScreen()) {
            Mc.open(new J27Screen());
        }
        keyWasDown = down;
    }
}
