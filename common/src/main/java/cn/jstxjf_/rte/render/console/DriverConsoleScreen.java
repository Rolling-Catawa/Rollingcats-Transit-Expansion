package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.physics.DashboardModel;
import cn.jstxjf_.rte.render.DriverDashboard;
import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.List;

import static cn.jstxjf_.rte.render.console.ConsolePainter.*;

public class DriverConsoleScreen extends Screen {

    private static final int VIRTUAL_WIDTH = 364;
    private static final int VIRTUAL_HEIGHT = 132;
    private static final int STAND_X = 232;
    private static final int STAND_WIDTH = 132;
    private static final int STAND_HEIGHT = 112;
    private static final int SLOT_X = 250;
    private static final int SLOT_TOP = 12;
    private static final int SLOT_BOTTOM = 100;
    private static final float KNOB_X = 326;
    private static final float KNOB_Y = 32;
    private static final float KNOB_RADIUS = 13;
    private static final float BRANCH_Y = 82;
    private static final float BRANCH_LEFT_X = 310;
    private static final float BRANCH_RIGHT_X = 342;
    private static final float BUTTON_RADIUS = 8;
    private static final int BAR_Y = 118;

    private float scale = 1;
    private float originX;
    private float originY;
    private boolean draggingLever;

    public DriverConsoleScreen() {
        super(Component.translatable("gui.rte.console.title"));
    }

    @Override
    protected void init() {
        scale = Math.max(0.5F, Math.min(1.6F, Math.min((width - 16F) / VIRTUAL_WIDTH, (height - 24F) / VIRTUAL_HEIGHT)));
        originX = (width - VIRTUAL_WIDTH * scale) / 2;
        originY = height - VIRTUAL_HEIGHT * scale - 8;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (FreeConsistDriving.drivingId() == 0) {
            onClose();
        }
    }

    @Override
    //#if MC>=12000
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    //#else
    public void render(com.mojang.blaze3d.vertex.PoseStack rtePoseStack, int mouseX, int mouseY, float partialTick) {
        final GuiGraphics graphics = new GuiGraphics(rtePoseStack);
    //#endif
        final DriverDashboard.State state = FreeConsistDriving.state(I18n.get("gui.rte.console.hints"));
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        DriverDashboard.draw(graphics, state, 0, 0);
        stand(graphics, state, virtualX(mouseX), virtualY(mouseY));
        bar(graphics, virtualX(mouseX), virtualY(mouseY));
        graphics.pose().popPose();
    }

