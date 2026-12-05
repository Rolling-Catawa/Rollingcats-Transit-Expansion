package cn.jstxjf_.rte.render.console;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.network.PacketConsistControl;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

import static cn.jstxjf_.rte.render.console.ConsolePainter.*;

public class ConsistMenuScreen extends Screen {

    private static final int PANEL_WIDTH = 160;
    private static final int ROW_HEIGHT = 18;
    private static final int HEADER = 22;

    private final long consistId;
    private final int carIndex;
    private final int cars;
    private final int end;
    private final List<Entry> entries = new ArrayList<>();
    private boolean confirmRemove;

    public ConsistMenuScreen(long consistId, int carIndex, int cars, int end) {
        super(Component.translatable("gui.rte.consist.menu.title", consistId));
        this.consistId = consistId;
        this.carIndex = carIndex;
        this.cars = cars;
        this.end = end;
    }

    @Override
    protected void init() {
        entries.clear();
        entries.add(new Entry(Action.DRIVE, true));
        entries.add(new Entry(Action.UNCOUPLE_FRONT, carIndex > 0));
        entries.add(new Entry(Action.UNCOUPLE_REAR, carIndex + 1 < cars));
        entries.add(new Entry(Action.REMOVE, true));
        entries.add(new Entry(Action.CANCEL, true));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int panelX() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int panelY() {
        return (height - panelHeight()) / 2;
    }

    private int panelHeight() {
        return HEADER + entries.size() * ROW_HEIGHT + 6;
    }

    @Override
    //#if MC>=12000
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    //#else
    //$$ public void render(com.mojang.blaze3d.vertex.PoseStack rtePoseStack, int mouseX, int mouseY, float partialTick) {
        //$$ final GuiGraphics graphics = new GuiGraphics(rtePoseStack);
    //#endif
        final int x = panelX();
        final int y = panelY();
        panel(graphics, x, y, PANEL_WIDTH, panelHeight(), 0xFF4A515A, 0xFF23272C);
        screw(graphics, x + 5, y + 5);
        screw(graphics, x + PANEL_WIDTH - 5, y + 5);
        text(graphics, I18n.get("gui.rte.consist.menu.title", consistId), x + PANEL_WIDTH / 2F, y + 5, 0.8F, 0xFFF2F4F7, true);
        text(graphics, I18n.get("gui.rte.consist.menu.car", carIndex + 1, cars), x + PANEL_WIDTH / 2F, y + 13, 0.6F, 0xFFB5BCC5, true);
        for (int i = 0; i < entries.size(); i++) {
            final Entry entry = entries.get(i);
            final int rowY = y + HEADER + i * ROW_HEIGHT;
            final boolean hot = entry.enabled && mouseX >= x + 6 && mouseX <= x + PANEL_WIDTH - 6 && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 3;
            graphics.fill(x + 6, rowY, x + PANEL_WIDTH - 6, rowY + ROW_HEIGHT - 3, 0xFF0A0B0D);
            final int top = entry.action == Action.REMOVE && confirmRemove ? 0xFFB33A30 : hot ? 0xFF5B636D : 0xFF3C424A;
            graphics.fillGradient(x + 7, rowY + 1, x + PANEL_WIDTH - 7, rowY + ROW_HEIGHT - 4, top, 0xFF1C1F23);
            text(graphics, label(entry.action), x + PANEL_WIDTH / 2F, rowY + 4, 0.75F, entry.enabled ? 0xFFF2F4F7 : 0xFF6C737C, true);
        }
    }

    private String label(Action action) {
        return switch (action) {
            case DRIVE -> I18n.get(end > 0 ? "gui.rte.consist.menu.drive_front" : "gui.rte.consist.menu.drive_rear");
            case UNCOUPLE_FRONT -> I18n.get("gui.rte.consist.menu.uncouple_front");
            case UNCOUPLE_REAR -> I18n.get("gui.rte.consist.menu.uncouple_rear");
            case REMOVE -> I18n.get(confirmRemove ? "gui.rte.consist.menu.remove_confirm" : "gui.rte.consist.menu.remove");
            case CANCEL -> I18n.get("gui.cancel");
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        final int x = panelX();
        final int y = panelY();
        if (button == 0 && mouseX >= x + 6 && mouseX <= x + PANEL_WIDTH - 6 && mouseY >= y + HEADER) {
            final int index = (int) ((mouseY - y - HEADER) / ROW_HEIGHT);
            if (index >= 0 && index < entries.size() && entries.get(index).enabled) {
                perform(entries.get(index).action);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void perform(Action action) {
        switch (action) {
            case DRIVE -> send(PacketConsistControl.REQUEST_DRIVE, end);
            case UNCOUPLE_FRONT -> send(PacketConsistControl.UNCOUPLE, carIndex);
            case UNCOUPLE_REAR -> send(PacketConsistControl.UNCOUPLE, carIndex + 1);
            case REMOVE -> {
                if (!confirmRemove) {
                    confirmRemove = true;
                    return;
                }
                send(PacketConsistControl.REMOVE, 0);
            }
            case CANCEL -> {
            }
        }
        onClose();
    }

    private void send(int mode, int value) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(mode, consistId, value));
    }

    private enum Action {
        DRIVE, UNCOUPLE_FRONT, UNCOUPLE_REAR, REMOVE, CANCEL
    }

    private record Entry(Action action, boolean enabled) {
    }
}
