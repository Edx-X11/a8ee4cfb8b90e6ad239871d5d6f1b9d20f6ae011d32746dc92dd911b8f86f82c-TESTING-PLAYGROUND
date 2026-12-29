package xyz.etworks.marshintine;

import org.lwjgl.glfw.GLFW;

public class MarshintineMovementFeel {

    public static boolean isSprinting = false;
    public static float coyoteTimer = 0f;
    public static float jumpBufferTimer = 0f;
    public static float sneakEyeOffset = 0f;
    public static float walkBobPhase = 0f;
    public static float walkBobAmp = 0f;

    public static void tick(long window, float dt, boolean onGround, boolean movingHorizontal, boolean sneaking) {
        if (window == 0L) return;

        // p5: Sprint state (Left Ctrl + moving forward, not sneaking)
        boolean ctrlDown = GameOptions.isDown(window, GameOptions.Key.SPRINT);
        boolean wDown = GameOptions.isDown(window, GameOptions.Key.FORWARD);
        isSprinting = ctrlDown && wDown && !sneaking;

        float targetFov = MarshintineLuantiPolishEngine.baseFov + (isSprinting ? 9.0f : 0.0f);
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_Z) == GLFW.GLFW_PRESS) {
            targetFov = MarshintineLuantiPolishEngine.zoomFov;
        }
        MarshintineLuantiPolishEngine.currentFov += (targetFov - MarshintineLuantiPolishEngine.currentFov) * Math.min(1.0f, dt * 12.0f);

        // p6: Coyote-time (0.12s grace after leaving ledge) & jump input buffer (0.10s)
        if (onGround) coyoteTimer = 0.12f;
        else coyoteTimer = Math.max(0f, coyoteTimer - dt);

        if (GameOptions.isDown(window, GameOptions.Key.JUMP)) jumpBufferTimer = 0.10f;
        else jumpBufferTimer = Math.max(0f, jumpBufferTimer - dt);

        // p8: Smooth sneak eye-height interpolation & view-bobbing phase
        float targetSneak = sneaking ? -0.28f : 0.0f;
        sneakEyeOffset += (targetSneak - sneakEyeOffset) * Math.min(1.0f, dt * 16.0f);

        if (onGround && movingHorizontal) {
            walkBobPhase += dt * (isSprinting ? 13.5f : 10.0f);
            walkBobAmp += (1.0f - walkBobAmp) * Math.min(1.0f, dt * 10.0f);
        } else {
            walkBobAmp *= Math.max(0f, 1.0f - dt * 10.0f);
        }
    }

    public static float getSpeedMultiplier() {
        return isSprinting ? 1.38f : 1.0f;
    }

    public static float getCameraYOffset() {
        return sneakEyeOffset;   /* v0.1.204: the step bob is MarshintineAtmosphere.bob's alone (this one doubled it and made walking bouncy) */
    }
}