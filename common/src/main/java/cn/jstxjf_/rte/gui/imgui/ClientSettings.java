package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.data.ConfigResponder;
import cn.jstxjf_.rte.render.console.DashboardStyle;
import cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy;
import cn.jstxjf_.rte.scripting.engine.ScriptEngineType;
import cn.jstxjf_.rte.util.CompatArbiter;
import cn.jstxjf_.rte.util.CompatArbiter.Domain;
import imgui.ImGui;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import static cn.jstxjf_.rte.gui.imgui.ImGuiScreenBase.t;

final class ClientSettings {

    private static final String CLIENT = "rte.json";
    private static final String PREFIX = "gui.rte.config.client.";
    private static final String[] TEXTURE_SIZES = {"0", "512", "1024", "2048", "4096"};
    private static final String[] ATLAS_SIZES = {"0", "4096", "8192", "16384", "32768"};
    private static final String[] ENGINES = {"auto", "rhino", "graal"};
    private static final String[] OVERRIDE_ENGINES = {"rhino", "graal"};
    private static final String[] FLIPPED_MODES = {"off", "copy", "mirror"};

    private final ImString overridePattern = new ImString(256);
    private final ImInt overrideEngine = new ImInt();
    final KeySettings keys = new KeySettings(this::invalidate);
    final ServerConfigPanel server = new ServerConfigPanel();
    private ConfigIndex index;
    private Language language;
    private Map<String, ConfigResponder> responders;
    private TreeSet<String> customKeys;
    boolean changed;
    boolean reloadNeeded;

    ConfigIndex index() {
        if (index == null || language != Language.getInstance() || !responders.equals(ClientConfig.getCustomResponders())
            || !customKeys.equals(ClientConfig.getCustomConfigs().keySet())) {
            language = Language.getInstance();
            responders = Map.copyOf(ClientConfig.getCustomResponders());
            customKeys = new TreeSet<>(ClientConfig.getCustomConfigs().keySet());
            index = new ConfigIndex(t(PREFIX + "tab.all"));
            display();
            editing();
            keys.register(index);
            ranges();
            performance();
            memory();
            legacy();
            scripts();
            compatibility();
            diagnostics();
            server.register(index);
        }
        return index;
    }

    void invalidate() {
        index = null;
    }

    void save() {
        if (changed) {
            ClientConfig.save();
            changed = false;
        }
    }

    private void markReload() {
        changed = reloadNeeded = true;
    }

    private void display() {
        page("display");
        group("rail");
        toggle("railrender", "enableRailRender", () -> ClientConfig.enableRailRender, v -> ClientConfig.enableRailRender = v);
        toggle("rail3d", "enableRail3D", () -> ClientConfig.enableRail3D, v -> {
            ClientConfig.enableRail3D = v;
            reloadLevelRenderer();
        });
        toggle("rail_deform", "enableRailDeform", () -> ClientConfig.enableRailDeform, v -> {
            ClientConfig.enableRailDeform = v;
            if (ClientConfig.enableRail3D) reloadLevelRenderer();
        });
        group("vehicles");
        toggle("trainrender", "enableTrainRender", () -> ClientConfig.enableTrainRender, v -> ClientConfig.enableTrainRender = v);
        toggle("hideridingtrain", "hideRidingTrain", () -> ClientConfig.hideRidingTrain, v -> ClientConfig.hideRidingTrain = v);
        toggle("trainsound", "enableTrainSound", () -> ClientConfig.enableTrainSound, v -> ClientConfig.enableTrainSound = v);
        toggle("slsmoke", "enableSmoke", () -> ClientConfig.enableSmoke, v -> ClientConfig.enableSmoke = v);
        toggle("rolling", "enableRolling", () -> ClientConfig.enableRolling, v -> ClientConfig.enableRolling = v);
        group("lights");
        toggle("vehicle_lights", "vehicleLights", () -> ClientConfig.vehicleLights, v -> ClientConfig.vehicleLights = v);
        toggle("vehicle_lights_auto", "vehicleLightsAuto", () -> ClientConfig.vehicleLightsAuto, v -> ClientConfig.vehicleLightsAuto = v);
        group("collision");
        toggle("train_collision", "trainCollision", () -> ClientConfig.trainCollision, v -> ClientConfig.trainCollision = v);
        decimal("train_collision_height", "trainCollisionHeight", () -> ClientConfig.trainCollisionHeight, 1, 8, v -> ClientConfig.trainCollisionHeight = v);
        group("dashboard");
        final String[] styles = Arrays.stream(DashboardStyle.values()).map(Enum::name).toArray(String[]::new);
        final String[] titles = Arrays.stream(DashboardStyle.values()).map(style -> t(style.translationKey())).toArray(String[]::new);
        index.add("rte-client.json", "dashboardStyle", t(PREFIX + "dashboard"), t(PREFIX + "dashboard.description"),
            String.join(" ", titles), false, ConfigWidgets.choice(() -> DashboardStyle.current().name(), styles, titles,
                value -> DashboardStyle.setCurrent(DashboardStyle.valueOf(value))));
        final String[] sizes = {"0", "1", "2", "3"};
        index.add("rte-client.json", "hudSize", t(PREFIX + "hud"), t(PREFIX + "hud.description"), "HUD", false,
            ConfigWidgets.choice(() -> Integer.toString(DashboardStyle.hudSize()), sizes, labels("gui.rte.console.hud_size.", sizes),
                value -> DashboardStyle.setHudSize(Integer.parseInt(value))));
    }

