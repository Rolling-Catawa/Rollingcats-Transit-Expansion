package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.render.ShadersModHandler;
import cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy;
import cn.jstxjf_.rte.scripting.engine.ScriptEngineType;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.type.ImFloat;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class ImGuiConfigScreen extends ImGuiScreenBase {

    private static final String PREFIX = "gui.rte.config.client.";
    private static final String[] TEXTURE_SIZES = {"0", "512", "1024", "2048", "4096"};
    private static final String[] ATLAS_SIZES = {"0", "4096", "8192", "16384", "32768"};
    private static final String[] ENGINES = {"auto", "rhino", "graal"};
    private static final String[] OVERRIDE_ENGINES = {"rhino", "graal"};
    private static final String[] FLIPPED_MODES = {"off", "copy", "mirror"};

    private final ConfigWidgets widgets = new ConfigWidgets();
    private final ServerConfigPanel serverPanel = new ServerConfigPanel();
    private final Map<String, ImFloat> floatHolders = new HashMap<>();
    private final Map<String, ImInt> intHolders = new HashMap<>();
    private final ImString overridePattern = new ImString(256);
    private final ImInt overrideEngine = new ImInt(0);

    public ImGuiConfigScreen(Screen parent) {
        super(Component.translatable("gui.rte.config.client.title"), parent);
    }

    @Override
    protected void buildWindow() {
        ImGui.setNextWindowSize(RteImGuiHost.scaled(720), RteImGuiHost.scaled(640), ImGuiCond.FirstUseEver);
        ImGui.begin(title.getString() + "###rte_config_screen");
        if (ImGui.beginTabBar("###cfg_tabs")) {
            tab("display", this::drawDisplay);
            tab("editing", this::drawEditing);
            tab("performance", this::drawPerformance);
            tab("memory", this::drawMemory);
            tab("legacy", this::drawLegacy);
            tab("scripts", this::drawScripts);
            tab("diagnostics", this::drawDiagnostics);
            tab("server", serverPanel::draw);
            ImGui.endTabBar();
        }
        ImGui.separator();
        drawFooter();
        ImGui.end();
    }

    private static void tab(String name, Runnable content) {
        if (ImGui.beginTabItem(t(PREFIX + "tab." + name) + "###cfg_tab_" + name)) {
            ImGui.beginChild("###cfg_body_" + name, 0, -RteImGuiHost.scaled(68), false);
            ImGui.spacing();
            content.run();
            ImGui.endChild();
            ImGui.endTabItem();
        }
    }

    private void drawFooter() {
        if (widgets.isReloadNeeded()) {
            ImGui.textColored(0.95F, 0.85F, 0.3F, 1F, t(PREFIX + "reload_needed"));
            ImGui.sameLine();
            if (ImGui.button(t(PREFIX + "reload") + "###cfg_reload")) {
                widgets.clearReload();
                ClientConfig.save();
                final Minecraft client = Minecraft.getInstance();
                client.execute(client::reloadResourcePacks);
            }
        } else {
            ImGui.textDisabled(t(PREFIX + "key_hint"));
        }
        if (ImGui.button(t("gui.rte.workbench.title") + "###cfg_workbench")) {
            open(new ImGuiResourceWorkbenchScreen(this));
        }
        ImGui.sameLine();
        if (ImGui.button(t("gui.rte.imgui.back") + "###cfg_back")) {
            onClose();
        }
    }

    private static void open(Screen screen) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.setScreen(screen));
    }

    private void drawDisplay() {
        if (!ShadersModHandler.canDrawWithBuffer()) {
            ImGui.textColored(0.95F, 0.85F, 0.3F, 1F, t(PREFIX + "shaderactive"));
        } else if (ShadersModHandler.isShaderPackGpuPathActive()) {
            ImGui.textColored(0.5F, 0.85F, 0.5F, 1F, t(PREFIX + "shaderactive_gpu"));
        }
        toggle("railrender", "enableRailRender", ClientConfig.enableRailRender, v -> ClientConfig.enableRailRender = v);
        if (toggle("rail3d", "enableRail3D", ClientConfig.enableRail3D, v -> ClientConfig.enableRail3D = v)) {
            reloadLevelRenderer();
        }
        if (toggle("rail_deform", "enableRailDeform", ClientConfig.enableRailDeform, v -> ClientConfig.enableRailDeform = v)
            && ClientConfig.enableRail3D) {
            reloadLevelRenderer();
        }
        toggle("trainrender", "enableTrainRender", ClientConfig.enableTrainRender, v -> ClientConfig.enableTrainRender = v);
        toggle("hideridingtrain", "hideRidingTrain", ClientConfig.hideRidingTrain, v -> ClientConfig.hideRidingTrain = v);
        toggle("trainsound", "enableTrainSound", ClientConfig.enableTrainSound, v -> ClientConfig.enableTrainSound = v);
        toggle("slsmoke", "enableSmoke", ClientConfig.enableSmoke, v -> ClientConfig.enableSmoke = v);
        toggle("rolling", "enableRolling", ClientConfig.enableRolling, v -> ClientConfig.enableRolling = v);
        toggle("vehicle_lights", "vehicleLights", ClientConfig.vehicleLights, v -> ClientConfig.vehicleLights = v);
        toggle("vehicle_lights_auto", "vehicleLightsAuto", ClientConfig.vehicleLightsAuto, v -> ClientConfig.vehicleLightsAuto = v);
        if (ImGui.button(t("gui.rte.light_editor.open") + "###cfg_light_editor")) {
            open(new ImGuiVehicleLightEditorScreen(0, this));
        }
        ImGui.spacing();
        toggle("train_collision", "trainCollision", ClientConfig.trainCollision, v -> ClientConfig.trainCollision = v);
        widgets.decimal(PREFIX + "train_collision_height", "trainCollisionHeight", ClientConfig.trainCollisionHeight, 1, 8,
            v -> ClientConfig.trainCollisionHeight = v);
    }

    private void drawEditing() {
        toggle("brush_editing", "rteBrushEditing", ClientConfig.rteBrushEditing, v -> ClientConfig.rteBrushEditing = v);
        toggle("override_mtr_screens", "overrideMtrScreens", ClientConfig.overrideMtrScreens, v -> ClientConfig.overrideMtrScreens = v);
        toggle("slice_preview", "sliceRailPreview", ClientConfig.sliceRailPreview, v -> ClientConfig.sliceRailPreview = v);
        toggle("slider", "useEditBoxSetRailRolling", ClientConfig.useEditBoxSetRailRolling, v -> ClientConfig.useEditBoxSetRailRolling = v);
        integer("rail_distance_renderer_interval", "railDistanceRendererInterval", ClientConfig.railDistanceRendererInterval, 1, 120,
            v -> ClientConfig.railDistanceRendererInterval = v);
        integer("rail_distance_renderer_max_distance_sqr", "railDistanceRendererMaxDistanceSqr",
            (int) Math.round(Math.sqrt(Math.max(0, ClientConfig.railDistanceRendererMaxDistanceSqr))), 0, 4096,
            v -> ClientConfig.railDistanceRendererMaxDistanceSqr = v * v);
        widgets.decimal(PREFIX + "imgui_scale", "imguiScale", ClientConfig.imguiScale, 0, 3, v -> ClientConfig.imguiScale = v);

        drawEntryGroup(ClientConfig.eyecandyScreenGroup);
        if (ImGui.collapsingHeader(t("gui.rte.imgui.group.direct_node_screen") + "###grp_direct_node_screen")) {
            drawEntry("direct_node_screen", ClientConfig.directNodeScreenGroup);
        }
        drawEntryGroup(ClientConfig.rollAnglesListEntryGroup);
    }

    private void drawPerformance() {
        toggle("shadercompat", "shaderCompatMode", ClientConfig.enableOptimization, v -> ClientConfig.enableOptimization = v);
        toggle("gpu_translucent", "gpuTranslucentRendering", ClientConfig.gpuTranslucentRendering, v -> ClientConfig.gpuTranslucentRendering = v);
        toggle("shaderpack_gpu", "shaderPackGpuRendering", ClientConfig.shaderPackGpuRendering, v -> ClientConfig.shaderPackGpuRendering = v);
        toggle("instanced_vehicle", "instancedVehicleRendering", ClientConfig.instancedVehicleRendering, v -> ClientConfig.instancedVehicleRendering = v);
        toggle("translucentsort", "translucentSort", ClientConfig.translucentSort, v -> ClientConfig.translucentSort = v);
    }

    private void drawMemory() {
        sizeChoice("texture_downsample_size", "maxTextureSize", ClientConfig.maxTextureSize, TEXTURE_SIZES, v -> ClientConfig.maxTextureSize = v);
        sizeChoice("atlas_max_size", "atlasMaxSize", ClientConfig.atlasMaxSize, ATLAS_SIZES, v -> ClientConfig.atlasMaxSize = v);
        integer("script_texture_limit", "scriptTextureLimit", ClientConfig.scriptTextureLimit, 0, 4096, v -> ClientConfig.scriptTextureLimit = v);
        integer("script_texture_budget", "scriptTextureHeapBudgetMb", ClientConfig.scriptTextureHeapBudgetMb, 128, 4096,
            v -> ClientConfig.scriptTextureHeapBudgetMb = v);
        toggle("async_model_loading", "asyncVehicleModelLoading", ClientConfig.asyncVehicleModelLoading, v -> ClientConfig.asyncVehicleModelLoading = v);
        reloadToggle("preloadbbmodel", "enableBbModelPreload", ClientConfig.enableBbModelPreload, v -> ClientConfig.enableBbModelPreload = v);
        integer("bbmodel_preload_limit", "bbModelPreloadLimit", ClientConfig.bbModelPreloadLimit, 0, 4096, v -> ClientConfig.bbModelPreloadLimit = v);
        integer("preload_heap_ceiling", "preloadHeapCeilingPercent", ClientConfig.preloadHeapCeilingPercent, 5, 80,
            v -> ClientConfig.preloadHeapCeilingPercent = v);
        integer("preload_idle_release", "preloadIdleReleaseMinutes", ClientConfig.preloadIdleReleaseMinutes, 0, 1440,
            v -> ClientConfig.preloadIdleReleaseMinutes = v);
        toggle("mesh_disk_cache", "vehicleMeshDiskCache", ClientConfig.vehicleMeshDiskCache, v -> ClientConfig.vehicleMeshDiskCache = v);
        integer("mesh_cache_max", "vehicleMeshCacheMaxMb", ClientConfig.vehicleMeshCacheMaxMb, 64, 65536, v -> ClientConfig.vehicleMeshCacheMaxMb = v);
        if (integer("model_dedupe_limit", "modelDedupeFaceLimit", ClientConfig.modelDedupeFaceLimit, 0, 2_000_000, v -> ClientConfig.modelDedupeFaceLimit = v)) {
            widgets.markReload();
        }
        if (integer("mtr_mesh_dedupe_limit", "mtrMeshDedupeFaceLimit", ClientConfig.mtrMeshDedupeFaceLimit, 0, 1_000_000, v -> ClientConfig.mtrMeshDedupeFaceLimit = v)) {
            widgets.markReload();
        }
    }

    private void drawLegacy() {
        ImGui.textWrapped(t(PREFIX + "legacy_hint"));
        ImGui.spacing();
        if (toggle("vanilla_vehicle", "vanillaVehicleMode", ClientConfig.vanillaVehicleMode, v -> ClientConfig.vanillaVehicleMode = v)) {
            ClientConfig.applyVanillaVehicleMode();
            widgets.markReload();
        }
        final boolean locked = ClientConfig.vanillaVehicleMode;
        if (locked) {
            ImGui.beginDisabled();
        }
        reloadToggle("builtin_gangway", "builtinGangway", ClientConfig.builtinGangway, v -> ClientConfig.builtinGangway = v);
        reloadToggle("gangway_all_cars", "forceGangwayOnAllCars", ClientConfig.forceGangwayOnAllCars, v -> ClientConfig.forceGangwayOnAllCars = v);
        reloadToggle("close_coupling_gap", "closeCouplingGap", ClientConfig.closeCouplingGap, v -> ClientConfig.closeCouplingGap = v);
        reloadToggle("legacy_variation_filter", "legacyVariationCarFilter", ClientConfig.legacyVariationCarFilter, v -> ClientConfig.legacyVariationCarFilter = v);
        reloadToggle("legacy_bogies_ends", "legacyBogiesAtCarEnds", ClientConfig.legacyBogiesAtCarEnds, v -> ClientConfig.legacyBogiesAtCarEnds = v);
        reloadToggle("legacy_doorways", "legacyDoorways", ClientConfig.legacyDoorways, v -> ClientConfig.legacyDoorways = v);
        reloadToggle("legacy_walkways", "legacyWalkways", ClientConfig.legacyWalkways, v -> ClientConfig.legacyWalkways = v);
        reloadToggle("mirror_doorways", "mirrorReversedDoorways", ClientConfig.mirrorReversedDoorways, v -> ClientConfig.mirrorReversedDoorways = v);
        reloadToggle("legacy_end_priority", "legacyEndCarPriority", ClientConfig.legacyEndCarPriority, v -> ClientConfig.legacyEndCarPriority = v);
        if (locked) {
            ImGui.endDisabled();
        }
        reloadToggle("auto_gangway_policy", "autoGangwayPolicy", ClientConfig.autoGangwayPolicy, v -> ClientConfig.autoGangwayPolicy = v);
        if (widgets.decimal(PREFIX + "legacy_coupling_gap", "legacyCouplingGap", ClientConfig.legacyCouplingGap, 0, 4, v -> ClientConfig.legacyCouplingGap = v)) {
            widgets.markReload();
        }
        reloadToggle("legacy_plug_doors", "fixLegacyPlugDoorX", ClientConfig.fixLegacyPlugDoors, v -> ClientConfig.fixLegacyPlugDoors = v);
        if (widgets.choice(PREFIX + "legacy_flipped", "legacyFlippedPositionFix", ClientConfig.legacyFlippedPositionFix, FLIPPED_MODES,
            labels(PREFIX + "legacy_flipped.", FLIPPED_MODES), v -> ClientConfig.legacyFlippedPositionFix = v)) {
            widgets.markReload();
        }
        reloadToggle("legacy_default_texture", "legacyDefaultTextureFallback", ClientConfig.legacyDefaultTextureFallback, v -> ClientConfig.legacyDefaultTextureFallback = v);
        reloadToggle("legacy_pack_formats", "acceptLegacyPackFormats", ClientConfig.acceptLegacyPackFormats, v -> ClientConfig.acceptLegacyPackFormats = v);
        reloadToggle("legacy_takeover", "legacyVehicleTakeover", ClientConfig.legacyVehicleTakeover, v -> ClientConfig.legacyVehicleTakeover = v);
    }

    private void drawScripts() {
        if (widgets.choice(PREFIX + "script_engine", "scriptEngine", ClientConfig.scriptEngine, ENGINES,
            labels(PREFIX + "script_engine.", ENGINES), v -> ClientConfig.scriptEngine = v)) {
            widgets.markReload();
        }
        drawEngineOverrides();
        ImGui.separator();
        ImGui.textWrapped(t(PREFIX + "compat_hint"));
        if (ImGui.button(t(PREFIX + "compat_open") + "###cfg_compat")) {
            open(new ImGuiCompatPromptScreen(this));
        }
        ImGui.separator();
        if (ImGuiWidgets.drawResponders("client_cfg", ClientConfig.getCustomConfigs(), ClientConfig.getCustomResponders())) {
            widgets.markChanged();
        }
    }

    private void drawEngineOverrides() {
        ImGui.text(t(PREFIX + "engine_overrides"));
        ConfigWidgets.describe(PREFIX + "engine_overrides.description", "scriptEngineOverrides");
        for (final Map.Entry<String, String> entry : ScriptEnginePolicy.snapshot().entrySet()) {
            ImGui.pushID(entry.getKey());
            if (ImGui.button("-###cfg_override_remove")) {
                ScriptEnginePolicy.set(entry.getKey(), ScriptEngineType.AUTO);
                widgets.markReload();
            }
            ImGui.sameLine();
            ImGui.text(entry.getKey() + " : " + entry.getValue());
            ImGui.popID();
        }
        ImGui.setNextItemWidth(RteImGuiHost.scaled(240));
        ImGui.inputTextWithHint("###cfg_override_pattern", t(PREFIX + "engine_overrides.pattern"), overridePattern);
        ImGui.sameLine();
        ImGui.setNextItemWidth(RteImGuiHost.scaled(120));
        ImGui.combo("###cfg_override_engine", overrideEngine, OVERRIDE_ENGINES);
        ImGui.sameLine();
        if (ImGui.button("+###cfg_override_add") && !overridePattern.get().isBlank()) {
            ScriptEnginePolicy.set(overridePattern.get().trim(), ScriptEngineType.fromString(OVERRIDE_ENGINES[overrideEngine.get()]));
            overridePattern.set("");
            widgets.markReload();
        }
        ImGui.spacing();
    }

    private void drawDiagnostics() {
        ImGui.textWrapped(t(PREFIX + "diagnostics_hint"));
        ImGui.spacing();
        toggle("renderdiag", "enableRenderDiagnostics", ClientConfig.enableRenderDiagnostics, v -> ClientConfig.enableRenderDiagnostics = v);
        toggle("scriptdebugoverlay", "scriptDebugOverlay", ClientConfig.scriptDebugOverlay, v -> ClientConfig.scriptDebugOverlay = v);
        toggle("trace_doors", "traceDoorSides", ClientConfig.traceDoorSides, v -> ClientConfig.traceDoorSides = v);
        toggle("trace_station", "traceStationTiming", ClientConfig.traceStationTiming, v -> ClientConfig.traceStationTiming = v);
        reloadToggle("report_missing_packs", "reportMissingResourcePacks", ClientConfig.reportMissingResourcePacks, v -> ClientConfig.reportMissingResourcePacks = v);
    }

    private boolean toggle(String name, String configKey, boolean current, Consumer<Boolean> setter) {
        return widgets.toggle(PREFIX + name, configKey, current, setter);
    }

    private void reloadToggle(String name, String configKey, boolean current, Consumer<Boolean> setter) {
        widgets.reloadToggle(PREFIX + name, configKey, current, setter);
    }

    private boolean integer(String name, String configKey, int current, int min, int max, IntConsumer setter) {
        return widgets.integer(PREFIX + name, configKey, current, min, max, setter);
    }

    private void sizeChoice(String name, String configKey, int current, String[] sizes, IntConsumer setter) {
        final String value = String.valueOf(Math.max(0, current));
        String[] values = sizes;
        if (!Arrays.asList(sizes).contains(value)) {
            values = Arrays.copyOf(sizes, sizes.length + 1);
            values[sizes.length] = value;
        }
        final String[] labels = values.clone();
        labels[0] = t(PREFIX + name + ".off");
        if (widgets.choice(PREFIX + name, configKey, value, values, labels, v -> setter.accept(Integer.parseInt(v)))) {
            widgets.markReload();
        }
    }

    private static String[] labels(String prefix, String[] values) {
        final String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = t(prefix + values[i]);
        }
        return labels;
    }

    private void drawEntryGroup(ClientConfig.EntryGroup group) {
        if (!ImGui.collapsingHeader(t("gui.rte.imgui.group." + group.key) + "###grp_" + group.key)) {
            return;
        }
        for (final ClientConfig.Entry entry : group.entries) {
            drawEntry(group.key, entry);
        }
    }

    private void drawEntry(String groupKey, ClientConfig.Entry entry) {
        final String base = groupKey + "_" + entry.key;
        final ImFloat min = floatHolders.computeIfAbsent(base + "_min", k -> new ImFloat(entry.min));
        final ImFloat max = floatHolders.computeIfAbsent(base + "_max", k -> new ImFloat(entry.max));
        final ImInt step = intHolders.computeIfAbsent(base + "_step", k -> new ImInt(entry.step));
        if (ImGui.inputFloat(t("gui.rte." + entry.tooltipKey + ".min") + "###" + base + "_min", min)) {
            entry.min = min.get();
            widgets.markChanged();
        }
        if (ImGui.inputFloat(t("gui.rte." + entry.tooltipKey + ".max") + "###" + base + "_max", max)) {
            entry.max = max.get();
            widgets.markChanged();
        }
        if (ImGui.inputInt(t("gui.rte." + entry.tooltipKey + ".step") + "###" + base + "_step", step)) {
            entry.step = step.get();
            widgets.markChanged();
        }
        ImGui.spacing();
    }

    private static void reloadLevelRenderer() {
        final Minecraft client = Minecraft.getInstance();
        if (client.level != null) {
            client.levelRenderer.allChanged();
        }
    }

    @Override
    public void onClose() {
        ImGuiWorkspace.close(this);
        if (widgets.isChanged()) {
            ClientConfig.save();
        }
        super.onClose();
    }
}
