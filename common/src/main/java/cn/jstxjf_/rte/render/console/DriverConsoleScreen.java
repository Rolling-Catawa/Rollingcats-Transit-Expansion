package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.render.DriverDashboard;
import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;


import static cn.jstxjf_.rte.render.console.ConsolePainter.*;

public class DriverConsoleScreen extends Screen {

    private static final int VIRTUAL_WIDTH = 364;
    private static final int VIRTUAL_HEIGHT = 132;
    private static final int STAND_X = 232;
    private static final int STAND_WIDTH = 132;
    private static final int STAND_HEIGHT = 112;
    private static final int SLOT_X = 250;
    private static final int SLOT_TOP = 12;
    private static final int SLOT_BOTTOM = 92;
    private static final int SLOT_GAP = 30;
    private static final int EMERGENCY_DROP = 8;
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
    private int draggingSlot = -1;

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
        DriverDashboard.draw(graphics, state, 0, 0, 224, 112, scale);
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

        final HandleState handle = FreeConsistDriving.handle();
        if (handle.expert()) {
            slot(graphics, 0, 1 - handle.power(), false, new String[]{"P", "0"}, 0xFF5BC77A, mouseX, mouseY);
            slot(graphics, 1, handle.brake(), handle.emergency(), new String[]{"0", "B"}, 0xFFF0A040, mouseX, mouseY);
            text(graphics, I18n.get("gui.rte.tsw.power"), slotX(0) + 4, STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
            text(graphics, I18n.get("gui.rte.tsw.brake"), slotX(1) + 4, STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
        } else {
            slot(graphics, 0, (1 - handle.combined()) / 2, handle.emergency(), new String[]{"P", "0", "B"}, handle.combined() >= 0 ? 0xFF5BC77A : 0xFFF0A040,
                mouseX, mouseY);
            text(graphics, I18n.get("gui.rte.console.master_controller"), SLOT_X + 4, STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
        }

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

    private static int slotX(int index) {
        return index == 0 ? SLOT_X : SLOT_X + SLOT_GAP;
    }

    private static int slotCount() {
        return FreeConsistDriving.handle().expert() ? 2 : 1;
    }

    private static boolean overSlot(int index, float mouseX, float mouseY) {
        final int x = slotX(index);
        return mouseX >= x - 12 && mouseX <= x + 20 && mouseY >= SLOT_TOP - 8 && mouseY <= SLOT_BOTTOM + EMERGENCY_DROP + 6;
    }

    private static float slotY(double fraction) {
        return SLOT_TOP + (float) ((SLOT_BOTTOM - SLOT_TOP) * Math.max(0, Math.min(1, fraction)));
    }

    private static void applySlot(int index, float mouseY) {
        final boolean emergency = mouseY > SLOT_BOTTOM + EMERGENCY_DROP / 2F;
        final double fraction = Math.max(0, Math.min(1, (mouseY - SLOT_TOP) / (double) (SLOT_BOTTOM - SLOT_TOP)));
        if (!FreeConsistDriving.handle().expert()) {
            if (emergency) {
                FreeConsistDriving.setBrake(1, true);
            } else {
                FreeConsistDriving.setCombined(1 - 2 * fraction);
            }
        } else if (index == 0) {
            FreeConsistDriving.setPower(1 - fraction);
        } else {
            FreeConsistDriving.setBrake(emergency ? 1 : fraction, emergency);
        }
    }

    private void slot(GuiGraphics graphics, int index, double fraction, boolean emergency, String[] labels, int color, float mouseX, float mouseY) {
        final int x = slotX(index);
        graphics.fill(x - 1, SLOT_TOP - 4, x + 9, SLOT_BOTTOM + EMERGENCY_DROP + 4, 0xFF0A0B0D);
        graphics.fillGradient(x, SLOT_TOP - 3, x + 8, SLOT_BOTTOM + 3, 0xFF050506, 0xFF1A1C20);
        graphics.fill(x, SLOT_BOTTOM + EMERGENCY_DROP - 3, x + 8, SLOT_BOTTOM + EMERGENCY_DROP + 3, 0xFF3A1212);
        for (int i = 0; i < labels.length; i++) {
            final float y = slotY(i / (double) Math.max(1, labels.length - 1));
            graphics.fill(x + 10, Math.round(y), x + 14, Math.round(y) + 1, 0xFF9AA1AA);
            text(graphics, labels[i], x + 16, y - 2, 0.55F, 0xFF8C939C, false);
        }
        text(graphics, "EB", x + 16, SLOT_BOTTOM + EMERGENCY_DROP - 2, 0.55F, emergency ? 0xFFE04848 : 0xFF8C939C, false);
        final float handleY = emergency ? SLOT_BOTTOM + EMERGENCY_DROP : slotY(fraction);
        final boolean hot = draggingSlot == index || overSlot(index, mouseX, mouseY);
        graphics.fill(x + 2, Math.round(handleY) - 1, x + 6, Math.round(handleY) + 2, emergency ? 0xFFE04848 : color);
        graphics.fill(x - 11, Math.round(handleY) - 5, x + 2, Math.round(handleY) + 5, 0xFF050607);
        graphics.fillGradient(x - 10, Math.round(handleY) - 4, x + 1, Math.round(handleY) + 4, hot ? 0xFF5B636D : 0xFF41474F, 0xFF15181B);
        graphics.fill(x - 10, Math.round(handleY) - 4, x + 1, Math.round(handleY) - 3, 0x55FFFFFF);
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
            for (int i = 0; i < slotCount(); i++) {
                if (overSlot(i, x, y)) {
                    draggingSlot = i;
                    applySlot(i, y);
                    return true;
                }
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
        if (draggingSlot >= 0) {
            applySlot(draggingSlot, virtualY(mouseY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlot = -1;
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
        if (KeyMappings.BRAKE_UP.matches(keyCode, scanCode)) {
            FreeConsistDriving.tapBrake(1);
            return true;
        }
        if (KeyMappings.BRAKE_DOWN.matches(keyCode, scanCode)) {
            FreeConsistDriving.tapBrake(-1);
            return true;
        }
        if (KeyMappings.HANDLE_MODE.matches(keyCode, scanCode)) {
            FreeConsistDriving.toggleHandleMode();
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