    private void editing() {
        page("editing");
        group("tools");
        decimal("imgui_scale", "imguiScale", () -> ClientConfig.imguiScale, 0, 3, v -> ClientConfig.imguiScale = v);
        toggle("brush_editing", "rteBrushEditing", () -> ClientConfig.rteBrushEditing, v -> ClientConfig.rteBrushEditing = v);
        toggle("override_mtr_screens", "overrideMtrScreens", () -> ClientConfig.overrideMtrScreens, v -> ClientConfig.overrideMtrScreens = v);
        toggle("slice_preview", "sliceRailPreview", () -> ClientConfig.sliceRailPreview, v -> ClientConfig.sliceRailPreview = v);
        toggle("slider", "useEditBoxSetRailRolling", () -> ClientConfig.useEditBoxSetRailRolling, v -> ClientConfig.useEditBoxSetRailRolling = v);
        group("distance");
        integer("rail_distance_renderer_interval", "railDistanceRendererInterval", () -> ClientConfig.railDistanceRendererInterval, 1, 120, v -> ClientConfig.railDistanceRendererInterval = v);
        integer("rail_distance_renderer_max_distance_sqr", "railDistanceRendererMaxDistanceSqr", () -> (int) Math.round(Math.sqrt(Math.max(0, ClientConfig.railDistanceRendererMaxDistanceSqr))), 0, 4096, v -> ClientConfig.railDistanceRendererMaxDistanceSqr = v * v);
    }

    private void ranges() {
        page("ranges");
        entries(ClientConfig.eyecandyScreenGroup.key, ClientConfig.eyecandyScreenGroup.entries);
        entries(ClientConfig.directNodeScreenGroup.key, ClientConfig.directNodeScreenGroup);
        entries(ClientConfig.rollAnglesListEntryGroup.key, ClientConfig.rollAnglesListEntryGroup.entries);
    }

    private void entries(String group, ClientConfig.Entry... entries) {
        index.group(t("gui.rte.imgui.group." + group));
        for (final ClientConfig.Entry entry : entries) {
            final String key = (entry.key.equals(group) ? group : group + "." + entry.key) + ".";
            final String label = "gui.rte." + entry.tooltipKey;
            index.add(CLIENT, key + "min", t(label + ".min"), "", "", false,
                ConfigWidgets.decimal(() -> entry.min, -Float.MAX_VALUE, Float.MAX_VALUE, v -> {
                    entry.min = Math.min(entry.max, (float) v);
                    changed = true;
                }));
            index.add(CLIENT, key + "max", t(label + ".max"), "", "", false,
                ConfigWidgets.decimal(() -> entry.max, -Float.MAX_VALUE, Float.MAX_VALUE, v -> {
                    entry.max = Math.max(entry.min, (float) v);
                    changed = true;
                }));
            index.add(CLIENT, key + "step", t(label + ".step"), "", "", false,
                ConfigWidgets.integer(() -> entry.step, 1, Integer.MAX_VALUE, v -> {
                    entry.step = v;
                    changed = true;
                }));
            for (int i = 0; i < entry.quantity; i++) {
                final int slot = i;
                index.add(CLIENT, key + "modes[" + slot + "]", t(PREFIX + "mode." + entry.tooltipKey, i + 1),
                    t(PREFIX + "mode.description"), "", false,
                    ConfigWidgets.integer(() -> entry.modes[slot], Integer.MIN_VALUE, Integer.MAX_VALUE, v -> {
                        entry.modes[slot] = v;
                        changed = true;
                    }));
            }
        }
    }

