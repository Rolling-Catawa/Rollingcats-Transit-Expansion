package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.render.ShadersModHandler;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiCond;
import imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

import static cn.jstxjf_.rte.gui.imgui.RteImGuiHost.scaled;

public class ImGuiConfigScreen extends ImGuiScreenBase {

    private static final String PREFIX = "gui.rte.config.client.";
    private final ClientSettings settings = new ClientSettings();
    private final ImString search = new ImString(256);
    private String page = "display";
    private String beforeSearch = page;
    private String lastSearch = "";
    private boolean showKeys;
    private boolean scrollToTop;

    public ImGuiConfigScreen(Screen parent) {
        super(Component.translatable(PREFIX + "title"), parent);
    }

    @Override
    protected void buildWindow() {
        final float width = ImGui.getIO().getDisplaySizeX();
        final float height = ImGui.getIO().getDisplaySizeY();
        ImGui.setNextWindowPos(width / 2, height / 2, ImGuiCond.FirstUseEver, .5f, .5f);
        ImGui.setNextWindowSize(Math.min(width * .94f, scaled(1020)), Math.min(height * .92f, scaled(750)), ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSizeConstraints(Math.min(width * .9f, scaled(520)), Math.min(height * .86f, scaled(360)), width, height);
        if (ImGui.begin(title.getString() + "###rte_settings_hub")) {
            final ConfigIndex index = settings.index();
            searchBar(index);
            final boolean compact = ImGui.getContentRegionAvailX() < scaled(770) || ImGui.getWindowHeight() < scaled(510);
            if (compact) {
                ImGui.setNextItemWidth(-1);
                if (ImGui.beginCombo("###cfg_page", index.pages.get(page) + "   " + index.visible(page).size())) {
                    navigation(index);
                    ImGui.endCombo();
                }
            }
            ImGui.separator();
            final float bodyHeight = Math.max(ImGui.getFrameHeight(), ImGui.getContentRegionAvailY() - ImGui.getFrameHeightWithSpacing() - scaled(10));
            if (!compact) {
                ImGui.beginChild("###cfg_side", scaled(204), bodyHeight, true);
                navigation(index);
                ImGui.endChild();
                ImGui.sameLine();
            }
            ImGui.beginChild("###cfg_body", 0, bodyHeight, true);
            if (scrollToTop) {
                ImGui.setScrollY(0);
                scrollToTop = false;
            }
            content(index);
            ImGui.endChild();
            ImGui.separator();
            footer();
            settings.keys.drawPrompt();
        }
        ImGui.end();
    }

    private void searchBar(ConfigIndex index) {
        final String clear = t(PREFIX + "clear");
        final String keys = t(PREFIX + "show_keys");
        final float buttons = ImGui.calcTextSize(clear).x + ImGui.calcTextSize(keys).x + ImGui.getFrameHeight() + scaled(42);
        ImGui.setNextItemWidth(Math.max(scaled(70), ImGui.getContentRegionAvailX() - buttons));
        ImGui.inputTextWithHint("###cfg_query", t(PREFIX + "search"), search);
        ImGui.sameLine();
        ImGui.beginDisabled(search.get().isEmpty());
        if (ImGui.button(clear + "###cfg_clear")) {
            search.set("");
        }
        ImGui.endDisabled();
        ImGui.sameLine();
        if (ImGui.checkbox(keys + "###cfg_keys", showKeys)) {
            showKeys = !showKeys;
        }
        final String query = search.get().strip();
        index.filter(query);
        if (!query.equals(lastSearch)) {
            if (lastSearch.isEmpty()) beforeSearch = page;
            page = query.isEmpty() ? beforeSearch : ConfigIndex.ALL;
            lastSearch = query;
            scrollToTop = true;
        }
    }

    private void navigation(ConfigIndex index) {
        ImGui.pushStyleColor(ImGuiCol.Header, .07f, .38f, .40f, 1f);
        ImGui.pushStyleColor(ImGuiCol.HeaderHovered, .11f, .46f, .49f, .84f);
        for (final Map.Entry<String, String> entry : index.pages.entrySet()) {
            final String id = entry.getKey();
            final String count = Integer.toString(index.visible(id).size());
            final float right = ImGui.getCursorPosX() + ImGui.getContentRegionAvailX() - ImGui.calcTextSize(count).x;
            if (id.equals("server")) ImGui.separator();
            if (ImGui.selectable(entry.getValue() + "###cfg_" + id, id.equals(page), 0, 0, ImGui.getFrameHeight())) {
                page = id;
                scrollToTop = true;
            }
            ImGui.sameLine(right);
            ImGui.textDisabled(count);
            if (id.equals(ConfigIndex.ALL)) ImGui.separator();
        }
        ImGui.popStyleColor(2);
    }

    private void content(ConfigIndex index) {
        final List<ConfigIndex.Row> rows = index.visible(page);
        if (rows.isEmpty()) {
            ImGui.textDisabled(t(PREFIX + "empty"));
            if (!page.equals(ConfigIndex.ALL) && !index.visible(ConfigIndex.ALL).isEmpty()
                && ImGui.button(t(PREFIX + "tab.all") + "###cfg_global")) {
                page = ConfigIndex.ALL;
                scrollToTop = true;
            }
            return;
        }
        String currentPage = "";
        String currentGroup = "";
        for (final ConfigIndex.Row row : rows) {
            if (!currentPage.equals(row.page())) {
                currentPage = row.page();
                currentGroup = "";
                pageHint(currentPage);
            }
            if (!currentGroup.equals(row.group())) {
                currentGroup = row.group();
                ImGui.spacing();
                ImGui.textColored(.38f, .87f, .78f, 1f, index.pages.get(currentPage) + "   /   " + currentGroup);
                ImGui.separator();
            }
            drawRow(row);
        }
    }

    private void pageHint(String id) {
        switch (id) {
            case "display" -> {
                if (!ShadersModHandler.canDrawWithBuffer()) {
                    ImGui.textWrapped(t(PREFIX + "shaderactive"));
                } else if (ShadersModHandler.isShaderPackGpuPathActive()) {
                    ImGui.textWrapped(t(PREFIX + "shaderactive_gpu"));
                }
            }
            case "keys" -> ImGui.textWrapped(t(PREFIX + "key_hint_bind"));
            case "ranges" -> ImGui.textWrapped(t(PREFIX + "ranges_hint"));
            case "legacy" -> ImGui.textWrapped(t(PREFIX + (ClientConfig.vanillaVehicleMode ? "locked" : "legacy_hint")));
            case "diagnostics" -> ImGui.textWrapped(t(PREFIX + "diagnostics_hint"));
            case "compat" -> ImGui.textWrapped(t(PREFIX + "compat_hint"));
            case "server" -> settings.server.drawStatus();
        }
    }

    private void drawRow(ConfigIndex.Row row) {
        ImGui.pushID(row.key());
        final float width = ImGui.getContentRegionAvailX();
        final boolean stacked = row.wide() || width < scaled(480);
        final float column = ImGui.getCursorPosX() + width - Math.min(scaled(224), width * .39f);
        ImGui.beginGroup();
        ImGui.beginGroup();
        ImGui.pushTextWrapPos(stacked ? 0 : column - scaled(18));
        ImGui.alignTextToFramePadding();
        ImGui.textUnformatted(row.title());
        if (!row.help().isEmpty()) {
            ImGui.pushStyleColor(ImGuiCol.Text, .65f, .70f, .76f, 1f);
            ImGui.textUnformatted(row.help());
            ImGui.popStyleColor();
        }
        if (showKeys) {
            ImGui.pushStyleColor(ImGuiCol.Text, .41f, .73f, .80f, 1f);
            ImGui.textUnformatted(row.key());
            ImGui.popStyleColor();
        }
        ImGui.popTextWrapPos();
        ImGui.endGroup();
        if (ImGui.isItemHovered()) {
            ImGui.beginTooltip();
            ImGui.textDisabled(row.file());
            ImGui.textUnformatted(row.key());
            ImGui.endTooltip();
        }
        if (!stacked) ImGui.sameLine(column);
        row.editor().run();
        ImGui.endGroup();
        ImGui.popID();
        ImGui.spacing();
    }

    private void footer() {
        if (ImGui.button(t(PREFIX + "tools") + "###cfg_tools")) {
            ImGui.openPopup("cfg_tools_menu");
        }
        if (ImGui.beginPopup("cfg_tools_menu")) {
            if (ImGui.menuItem(t("gui.rte.workbench.title"))) open(new ImGuiResourceWorkbenchScreen(this));
            if (ImGui.menuItem(t("gui.rte.light_editor.open"))) open(new ImGuiVehicleLightEditorScreen(0, this));
            if (ImGui.menuItem(t(PREFIX + "compat_open"))) open(new ImGuiCompatPromptScreen(this));
            ImGui.endPopup();
        }
        if (settings.reloadNeeded) {
            ImGui.sameLine();
            if (ImGui.button(t(PREFIX + "reload") + "###cfg_reload")) {
                settings.save();
                settings.reloadNeeded = false;
                settings.invalidate();
                final Minecraft client = Minecraft.getInstance();
                client.execute(client::reloadResourcePacks);
            }
            if (ImGui.isItemHovered()) ImGui.setTooltip(t(PREFIX + "reload_needed"));
        }
        final String back = t(settings.changed ? PREFIX + "save_back" : "gui.rte.imgui.back");
        final float right = ImGui.getWindowWidth() - ImGui.calcTextSize(back).x - scaled(26);
        final String hint = t(PREFIX + (settings.reloadNeeded ? "reload_needed" : "key_hint"));
        ImGui.sameLine();
        if (ImGui.getCursorPosX() + ImGui.calcTextSize(hint).x + scaled(14) < right) {
            ImGui.alignTextToFramePadding();
            ImGui.textDisabled(hint);
            ImGui.sameLine(right);
        } else if (ImGui.getCursorPosX() < right) {
            ImGui.setCursorPosX(right);
        }
        if (ImGui.button(back + "###cfg_back")) onClose();
    }

    private static void open(Screen screen) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.setScreen(screen));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return settings.keys.keyPressed(keyCode, scanCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        settings.save();
        ImGuiWidgets.clearTextBuffers("client_cfg_");
        super.onClose();
    }
}
