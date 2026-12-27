package cn.jstxjf_.rte;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class KeyMappings {
    public static final KeyMapping RAIL_EDIT_KEY = new KeyMapping(
            "key.rte.rail_edit",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "category.rte.keybinding"
    );

    public static final KeyMapping DEBUG_KEY = new KeyMapping(
            "key.rte.debug",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F7,
            "category.rte.keybinding"
    );

    public static final KeyMapping TRAIN_SCREEN = new KeyMapping(
            "key.rte.train_screen",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            "category.rte.keybinding"
    );

    public static final KeyMapping CONFIG_SCREEN = new KeyMapping(
            "key.rte.config_screen",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "category.rte.keybinding"
    );

    public static final KeyMapping REVERSER = new KeyMapping(
            "key.rte.reverser",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "category.rte.keybinding"
    );

    public static final KeyMapping NOTCH_UP = new KeyMapping(
            "key.rte.notch_up",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UP,
            "category.rte.keybinding"
    );

    public static final KeyMapping NOTCH_DOWN = new KeyMapping(
            "key.rte.notch_down",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_DOWN,
            "category.rte.keybinding"
    );

    public static final KeyMapping BRAKE_UP = new KeyMapping(
            "key.rte.brake_up",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_APOSTROPHE,
            "category.rte.keybinding"
    );

    public static final KeyMapping BRAKE_DOWN = new KeyMapping(
            "key.rte.brake_down",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_SEMICOLON,
            "category.rte.keybinding"
    );

    public static final KeyMapping HANDLE_MODE = new KeyMapping(
            "key.rte.handle_mode",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "category.rte.keybinding"
    );

    public static final KeyMapping DOOR_LEFT = new KeyMapping(
            "key.rte.door_left",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_BRACKET,
            "category.rte.keybinding"
    );

    public static final KeyMapping DOOR_RIGHT = new KeyMapping(
            "key.rte.door_right",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_BRACKET,
            "category.rte.keybinding"
    );

    public static final KeyMapping HEADLIGHT = new KeyMapping(
            "key.rte.headlight",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "category.rte.keybinding"
    );

    public static final KeyMapping PANTOGRAPH = new KeyMapping(
            "key.rte.pantograph",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "category.rte.keybinding"
    );

    public static final KeyMapping HORN = new KeyMapping(
            "key.rte.horn",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "category.rte.keybinding"
    );

    public static final KeyMapping BRANCH_LEFT = new KeyMapping(
            "key.rte.branch_left",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT,
            "category.rte.keybinding"
    );

    public static final KeyMapping BRANCH_RIGHT = new KeyMapping(
            "key.rte.branch_right",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT,
            "category.rte.keybinding"
    );

    public static final KeyMapping DRIVER_CONSOLE = new KeyMapping(
            "key.rte.driver_console",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "category.rte.keybinding"
    );

    public static void register() {
    }
}