    private void performance() {
        page("performance");
        group("pipeline");
        toggle("shadercompat", "shaderCompatMode", () -> ClientConfig.enableOptimization, v -> ClientConfig.enableOptimization = v);
        toggle("gpu_translucent", "gpuTranslucentRendering", () -> ClientConfig.gpuTranslucentRendering, v -> ClientConfig.gpuTranslucentRendering = v);
        toggle("shaderpack_gpu", "shaderPackGpuRendering", () -> ClientConfig.shaderPackGpuRendering, v -> ClientConfig.shaderPackGpuRendering = v);
        toggle("instanced_vehicle", "instancedVehicleRendering", () -> ClientConfig.instancedVehicleRendering, v -> ClientConfig.instancedVehicleRendering = v);
        toggle("translucentsort", "translucentSort", () -> ClientConfig.translucentSort, v -> ClientConfig.translucentSort = v);
        group("dedupe");
        reloadInteger("model_dedupe_limit", "modelDedupeFaceLimit", () -> ClientConfig.modelDedupeFaceLimit, 0, 2_000_000, v -> ClientConfig.modelDedupeFaceLimit = v);
        reloadInteger("mtr_mesh_dedupe_limit", "mtrMeshDedupeFaceLimit", () -> ClientConfig.mtrMeshDedupeFaceLimit, 0, 1_000_000, v -> ClientConfig.mtrMeshDedupeFaceLimit = v);
    }

    private void memory() {
        page("memory");
        group("textures");
        sizeChoice("texture_downsample_size", "maxTextureSize", () -> ClientConfig.maxTextureSize, TEXTURE_SIZES, v -> ClientConfig.maxTextureSize = v);
        sizeChoice("atlas_max_size", "atlasMaxSize", () -> ClientConfig.atlasMaxSize, ATLAS_SIZES, v -> ClientConfig.atlasMaxSize = v);
        integer("script_texture_limit", "scriptTextureLimit", () -> ClientConfig.scriptTextureLimit, 0, 4096, v -> ClientConfig.scriptTextureLimit = v);
        integer("script_texture_budget", "scriptTextureHeapBudgetMb", () -> ClientConfig.scriptTextureHeapBudgetMb, 128, 4096, v -> ClientConfig.scriptTextureHeapBudgetMb = v);
        group("preload");
        toggle("async_model_loading", "asyncVehicleModelLoading", () -> ClientConfig.asyncVehicleModelLoading, v -> ClientConfig.asyncVehicleModelLoading = v);
        reloadToggle("preloadbbmodel", "enableBbModelPreload", () -> ClientConfig.enableBbModelPreload, v -> ClientConfig.enableBbModelPreload = v);
        integer("bbmodel_preload_limit", "bbModelPreloadLimit", () -> ClientConfig.bbModelPreloadLimit, 0, 4096, v -> ClientConfig.bbModelPreloadLimit = v);
        integer("preload_heap_ceiling", "preloadHeapCeilingPercent", () -> ClientConfig.preloadHeapCeilingPercent, 5, 80, v -> ClientConfig.preloadHeapCeilingPercent = v);
        integer("preload_idle_release", "preloadIdleReleaseMinutes", () -> ClientConfig.preloadIdleReleaseMinutes, 0, 1440, v -> ClientConfig.preloadIdleReleaseMinutes = v);
        group("disk");
        toggle("mesh_disk_cache", "vehicleMeshDiskCache", () -> ClientConfig.vehicleMeshDiskCache, v -> ClientConfig.vehicleMeshDiskCache = v);
        integer("mesh_cache_max", "vehicleMeshCacheMaxMb", () -> ClientConfig.vehicleMeshCacheMaxMb, 64, 65536, v -> ClientConfig.vehicleMeshCacheMaxMb = v);
    }

