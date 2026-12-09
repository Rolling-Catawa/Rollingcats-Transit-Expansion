package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.consist.PartRules;
import cn.jstxjf_.rte.consist.VehicleParts;
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.render.DriverDashboard;
import cn.jstxjf_.rte.render.FreeConsistDriving;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static cn.jstxjf_.rte.render.console.ConsolePainter.*;

public class DriverConsoleScreen extends Screen {

    private static final int VIRTUAL_WIDTH = 364;
    private static final int VIRTUAL_HEIGHT = 190;
    private static final int BOARD_HEIGHT = 50;
    private static final int MAIN_Y = 56;
    private static final int STAND_X = 232;
    private static final int STAND_WIDTH = 132;
    private static final int STAND_HEIGHT = 112;
    private static final int SLOT_X = 250;
    private static final int SLOT_TOP = MAIN_Y + 12;
    private static final int SLOT_BOTTOM = MAIN_Y + 92;
    private static final int SLOT_GAP = 30;
    private static final int EMERGENCY_DROP = 8;
    private static final float KNOB_X = 326;
    private static final float KNOB_Y = MAIN_Y + 32;
    private static final float KNOB_RADIUS = 13;
    private static final float BRANCH_Y = MAIN_Y + 82;
    private static final float BRANCH_LEFT_X = 310;
    private static final float BRANCH_RIGHT_X = 342;
    private static final float BUTTON_RADIUS = 8;
    private static final int BAR_Y = 174;
    private static final int MAX_VISIBLE_CARS = 11;
    private static final int MAX_VISIBLE_PARTS = 5;

    private static int selectedCar = -1;
    private static int carPage;
    private static int partPage;

    private float scale = 1;
    private float originX;
    private float originY;
    private int draggingSlot = -1;
    private VehicleParts.Spec draggingValueSpec;
    private int draggingValueX;
    private int draggingValueWidth;
    private long lastTriggerMillis;
    private String lastTriggerName = "";

    public DriverConsoleScreen() {
        super(Component.translatable("gui.rte.console.title"));
    }