    private void stand(GuiGraphics graphics, DriverDashboard.State state, float mouseX, float mouseY) {
        panel(graphics, STAND_X, 0, STAND_WIDTH, STAND_HEIGHT, 0xFF3F454D, 0xFF1F2328);
        screw(graphics, STAND_X + 5, 5);
        screw(graphics, STAND_X + STAND_WIDTH - 5, 5);
        screw(graphics, STAND_X + 5, STAND_HEIGHT - 5);
        screw(graphics, STAND_X + STAND_WIDTH - 5, STAND_HEIGHT - 5);

        final List<String> ladder = DashboardModel.notchLadder();
        final int current = DashboardModel.ladderIndex(state.notch());
        graphics.fill(SLOT_X - 1, SLOT_TOP - 4, SLOT_X + 9, SLOT_BOTTOM + 4, 0xFF0A0B0D);
        graphics.fillGradient(SLOT_X, SLOT_TOP - 3, SLOT_X + 8, SLOT_BOTTOM + 3, 0xFF050506, 0xFF1A1C20);
        for (int i = 0; i < ladder.size(); i++) {
            final float notchY = notchY(i, ladder.size());
            final String label = ladder.get(i);
            graphics.fill(SLOT_X + 10, Math.round(notchY), SLOT_X + 14, Math.round(notchY) + 1, 0xFF9AA1AA);
            text(graphics, label, SLOT_X + 16, notchY - 2, 0.55F, i == current ? notchColor(label) : 0xFF8C939C, false);
        }
        final float handleY = notchY(current, ladder.size());
        final boolean hot = draggingLever || overLever(mouseX, mouseY);
        graphics.fill(SLOT_X + 2, Math.round(handleY) - 1, SLOT_X + 6, Math.round(handleY) + 2, 0xFF6B727B);
        graphics.fill(SLOT_X - 11, Math.round(handleY) - 5, SLOT_X + 2, Math.round(handleY) + 5, 0xFF050607);
        graphics.fillGradient(SLOT_X - 10, Math.round(handleY) - 4, SLOT_X + 1, Math.round(handleY) + 4, hot ? 0xFF5B636D : 0xFF41474F, 0xFF15181B);
        graphics.fill(SLOT_X - 10, Math.round(handleY) - 4, SLOT_X + 1, Math.round(handleY) - 3, 0x55FFFFFF);
        text(graphics, I18n.get("gui.rte.console.master_controller"), SLOT_X + 4, STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);

        text(graphics, I18n.get("gui.rte.dashboard.reverser"), KNOB_X, 6, 0.6F, 0xFFB5BCC5, true);
        final String[] names = {"F", "N", "R"};
        final float[] angles = {-45, 0, 45};
        final int active = state.reverser() > 0 ? 0 : state.reverser() == 0 ? 1 : 2;
        for (int i = 0; i < 3; i++) {
            text(graphics, names[i], pointX(KNOB_X, angles[i], KNOB_RADIUS + 6), pointY(KNOB_Y, angles[i], KNOB_RADIUS + 6) - 2.5F, 0.65F,
                i == active ? 0xFFFFD27A : 0xFF8C939C, true);
        }
        disc(graphics, KNOB_X, KNOB_Y, KNOB_RADIUS + 1.5F, 0xFF08090A);
        shadedDisc(graphics, KNOB_X, KNOB_Y, KNOB_RADIUS, distance(mouseX, mouseY, KNOB_X, KNOB_Y) <= KNOB_RADIUS ? 0xFF6A727C : 0xFF555C65, 0xFF1A1D21);
        radial(graphics, KNOB_X, KNOB_Y, angles[active], -KNOB_RADIUS + 3, KNOB_RADIUS - 1, 2.2F, 0xFF101214);
        radial(graphics, KNOB_X, KNOB_Y, angles[active], 2, KNOB_RADIUS - 2, 0.6F, 0xFFFFC04A);

        text(graphics, I18n.get("gui.rte.console.switch"), (BRANCH_LEFT_X + BRANCH_RIGHT_X) / 2, BRANCH_Y - 18, 0.6F, 0xFFB5BCC5, true);
        pushButton(graphics, BRANCH_LEFT_X, BRANCH_Y, "◀", distance(mouseX, mouseY, BRANCH_LEFT_X, BRANCH_Y) <= BUTTON_RADIUS);
        pushButton(graphics, BRANCH_RIGHT_X, BRANCH_Y, "▶", distance(mouseX, mouseY, BRANCH_RIGHT_X, BRANCH_Y) <= BUTTON_RADIUS);
    }

    private static void pushButton(GuiGraphics graphics, float cx, float cy, String label, boolean hot) {
        disc(graphics, cx, cy, BUTTON_RADIUS + 1.5F, 0xFF08090A);
        shadedDisc(graphics, cx, cy, BUTTON_RADIUS, hot ? 0xFFFFE27A : 0xFFE8C34A, 0xFF9C7A10);
        text(graphics, label, cx, cy - 3, 0.75F, 0xFF2A2000, true);
    }

    private void bar(GuiGraphics graphics, float mouseX, float mouseY) {
        button(graphics, 0, I18n.get("gui.rte.console.style", I18n.get(DashboardStyle.current().translationKey())), mouseX, mouseY);
        button(graphics, 1, I18n.get("gui.rte.console.leave"), mouseX, mouseY);
        button(graphics, 2, I18n.get("gui.rte.console.hud_size", I18n.get("gui.rte.console.hud_size." + DashboardStyle.hudSize())), mouseX, mouseY);
        text(graphics, I18n.get("gui.rte.console.close_hint"), 262, BAR_Y + 3.5F, 0.6F, 0xFFC8CDD3, false);
    }

    private static int buttonX(int index) {
        return index == 0 ? 0 : index == 1 ? 118 : 184;
    }

    private static int buttonWidth(int index) {
        return index == 0 ? 112 : index == 1 ? 60 : 72;
    }