    private void legacy() {
        page("legacy");
        group("conversion");
        reloadToggle("vanilla_vehicle", "vanillaVehicleMode", () -> ClientConfig.vanillaVehicleMode, v -> {
            ClientConfig.vanillaVehicleMode = v;
            ClientConfig.applyVanillaVehicleMode();
        });
        vehicleToggle("builtin_gangway", "builtinGangway", () -> ClientConfig.builtinGangway, v -> ClientConfig.builtinGangway = v);
        vehicleToggle("gangway_all_cars", "forceGangwayOnAllCars", () -> ClientConfig.forceGangwayOnAllCars, v -> ClientConfig.forceGangwayOnAllCars = v);
        vehicleToggle("close_coupling_gap", "closeCouplingGap", () -> ClientConfig.closeCouplingGap, v -> ClientConfig.closeCouplingGap = v);
        vehicleToggle("legacy_variation_filter", "legacyVariationCarFilter", () -> ClientConfig.legacyVariationCarFilter, v -> ClientConfig.legacyVariationCarFilter = v);
        vehicleToggle("legacy_bogies_ends", "legacyBogiesAtCarEnds", () -> ClientConfig.legacyBogiesAtCarEnds, v -> ClientConfig.legacyBogiesAtCarEnds = v);
        vehicleToggle("legacy_doorways", "legacyDoorways", () -> ClientConfig.legacyDoorways, v -> ClientConfig.legacyDoorways = v);
        vehicleToggle("legacy_walkways", "legacyWalkways", () -> ClientConfig.legacyWalkways, v -> ClientConfig.legacyWalkways = v);
        vehicleToggle("mirror_doorways", "mirrorReversedDoorways", () -> ClientConfig.mirrorReversedDoorways, v -> ClientConfig.mirrorReversedDoorways = v);
        vehicleToggle("legacy_end_priority", "legacyEndCarPriority", () -> ClientConfig.legacyEndCarPriority, v -> ClientConfig.legacyEndCarPriority = v);
        group("compatibility");
        reloadToggle("auto_gangway_policy", "autoGangwayPolicy", () -> ClientConfig.autoGangwayPolicy, v -> ClientConfig.autoGangwayPolicy = v);
        decimal("legacy_coupling_gap", "legacyCouplingGap", () -> ClientConfig.legacyCouplingGap, 0, 4, v -> {
            ClientConfig.legacyCouplingGap = v;
            markReload();
        });
        reloadToggle("legacy_plug_doors", "fixLegacyPlugDoorX", () -> ClientConfig.fixLegacyPlugDoors, v -> ClientConfig.fixLegacyPlugDoors = v);
        option("legacy_flipped", "legacyFlippedPositionFix", ConfigWidgets.choice(() -> ClientConfig.legacyFlippedPositionFix,
            FLIPPED_MODES, labels(PREFIX + "legacy_flipped.", FLIPPED_MODES), value -> {
                ClientConfig.legacyFlippedPositionFix = value;
                markReload();
            }));
        group("packs");
        reloadToggle("legacy_default_texture", "legacyDefaultTextureFallback", () -> ClientConfig.legacyDefaultTextureFallback, v -> ClientConfig.legacyDefaultTextureFallback = v);
        reloadToggle("legacy_pack_formats", "acceptLegacyPackFormats", () -> ClientConfig.acceptLegacyPackFormats, v -> ClientConfig.acceptLegacyPackFormats = v);
        reloadToggle("legacy_takeover", "legacyVehicleTakeover", () -> ClientConfig.legacyVehicleTakeover, v -> ClientConfig.legacyVehicleTakeover = v);
    }

    private void diagnostics() {
        page("diagnostics");
        group("diagnostics");
        toggle("renderdiag", "enableRenderDiagnostics", () -> ClientConfig.enableRenderDiagnostics, v -> ClientConfig.enableRenderDiagnostics = v);
        toggle("scriptdebugoverlay", "scriptDebugOverlay", () -> ClientConfig.scriptDebugOverlay, v -> ClientConfig.scriptDebugOverlay = v);
        toggle("trace_doors", "traceDoorSides", () -> ClientConfig.traceDoorSides, v -> ClientConfig.traceDoorSides = v);
        toggle("trace_station", "traceStationTiming", () -> ClientConfig.traceStationTiming, v -> ClientConfig.traceStationTiming = v);
        reloadToggle("report_missing_packs", "reportMissingResourcePacks", () -> ClientConfig.reportMissingResourcePacks, v -> ClientConfig.reportMissingResourcePacks = v);
    }

