package xyz.etworks.marshintine;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

public class MarshintineControllerSupport {

    public static boolean enabled = true;
    public static float moveForward = 0f;
    public static float moveStrafe = 0f;
    public static float lookYawDelta = 0f;
    public static float lookPitchDelta = 0f;
    public static boolean jumpPressed = false;
    public static boolean sneakPressed = false;
    public static boolean bumperNext = false;
    public static boolean bumperPrev = false;

    private static boolean prevRb = false;
    private static boolean prevLb = false;
    private static boolean prevY = false;
    public static boolean toggleAtlasRequested = false;
    public static boolean rightTriggerPressed = false;
    public static boolean leftTriggerPressed = false;
    private static boolean prevRt = false;
    private static boolean prevLt = false;
    public static boolean rightTriggerJustPressed = false;
    public static boolean leftTriggerJustPressed = false;

    public static int getConnectedJoystickId() {
        for (int jid = GLFW.GLFW_JOYSTICK_1; jid <= GLFW.GLFW_JOYSTICK_LAST; jid++) {
            if (GLFW.glfwJoystickPresent(jid) && GLFW.glfwJoystickIsGamepad(jid)) return jid;
        }
        return -1;
    }

    public static String getConnectedName() {
        int jid = getConnectedJoystickId();
        if (jid == -1) return "No Gamepad Detected (Plug in Xbox/PlayStation/Steam Controller)";
        String name = GLFW.glfwGetGamepadName(jid);
        return (name != null ? name : "Standard Gamepad") + " (Slot " + jid + ")";
    }

    public static void pollGamepad(float dt) {
        moveForward = 0f; moveStrafe = 0f;
        lookYawDelta = 0f; lookPitchDelta = 0f;
        jumpPressed = false; sneakPressed = false;
        bumperNext = false; bumperPrev = false;
        toggleAtlasRequested = false; rightTriggerJustPressed = false; leftTriggerJustPressed = false;

        if (!enabled) return;
        int jid = getConnectedJoystickId();
        if (jid == -1) return;

        try (GLFWGamepadState state = GLFWGamepadState.malloc()) {
            if (!GLFW.glfwGetGamepadState(jid, state)) return;

            float lx = applyDeadzone(state.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X));
            float ly = applyDeadzone(state.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y));
            float rx = applyDeadzone(state.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X));
            float ry = applyDeadzone(state.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y));

            moveStrafe = lx;
            moveForward = -ly;
            lookYawDelta = rx * 145.0f * dt;
            lookPitchDelta = ry * 115.0f * dt;

            jumpPressed = state.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) == GLFW.GLFW_PRESS;
            sneakPressed = state.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B) == GLFW.GLFW_PRESS;

            boolean rb = state.buttons(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) == GLFW.GLFW_PRESS;
            boolean lb = state.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) == GLFW.GLFW_PRESS;
            boolean yBtn = state.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y) == GLFW.GLFW_PRESS;

            if (rb && !prevRb) bumperNext = true;
            if (lb && !prevLb) bumperPrev = true;
            if (yBtn && !prevY) toggleAtlasRequested = true;

            prevRb = rb;
            prevLb = lb;
            prevY = yBtn;
            rightTriggerPressed = state.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) > 0.35f;
            leftTriggerPressed = state.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) > 0.35f;
            if (rightTriggerPressed && !prevRt) rightTriggerJustPressed = true;
            if (leftTriggerPressed && !prevLt) leftTriggerJustPressed = true;
            prevRt = rightTriggerPressed; prevLt = leftTriggerPressed;
        }
    }

    private static float applyDeadzone(float v) {
        float dz = 0.16f;
        if (Math.abs(v) < dz) return 0f;
        return (v - Math.signum(v) * dz) / (1.0f - dz);
    }
}