    @Override
    protected void init() {
        scale = Math.max(0.5F, Math.min(1.55F, Math.min((width - 16F) / VIRTUAL_WIDTH, (height - 20F) / VIRTUAL_HEIGHT)));
        originX = (width - VIRTUAL_WIDTH * scale) / 2;
        originY = height - VIRTUAL_HEIGHT * scale - 6;
        final int cars = FreeConsistDriving.carCount();
        if (selectedCar >= cars) {
            selectedCar = -1;
        }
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
    //$$ public void render(com.mojang.blaze3d.vertex.PoseStack rtePoseStack, int mouseX, int mouseY, float partialTick) {
        //$$ final GuiGraphics graphics = new GuiGraphics(rtePoseStack);
    //#endif
        final DriverDashboard.State state = FreeConsistDriving.state(I18n.get("gui.rte.console.hints"));
        final float vx = virtualX(mouseX);
        final float vy = virtualY(mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        switchboard(graphics, state, vx, vy);
        graphics.pose().pushPose();
        graphics.pose().translate(0, MAIN_Y, 0);
        DriverDashboard.draw(graphics, state, 0, 0, 224, 112, scale);
        graphics.pose().popPose();
        stand(graphics, state, vx, vy);
        bar(graphics, vx, vy);
        graphics.pose().popPose();
    }

    private void switchboard(GuiGraphics graphics, DriverDashboard.State state, float mouseX, float mouseY) {
        panel(graphics, 0, 0, VIRTUAL_WIDTH, BOARD_HEIGHT, 0xFF3F454D, 0xFF1F2328);
        screw(graphics, 5, 5);
        screw(graphics, VIRTUAL_WIDTH - 5, 5);
        screw(graphics, 5, BOARD_HEIGHT - 5);
        screw(graphics, VIRTUAL_WIDTH - 5, BOARD_HEIGHT - 5);

        final DriverDashboard.Extras extras = state.extras();
        final int cars = extras == null ? FreeConsistDriving.carCount() : extras.cars();
        if (selectedCar >= cars) {
            selectedCar = -1;
        }

        text(graphics, I18n.get("gui.rte.console.target_car"), 12, 8.5F, 0.58F, 0xFFB5BCC5, false);
        carTab(graphics, 44, 5, 32, 15, I18n.get("gui.rte.console.all_cars"), selectedCar < 0, false, false, mouseX, mouseY);

        final int pages = Math.max(1, (cars + MAX_VISIBLE_CARS - 1) / MAX_VISIBLE_CARS);
        carPage = Math.max(0, Math.min(pages - 1, carPage));
        final int startCar = carPage * MAX_VISIBLE_CARS;
        final int endCar = Math.min(cars, startCar + MAX_VISIBLE_CARS);
        int cx = 80;
        if (pages > 1) {
            miniArrow(graphics, cx, 5, 12, 15, "‹", carPage > 0, mouseX, mouseY);
            cx += 14;
        }
        for (int i = startCar; i < endCar; i++) {
            final boolean doorOpen = extras != null && i < extras.doorLeft().length && (extras.doorLeft()[i] || extras.doorRight()[i]);
            final boolean pantoUp = extras != null && i < extras.pantograph().length && extras.pantograph()[i];
            carTab(graphics, cx, 5, 21, 15, Integer.toString(i + 1), selectedCar == i, doorOpen, pantoUp, mouseX, mouseY);
            cx += 23;
        }
        if (pages > 1) {
            miniArrow(graphics, cx, 5, 12, 15, "›", carPage + 1 < pages, mouseX, mouseY);
        }

        graphics.fill(10, 22, VIRTUAL_WIDTH - 10, 23, 0x55000000);

        final List<VehicleParts.Spec> controls = FreeConsistDriving.partControls(selectedCar);
        final int partPages = Math.max(1, (controls.size() + MAX_VISIBLE_PARTS - 1) / MAX_VISIBLE_PARTS);
        partPage = Math.max(0, Math.min(partPages - 1, partPage));
        final int pStart = partPage * MAX_VISIBLE_PARTS;
        final int pEnd = Math.min(controls.size(), pStart + MAX_VISIBLE_PARTS);
        final boolean paged = partPages > 1;
        final int areaX = paged ? 26 : 12;
        final int areaWidth = paged ? VIRTUAL_WIDTH - 52 : VIRTUAL_WIDTH - 24;
        if (paged) {
            miniArrow(graphics, 10, 26, 13, 19, "‹", partPage > 0, mouseX, mouseY);
            miniArrow(graphics, VIRTUAL_WIDTH - 23, 26, 13, 19, "›", partPage + 1 < partPages, mouseX, mouseY);
        }
        final int shown = Math.max(1, pEnd - pStart);
        final int gap = 4;
        final int cellW = (areaWidth - gap * (shown - 1)) / shown;
        for (int idx = 0; idx < shown && pStart + idx < pEnd; idx++) {
            final VehicleParts.Spec spec = controls.get(pStart + idx);
            final int bx = areaX + idx * (cellW + gap);
            partSwitch(graphics, bx, 26, cellW, 19, spec, mouseX, mouseY);
        }
    }

    private static void carTab(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean selected, boolean doorOpen, boolean pantoUp, float mouseX, float mouseY) {
        final boolean hot = inside(mouseX, mouseY, x, y, w, h);
        graphics.fill(x, y, x + w, y + h, selected ? 0xFFE8B038 : 0xFF0A0B0D);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
            selected ? 0xFF524424 : (hot ? 0xFF555D67 : 0xFF363B42),
            selected ? 0xFF2B2414 : 0xFF1B1E22);
        final int strip = doorOpen ? 0xFF3DDC84 : (pantoUp ? 0xFF4FC3F7 : 0xFF2B3037);
        graphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, strip);
        text(graphics, label, x + w / 2F, y + 3, 0.62F, selected ? 0xFFFFE29A : 0xFFE6EAF0, true);
    }

    private static void miniArrow(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean enabled, float mouseX, float mouseY) {
        final boolean hot = enabled && inside(mouseX, mouseY, x, y, w, h);
        graphics.fill(x, y, x + w, y + h, 0xFF0A0B0D);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, hot ? 0xFF5B636D : 0xFF353A42, 0xFF1B1E22);
        text(graphics, label, x + w / 2F, y + (h - 6) / 2F, 0.7F, enabled ? 0xFFE6EAF0 : 0xFF5C636C, true);
    }

    private void partSwitch(GuiGraphics graphics, int x, int y, int w, int h, VehicleParts.Spec spec, float mouseX, float mouseY) {
        final boolean hot = inside(mouseX, mouseY, x, y, w, h);
        final double val = FreeConsistDriving.partValue(selectedCar, spec);
        final boolean lit = switch (spec.kind()) {
            case TOGGLE -> val >= 0.5;
            case STEPS -> Math.round(val) > 0;
            case VALUE -> val > 0.01;
            case TRIGGER -> spec.name().equals(lastTriggerName) && System.currentTimeMillis() - lastTriggerMillis < 220;
        };
        graphics.fill(x, y, x + w, y + h, 0xFF090A0C);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
            hot ? 0xFF545C66 : (lit ? 0xFF3E4650 : 0xFF32373F),
            lit ? 0xFF1F252B : 0xFF181B1F);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x30FFFFFF);

        final int lampColor = partLampColor(spec.name(), spec.kind());
        lamp(graphics, x + 7.5F, y + h / 2F, 2.6F, lampColor, lit);

        final String title = partTitle(spec);
        if (spec.kind() == VehicleParts.Kind.VALUE) {
            final int barX = x + 14;
            final int barW = Math.max(12, w - 18);
            final int fillW = (int) Math.round(barW * Math.max(0, Math.min(1, val)));
            text(graphics, title + " " + Math.round(val * 100) + "%", x + 14 + barW / 2F, y + 3, 0.56F, 0xFFF2F4F7, true);
            graphics.fill(barX, y + h - 6, barX + barW, y + h - 2, 0xFF0E1013);
            if (fillW > 0) {
                graphics.fill(barX, y + h - 6, barX + fillW, y + h - 2, lampColor);
            }
        } else if (spec.kind() == VehicleParts.Kind.STEPS) {
            final String stepText = title + " " + Math.round(val) + "/" + (spec.steps() - 1);
            text(graphics, stepText, x + 13 + (w - 15) / 2F, y + 6, 0.58F, lit ? 0xFFFFE599 : 0xFFD8DEE6, true);
        } else {
            text(graphics, title, x + 13 + (w - 15) / 2F, y + 6, 0.60F, lit ? 0xFFF8FAFC : 0xFFCFD6DF, true);
        }
    }

    private static int partLampColor(String name, VehicleParts.Kind kind) {
        return switch (name) {
            case PartRules.DOOR_LEFT, PartRules.DOOR_RIGHT -> 0xFF3DDC84;
            case PartRules.HEADLIGHT -> 0xFFFFE599;
            case PartRules.PANTOGRAPH -> 0xFF4FC3F7;
            case PartRules.HORN -> 0xFFFFB74D;
            default -> kind == VehicleParts.Kind.TRIGGER ? 0xFFFFB74D : 0xFF5BC77A;
        };
    }

    private static String partTitle(VehicleParts.Spec spec) {
        if (spec.label() != null && !spec.label().isEmpty()) {
            return spec.label();
        }
        return switch (spec.name()) {
            case PartRules.DOOR_LEFT -> I18n.get("gui.rte.console.part.door_left");
            case PartRules.DOOR_RIGHT -> I18n.get("gui.rte.console.part.door_right");
            case PartRules.HEADLIGHT -> I18n.get("gui.rte.console.part.headlight");
            case PartRules.PANTOGRAPH -> I18n.get("gui.rte.console.part.pantograph");
            case PartRules.HORN -> I18n.get("gui.rte.console.part.horn");
            default -> {
                final String key = "gui.rte.part." + spec.name();
                yield I18n.exists(key) ? I18n.get(key) : spec.name();
            }
        };
    }

    private void stand(GuiGraphics graphics, DriverDashboard.State state, float mouseX, float mouseY) {
        panel(graphics, STAND_X, MAIN_Y, STAND_WIDTH, STAND_HEIGHT, 0xFF3F454D, 0xFF1F2328);
        screw(graphics, STAND_X + 5, MAIN_Y + 5);
        screw(graphics, STAND_X + STAND_WIDTH - 5, MAIN_Y + 5);
        screw(graphics, STAND_X + 5, MAIN_Y + STAND_HEIGHT - 5);
        screw(graphics, STAND_X + STAND_WIDTH - 5, MAIN_Y + STAND_HEIGHT - 5);

        final HandleState handle = FreeConsistDriving.handle();
        if (handle.expert()) {
            slot(graphics, 0, 1 - handle.power(), false, new String[]{"P", "0"}, 0xFF5BC77A, mouseX, mouseY);
            slot(graphics, 1, handle.brake(), handle.emergency(), new String[]{"0", "B"}, 0xFFF0A040, mouseX, mouseY);
            text(graphics, I18n.get("gui.rte.tsw.power"), slotX(0) + 4, MAIN_Y + STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
            text(graphics, I18n.get("gui.rte.tsw.brake"), slotX(1) + 4, MAIN_Y + STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
        } else {
            slot(graphics, 0, (1 - handle.combined()) / 2, handle.emergency(), new String[]{"P", "0", "B"}, handle.combined() >= 0 ? 0xFF5BC77A : 0xFFF0A040,
                mouseX, mouseY);
            text(graphics, I18n.get("gui.rte.console.master_controller"), SLOT_X + 4, MAIN_Y + STAND_HEIGHT - 9, 0.55F, 0xFFB5BCC5, true);
        }

        text(graphics, I18n.get("gui.rte.dashboard.reverser"), KNOB_X, MAIN_Y + 6, 0.6F, 0xFFB5BCC5, true);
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

    private static boolean inside(float mx, float my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static int slotX(int index) {
        return index == 0 ? SLOT_X : SLOT_X + SLOT_GAP;
    }

    private static int slotCount() {
        return FreeConsistDriving.handle().expert() ? 2 : 1;
    }

    private static boolean overSlot(int index, float mouseX, float mouseY) {
        final int x = slotX(index);
        return mouseX >= x - 12 && mouseX < x + SLOT_GAP - 12 && mouseY >= SLOT_TOP - 8 && mouseY <= SLOT_BOTTOM + EMERGENCY_DROP + 6;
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

    private boolean clickSwitchboard(float x, float y, int button) {
        if (y < 0 || y > BOARD_HEIGHT || x < 0 || x > VIRTUAL_WIDTH) {
            return false;
        }
        final int cars = FreeConsistDriving.carCount();
        if (button == 0 && inside(x, y, 44, 5, 32, 15)) {
            selectedCar = -1;
            return true;
        }
        final int pages = Math.max(1, (cars + MAX_VISIBLE_CARS - 1) / MAX_VISIBLE_CARS);
        final int startCar = carPage * MAX_VISIBLE_CARS;
        final int endCar = Math.min(cars, startCar + MAX_VISIBLE_CARS);
        int cx = 80;
        if (pages > 1) {
            if (button == 0 && carPage > 0 && inside(x, y, cx, 5, 12, 15)) {
                carPage--;
                return true;
            }
            cx += 14;
        }
        for (int i = startCar; i < endCar; i++) {
            if (button == 0 && inside(x, y, cx, 5, 21, 15)) {
                selectedCar = i;
                return true;
            }
            cx += 23;
        }
        if (pages > 1 && button == 0 && carPage + 1 < pages && inside(x, y, cx, 5, 12, 15)) {
            carPage++;
            return true;
        }

        final List<VehicleParts.Spec> controls = FreeConsistDriving.partControls(selectedCar);
        final int partPages = Math.max(1, (controls.size() + MAX_VISIBLE_PARTS - 1) / MAX_VISIBLE_PARTS);
        final int pStart = partPage * MAX_VISIBLE_PARTS;
        final int pEnd = Math.min(controls.size(), pStart + MAX_VISIBLE_PARTS);
        final boolean paged = partPages > 1;
        if (paged && button == 0) {
            if (partPage > 0 && inside(x, y, 10, 26, 13, 19)) {
                partPage--;
                return true;
            }
            if (partPage + 1 < partPages && inside(x, y, VIRTUAL_WIDTH - 23, 26, 13, 19)) {
                partPage++;
                return true;
            }
        }
        final int areaX = paged ? 26 : 12;
        final int areaWidth = paged ? VIRTUAL_WIDTH - 52 : VIRTUAL_WIDTH - 24;
        final int shown = Math.max(1, pEnd - pStart);
        final int gap = 4;
        final int cellW = (areaWidth - gap * (shown - 1)) / shown;
        for (int idx = 0; idx < shown && pStart + idx < pEnd; idx++) {
            final int bx = areaX + idx * (cellW + gap);
            if (inside(x, y, bx, 26, cellW, 19)) {
                final VehicleParts.Spec spec = controls.get(pStart + idx);
                if (spec.kind() == VehicleParts.Kind.VALUE && button == 0) {
                    draggingValueSpec = spec;
                    draggingValueX = bx + 14;
                    draggingValueWidth = Math.max(12, cellW - 18);
                    FreeConsistDriving.setPartValue(selectedCar, spec, (x - draggingValueX) / (double) draggingValueWidth);
                    return true;
                }
                if (button == 0 || button == 1) {
                    if (spec.kind() == VehicleParts.Kind.TRIGGER) {
                        lastTriggerName = spec.name();
                        lastTriggerMillis = System.currentTimeMillis();
                    }
                    FreeConsistDriving.actuatePart(selectedCar, spec, button == 0 ? 1 : -1);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        final float x = virtualX(mouseX);
        final float y = virtualY(mouseY);
        if (clickSwitchboard(x, y, button)) {
            return true;
        }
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
        if (draggingValueSpec != null && draggingValueWidth > 0) {
            FreeConsistDriving.setPartValue(selectedCar, draggingValueSpec, (virtualX(mouseX) - draggingValueX) / (double) draggingValueWidth);
            return true;
        }
        if (draggingSlot >= 0) {
            applySlot(draggingSlot, virtualY(mouseY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlot = -1;
        draggingValueSpec = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    //#if MC>=12002
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double amount) {
    //#else
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
    //#endif
        if (amount == 0) {
            return false;
        }
        final float x = virtualX(mouseX);
        final float y = virtualY(mouseY);
        if (y >= 24 && y <= BOARD_HEIGHT && x >= 0 && x <= VIRTUAL_WIDTH) {
            final List<VehicleParts.Spec> controls = FreeConsistDriving.partControls(selectedCar);
            final int partPages = Math.max(1, (controls.size() + MAX_VISIBLE_PARTS - 1) / MAX_VISIBLE_PARTS);
            final int pStart = partPage * MAX_VISIBLE_PARTS;
            final int pEnd = Math.min(controls.size(), pStart + MAX_VISIBLE_PARTS);
            final boolean paged = partPages > 1;
            final int areaX = paged ? 26 : 12;
            final int areaWidth = paged ? VIRTUAL_WIDTH - 52 : VIRTUAL_WIDTH - 24;
            final int shown = Math.max(1, pEnd - pStart);
            final int gap = 4;
            final int cellW = (areaWidth - gap * (shown - 1)) / shown;
            for (int idx = 0; idx < shown && pStart + idx < pEnd; idx++) {
                final int bx = areaX + idx * (cellW + gap);
                if (inside(x, y, bx, 26, cellW, 19)) {
                    final VehicleParts.Spec spec = controls.get(pStart + idx);
                    if (spec.kind() == VehicleParts.Kind.VALUE) {
                        final double curr = FreeConsistDriving.partValue(selectedCar, spec);
                        FreeConsistDriving.setPartValue(selectedCar, spec, curr + (amount > 0 ? 0.05 : -0.05));
                    } else if (spec.kind() != VehicleParts.Kind.TRIGGER) {
                        FreeConsistDriving.actuatePart(selectedCar, spec, amount > 0 ? 1 : -1);
                    }
                    return true;
                }
            }
        }
        FreeConsistDriving.tapPrimary(amount > 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_0 || keyCode == GLFW.GLFW_KEY_GRAVE_ACCENT) {
            selectedCar = -1;
            return true;
        }
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            final int idx = keyCode - GLFW.GLFW_KEY_1;
            if (idx < FreeConsistDriving.carCount()) {
                selectedCar = idx;
                carPage = idx / MAX_VISIBLE_CARS;
                return true;
            }
        }
        if (KeyMappings.DOOR_LEFT.matches(keyCode, scanCode)) {
            FreeConsistDriving.actuateNamedPart(selectedCar, PartRules.DOOR_LEFT, 1);
            return true;
        }
        if (KeyMappings.DOOR_RIGHT.matches(keyCode, scanCode)) {
            FreeConsistDriving.actuateNamedPart(selectedCar, PartRules.DOOR_RIGHT, 1);
            return true;
        }
        if (KeyMappings.HEADLIGHT.matches(keyCode, scanCode)) {
            FreeConsistDriving.actuateNamedPart(selectedCar, PartRules.HEADLIGHT, 1);
            return true;
        }
        if (KeyMappings.PANTOGRAPH.matches(keyCode, scanCode)) {
            FreeConsistDriving.actuateNamedPart(selectedCar, PartRules.PANTOGRAPH, 1);
            return true;
        }
        if (KeyMappings.HORN.matches(keyCode, scanCode)) {
            lastTriggerName = PartRules.HORN;
            lastTriggerMillis = System.currentTimeMillis();
            FreeConsistDriving.actuateNamedPart(selectedCar, PartRules.HORN, 1);
            return true;
        }
        if (KeyMappings.NOTCH_UP.matches(keyCode, scanCode) || KeyMappings.NOTCH_DOWN.matches(keyCode, scanCode)
                || KeyMappings.BRAKE_UP.matches(keyCode, scanCode) || KeyMappings.BRAKE_DOWN.matches(keyCode, scanCode)) {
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