    private void scripts() {
        page("scripts");
        group("engine");
        option("script_engine", "scriptEngine", ConfigWidgets.choice(() -> ClientConfig.scriptEngine, ENGINES,
            labels(PREFIX + "script_engine.", ENGINES), value -> {
                ClientConfig.scriptEngine = value;
                markReload();
            }));
        index.add(CLIENT, "scriptEngineOverrides", t(PREFIX + "engine_overrides"), t(PREFIX + "engine_overrides.description"),
            "rhino graal", true, this::addOverride);
        final String[] engines = {t(PREFIX + "remove_override"), "Rhino", "GraalJS"};
        for (final Map.Entry<String, String> entry : ScriptEnginePolicy.snapshot().entrySet()) {
            final String pattern = entry.getKey();
            index.add(CLIENT, "scriptEngineOverrides." + pattern, pattern, "", entry.getValue(), false,
                ConfigWidgets.choice(entry::getValue, ENGINES, engines,
                    value -> override(pattern, ScriptEngineType.fromString(value))));
        }
        index.group(t("gui.rte.custom_config.editable"));
        if (customKeys.isEmpty()) {
            index.add(CLIENT, "custom", t("gui.rte.custom_config.null"), "", "", false, () -> ImGui.textDisabled("—"));
        }
        for (final String key : customKeys) {
            final ConfigResponder responder = responders.get(key);
            final String title = ImGuiWidgets.responderName(responder, key);
            index.add(CLIENT, "custom." + key, title, responder == null ? t(PREFIX + "unregistered") : "", "", false, () -> {
                final Map<String, String> configs = ClientConfig.getCustomConfigs();
                if (responder == null) {
                    ImGui.pushTextWrapPos();
                    ImGui.textUnformatted(configs.getOrDefault(key, ""));
                    ImGui.popTextWrapPos();
                } else {
                    ImGui.pushItemWidth(-1);
                    if (ImGuiWidgets.drawResponder("client_cfg", key, configs, responder, "")) {
                        changed = true;
                    }
                    ImGui.popItemWidth();
                }
            });
        }
    }

    private void addOverride() {
        final boolean narrow = ImGui.getContentRegionAvailX() < RteImGuiHost.scaled(340);
        ImGui.setNextItemWidth(narrow ? -1 : -RteImGuiHost.scaled(175));
        ImGui.inputTextWithHint("###override_pattern", t(PREFIX + "engine_overrides.pattern"), overridePattern);
        if (!narrow) ImGui.sameLine();
        ImGui.setNextItemWidth(RteImGuiHost.scaled(112));
        ImGui.combo("###override_engine", overrideEngine, OVERRIDE_ENGINES);
        ImGui.sameLine();
        ImGui.beginDisabled(overridePattern.get().isBlank());
        if (ImGui.button("+###override_add", RteImGuiHost.scaled(38), 0)) {
            override(overridePattern.get().trim(), ScriptEngineType.fromString(OVERRIDE_ENGINES[overrideEngine.get()]));
            overridePattern.set("");
        }
        ImGui.endDisabled();
    }

    private void override(String pattern, ScriptEngineType type) {
        ScriptEnginePolicy.set(pattern, type);
        markReload();
        invalidate();
    }

    private void compatibility() {
        page("compat");
        group("conflicts");
        toggle("prompt", "compatAsked", () -> !ClientConfig.compatAsked, v -> ClientConfig.compatAsked = !v);
        for (final Domain domain : Domain.values()) {
            final String title = t("gui.rte.compat.domain." + domain.key);
            final String key = "compat." + domain.key;
            final boolean scripted = domain == Domain.SCRIPT_VEHICLE || domain == Domain.SCRIPT_EYECANDY;
            final String[] owners = scripted ? new String[]{"dedupe", "both", "other"} : new String[]{"rte", "other"};
            final String[] overrides = scripted ? new String[]{"", "dedupe", "both", "other"} : new String[]{"", "rte", "other"};
            index.group(title);
            final String aliases = String.join(" ", domain.rivals());
            index.add(CLIENT, key, t(PREFIX + "default_owner"), t("gui.rte.compat.domain." + domain.key + ".desc"),
                aliases, false, ConfigWidgets.choice(() -> CompatArbiter.ownerOf(domain), owners, labels("gui.rte.compat.owner.", owners),
                    owner -> {
                        CompatArbiter.setDefaultOwner(domain, owner);
                        ownerChanged();
                    }));
            for (final String rival : domain.rivals()) {
                final String[] choices = labels("gui.rte.compat.owner.", overrides);
                choices[0] = t(PREFIX + "inherit");
                final String mod = t("gui.rte.compat.mod." + rival);
                final boolean legacy = domain == Domain.SCRIPT_VEHICLE && rival.equals(CompatArbiter.MOD_JCM);
                index.add(CLIENT, key + "@" + rival, mod, legacy ? t(PREFIX + "jcm_alias") : "",
                    legacy ? "jcmJsChoice" : "", false, ConfigWidgets.choice(() -> CompatArbiter.overrideOf(domain, rival),
                        overrides, choices, owner -> {
                            if (owner.isEmpty()) {
                                CompatArbiter.clearOverride(domain, rival);
                            } else {
                                CompatArbiter.setOwner(domain, rival, owner);
                            }
                            ownerChanged();
                        }));
            }
        }
    }

