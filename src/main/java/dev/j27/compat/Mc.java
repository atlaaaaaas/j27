package dev.j27.compat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Minecraft/Yarn 이름이 닿는 곳을 최대한 이 파일 하나에 모아둠 (k27 방식).
 * 매핑 이름이 달라서 빌드가 깨지면 여기부터 고치면 됨.
 */
public final class Mc {
    private Mc() {}

    public static MinecraftClient get() { return MinecraftClient.getInstance(); }

    public static TextRenderer font() { return get().textRenderer; }

    private static java.lang.reflect.Method openMethod;

    /** 화면 열기. 메서드 이름 대신 "Screen 하나를 받는 void 메서드"를 찾아 호출 (매핑 이름과 무관하게 동작) */
    public static void open(Screen s) {
        try {
            if (openMethod == null) {
                for (java.lang.reflect.Method m : MinecraftClient.class.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 1 && p[0] == Screen.class && m.getReturnType() == void.class) {
                        if (openMethod == null || m.getName().equals("setScreen")) openMethod = m;
                    }
                }
                if (openMethod != null) openMethod.setAccessible(true);
            }
            if (openMethod != null) openMethod.invoke(get(), s);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean inWorld() { return get().world != null && get().player != null; }

    public static boolean noScreen() { return get().currentScreen == null; }

    public static boolean hudHidden() { return get().options.hudHidden; }

    public static PlayerEntity player() { return get().player; }

    public static Object world() { return get().world; }

    // ------------------------------------------------------------------ 움직임
    // 아래 필드들(x/y/z/prevX/prevY/prevZ/yaw/pitch)은 1.8.9 Legacy Yarn 의 public 필드.

    public static double x(PlayerEntity p) { return p.x; }
    public static double y(PlayerEntity p) { return p.y; }
    public static double z(PlayerEntity p) { return p.z; }
    public static double prevX(PlayerEntity p) { return p.prevX; }
    public static double prevY(PlayerEntity p) { return p.prevY; }
    public static double prevZ(PlayerEntity p) { return p.prevZ; }
    public static float yaw(PlayerEntity p) { return p.yaw; }
    public static float pitch(PlayerEntity p) { return p.pitch; }

    public static int totalExperience(PlayerEntity p) { return p.totalExperience; }

    /**
     * 이동 속도 스케일 (포션 등으로 늘어난 속도를 보정). 원본의 movementSpeedScale 에 해당.
     * 1.8.9 에서는 달리기 보정이 속성 모디파이어(+30%)라서 상수 1.3 으로 나눠서 제거함.
     */
    public static double movementScale(PlayerEntity p) {
        EntityAttributeInstance inst = null;
        try {
            // Legacy/Ornithe mappings use different names for the attribute lookup
            // method (for example getAttribute / getEntityAttribute). Resolve it
            // by signature so this compatibility layer compiles across mappings.
            for (java.lang.reflect.Method method : LivingEntity.class.getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 1
                        && params[0].isInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED)
                        && EntityAttributeInstance.class.isAssignableFrom(method.getReturnType())) {
                    method.setAccessible(true);
                    Object result = method.invoke(p, EntityAttributes.GENERIC_MOVEMENT_SPEED);
                    if (result instanceof EntityAttributeInstance) {
                        inst = (EntityAttributeInstance) result;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
            // Keep the HUD usable if a platform exposes no compatible lookup.
        }
        if (inst == null) return 1.0;
        double base = inst.getBaseValue();
        if (base <= 0.0) return 1.0;
        double value = inst.getValue();
        if (p.isSprinting()) value /= 1.3;
        return value / base;
    }
}