    private static void button(GuiGraphics graphics, int index, String label, float mouseX, float mouseY) {
        final int x = buttonX(index);
        final int width = buttonWidth(index);
        final boolean hot = overButton(index, mouseX, mouseY);
        graphics.fill(x, BAR_Y, x + width, BAR_Y + 13, 0xFF0A0B0D);
        graphics.fillGradient(x + 1, BAR_Y + 1, x + width - 1, BAR_Y + 12, hot ? 0xFF5B636D : 0xFF41474F, 0xFF22262B);
        text(graphics, label, x + width / 2F, BAR_Y + 3.5F, 0.65F, 0xFFF2F4F7, true);
    }

    private static boolean overButton(int index, float mouseX, float mouseY) {
        final int x = buttonX(index);
        return mouseX >= x && mouseX <= x + buttonWidth(index) && mouseY >= BAR_Y && mouseY <= BAR_Y + 13;
    }

    private static boolean overLever(float mouseX, float mouseY) {
        return mouseX >= SLOT_X - 14 && mouseX <= SLOT_X + 34 && mouseY >= SLOT_TOP - 8 && mouseY <= SLOT_BOTTOM + 8;
    }

    private static float notchY(int index, int count) {
        return SLOT_TOP + (SLOT_BOTTOM - SLOT_TOP) * index / (float) Math.max(1, count - 1);
    }

    private static int nearestNotch(float mouseY) {
        final int count = DashboardModel.notchLadder().size();
        final float fraction = (mouseY - SLOT_TOP) / (SLOT_BOTTOM - SLOT_TOP);
        final int index = Math.max(0, Math.min(count - 1, Math.round(fraction * (count - 1))));
        return DashboardModel.MAX_POWER - index;
    }

    private static void applyNotch(int notch) {
        if (notch <= cn.jstxjf_.rte.physics.TrainDynamics.EMERGENCY) {
            FreeConsistDriving.setBrake(1, true);
        } else if (notch < 0) {
            FreeConsistDriving.setCombined(notch / (double) cn.jstxjf_.rte.physics.TrainDynamics.MAX_BRAKE_NOTCH);
        } else {
            FreeConsistDriving.setCombined(notch / (double) cn.jstxjf_.rte.physics.TrainDynamics.MAX_POWER_NOTCH);
        }
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    private float virtualX(double mouseX) {
        return (float) ((mouseX - originX) / scale);
    }

    private float virtualY(double mouseY) {
        return (float) ((mouseY - originY) / scale);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        final float x = virtualX(mouseX);
        final float y = virtualY(mouseY);
        if (button == 0) {
            if (overLever(x, y)) {
                draggingLever = true;
                applyNotch(nearestNotch(y));
                return true;
            }
            if (distance(x, y, KNOB_X, KNOB_Y) <= KNOB_RADIUS + 4) {
                FreeConsistDriving.toggleReverser();
                return true;
            }
            if (distance(x, y, BRANCH_LEFT_X, BRANCH_Y) <= BUTTON_RADIUS + 1) {
                FreeConsistDriving.branch(-1);
                return true;
            }
            if (distance(x, y, BRANCH_RIGHT_X, BRANCH_Y) <= BUTTON_RADIUS + 1) {
                FreeConsistDriving.branch(1);
                return true;
            }
            if (overButton(0, x, y)) {
                DashboardStyle.toggle();
                return true;
            }
            if (overButton(2, x, y)) {
                DashboardStyle.cycleHudSize();
                return true;
            }
            if (overButton(1, x, y)) {
                FreeConsistDriving.leave();
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingLever) {
            applyNotch(nearestNotch(virtualY(mouseY)));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingLever = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    //#if MC>=12002
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double amount) {
    //#else
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
    //#endif
        if (amount != 0) {
            FreeConsistDriving.tapPrimary(amount > 0 ? 1 : -1);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeyMappings.NOTCH_UP.matches(keyCode, scanCode)) {
            FreeConsistDriving.tapPrimary(1);
            return true;
        }
        if (KeyMappings.NOTCH_DOWN.matches(keyCode, scanCode)) {
            FreeConsistDriving.tapPrimary(-1);
            return true;
        }
        if (KeyMappings.BRANCH_LEFT.matches(keyCode, scanCode)) {
            FreeConsistDriving.branch(-1);
            return true;
        }
        if (KeyMappings.BRANCH_RIGHT.matches(keyCode, scanCode)) {
            FreeConsistDriving.branch(1);
            return true;
        }
        if (KeyMappings.REVERSER.matches(keyCode, scanCode)) {
            FreeConsistDriving.toggleReverser();
            return true;
        }
        if (KeyMappings.DRIVER_CONSOLE.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