    private void ownerChanged() {
        CompatArbiter.syncVehicleChoiceToLegacy();
        ClientConfig.compatAsked = true;
        markReload();
    }

    private void page(String name) {
        index.page(name, t(PREFIX + "tab." + name));
    }

    private void group(String name) {
        index.group(t(PREFIX + "group." + name));
    }

    private void option(String name, String key, Runnable control) {
        final String label = PREFIX + name;
        final String aliases = switch (key) {
            case "shaderCompatMode" -> "enableOptimization";
            case "fixLegacyPlugDoorX" -> "fixLegacyPlugDoors";
            default -> name;
        };
        final boolean available = ClientOptionSupport.available(key, net.minecraft.SharedConstants.getCurrentVersion().getName());
        index.add(CLIENT, key, t(label), I18n.exists(label + ".description") ? t(label + ".description") : "",
            aliases, false, available ? control : () -> ImGui.textDisabled(t(PREFIX + "unavailable")));
    }

    private void toggle(String name, String key, BooleanSupplier get, Consumer<Boolean> set) {
        option(name, key, ConfigWidgets.toggle(get, value -> {
            set.accept(value);
            changed = true;
        }));
    }

    private void reloadToggle(String name, String key, BooleanSupplier get, Consumer<Boolean> set) {
        option(name, key, reloading(get, set));
    }

    private void vehicleToggle(String name, String key, BooleanSupplier get, Consumer<Boolean> set) {
        final Runnable control = reloading(get, set);
        option(name, key, () -> {
            ImGui.beginDisabled(ClientConfig.vanillaVehicleMode);
            control.run();
            ImGui.endDisabled();
        });
    }

    private Runnable reloading(BooleanSupplier get, Consumer<Boolean> set) {
        return ConfigWidgets.toggle(get, value -> {
            set.accept(value);
            markReload();
        });
    }

    private void integer(String name, String key, IntSupplier get, int min, int max, IntConsumer set) {
        option(name, key, ConfigWidgets.integer(get, min, max, value -> {
            set.accept(value);
            changed = true;
        }));
    }

    private void reloadInteger(String name, String key, IntSupplier get, int min, int max, IntConsumer set) {
        integer(name, key, get, min, max, value -> {
            set.accept(value);
            markReload();
        });
    }

    private void decimal(String name, String key, DoubleSupplier get, double min, double max, DoubleConsumer set) {
        option(name, key, ConfigWidgets.decimal(get, min, max, value -> {
            set.accept(value);
            changed = true;
        }));
    }

    private void sizeChoice(String name, String key, IntSupplier get, String[] sizes, IntConsumer set) {
        final String current = String.valueOf(get.getAsInt());
        String[] values = sizes;
        if (!Arrays.asList(sizes).contains(current)) {
            values = Arrays.copyOf(sizes, sizes.length + 1);
            values[sizes.length] = current;
        }
        final String[] labels = values.clone();
        labels[0] = t(PREFIX + name + ".off");
        option(name, key, ConfigWidgets.choice(() -> String.valueOf(get.getAsInt()), values, labels, value -> {
            set.accept(Integer.parseInt(value));
            markReload();
        }));
    }

    private static String[] labels(String prefix, String[] values) {
        return Arrays.stream(values).map(value -> value.isEmpty() ? "" : t(prefix + value)).toArray(String[]::new);
    }

    private static void reloadLevelRenderer() {
        final Minecraft client = Minecraft.getInstance();
        if (client.level != null) {
            client.levelRenderer.allChanged();
        }
    }
}
