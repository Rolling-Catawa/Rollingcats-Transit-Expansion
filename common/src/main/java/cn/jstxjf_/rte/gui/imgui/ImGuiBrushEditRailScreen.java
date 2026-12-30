package cn.jstxjf_.rte.gui.imgui;

import cn.jstxjf_.rte.block.BlockDirectNode;
import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.data.RailGeometryAnalysis;
import cn.jstxjf_.rte.gui.DirectNodeScreen;
import cn.jstxjf_.rte.gui.RailPathEditorScreen;
import cn.jstxjf_.rte.network.PacketReplaceRailNode;
import cn.jstxjf_.rte.network.PacketUpdateRail;
import cn.jstxjf_.rte.render.PreviewMetrics;
import cn.jstxjf_.rte.util.NodeCompromise;
import cn.jstxjf_.rte.util.RailBrushHelper;
import cn.jstxjf_.rte.util.CurveHeightProfile;
import cn.jstxjf_.rte.util.RailCollisionManager;
import cn.jstxjf_.rte.util.RailRebuildHelper;
import cn.jstxjf_.rte.util.RailVerticalProfile;
import cn.jstxjf_.rte.util.TrackUnits;
import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImFloat;
import imgui.type.ImInt;
import imgui.type.ImString;
import net.minecraft.network.chat.Component;
import org.mtr.core.data.Rail;
import org.mtr.core.data.TransportMode;
import net.minecraft.core.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import cn.jstxjf_.rte.data.RailModelProperties;
import cn.jstxjf_.rte.data.RailModelRegistry;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ImGuiBrushEditRailScreen extends ImGuiScreenBase {

    private Rail pickedRail;
    private final BlockPos posStart;
    private final BlockPos posEnd;
    private RailExtraSupplier railExtra;
    private final boolean direct;
    private CompoundTag railTag = new CompoundTag();
    private boolean railChanged;
    private final org.mtr.mapping.holder.Screen mtrParent;

    private final ImInt openingDirection = new ImInt(0);
    private final ImString railType = new ImString(64);
    private final ImFloat verticalCurveRadius = new ImFloat(0);
    private final ImInt verticalCurvePlacement = new ImInt(RailVerticalProfile.BOTH_ENDS);
    private final ImInt speedLimitKph = new ImInt(0);
    private final ImFloat collisionWidth = new ImFloat(3F);
    private final ImFloat collisionHeight = new ImFloat(0.25F);
    private final ImFloat collisionLength = new ImFloat(0.75F);
    private final ImFloat collisionSpacing = new ImFloat(0.5F);
    private final ImFloat collisionYOffset = new ImFloat(-0.25F);
    private final ImFloat collisionSideOffset = new ImFloat(0F);
    private final ImString collisionColumns = new ImString(256);
    private final java.util.List<float[]> rollNodes = new java.util.ArrayList<>();
    private static final double LARGEST_SHOWN_RADIUS = 1E6;
    private final double[][] compromiseInputs = new double[2][];
    private final double[] compromiseGrades = new double[2];
    private final float[] rollOffset = new float[1];
    private int rollSelected = -1;
    private boolean rollLoaded;

    public ImGuiBrushEditRailScreen(Rail pickedRail, BlockPos posStart, BlockPos posEnd, org.mtr.mapping.holder.Screen mtrParent, boolean direct) {
        super(Component.translatable(direct ? "gui.rte.rail_edit.title" : "gui.rte.brush_edit_rail.title"), mtrParent == null ? null : mtrParent.data);
        this.pickedRail = pickedRail;
        this.posStart = posStart;
        this.posEnd = posEnd;
        this.railExtra = ((Object) pickedRail) instanceof RailExtraSupplier extra ? extra : null;
        this.mtrParent = mtrParent;
        this.direct = direct;
        if (direct) {
            railTag = readRail(railExtra);
        }
        loadInputs();
    }

    private void loadInputs() {
        final CompoundTag brushTag = brushTag();
        openingDirection.set(brushTag.getInt("OpeningDirection"));
        railType.set(brushTag.contains("RailType") ? brushTag.getString("RailType") : RailRebuildHelper.getStoredOrInferredRailTypeName(pickedRail));
        verticalCurveRadius.set(brushTag.contains("VerticalCurveRadius") ? brushTag.getFloat("VerticalCurveRadius") : (railExtra != null ? railExtra.getVerticalCurveRadius() : 0f));
        verticalCurvePlacement.set(RailVerticalProfile.sanitize(brushTag.contains("VerticalCurvePlacement") ? brushTag.getInt("VerticalCurvePlacement") : railExtra != null ? railExtra.getVerticalCurvePlacement() : RailVerticalProfile.BOTH_ENDS));
        speedLimitKph.set(brushTag.contains("SpeedLimitKph") ? brushTag.getInt("SpeedLimitKph") : RailRebuildHelper.getStoredOrCurrentSpeedLimitKph(pickedRail));
        collisionWidth.set(brushTag.contains("CollisionWidth") ? brushTag.getFloat("CollisionWidth") : railExtra != null ? railExtra.getCollisionWidth() : 3F);
        collisionHeight.set(brushTag.contains("CollisionHeight") ? brushTag.getFloat("CollisionHeight") : railExtra != null ? railExtra.getCollisionHeight() : 0.25F);
        collisionLength.set(brushTag.contains("CollisionLength") ? brushTag.getFloat("CollisionLength") : railExtra != null ? railExtra.getCollisionLength() : 0.75F);
        collisionSpacing.set(brushTag.contains("CollisionSpacing") ? brushTag.getFloat("CollisionSpacing") : railExtra != null ? railExtra.getCollisionSpacing() : 0.5F);
        collisionYOffset.set(brushTag.contains("CollisionYOffset") ? brushTag.getFloat("CollisionYOffset") : railExtra != null ? railExtra.getCollisionYOffset() : -0.25F);
        collisionSideOffset.set(brushTag.contains("CollisionSideOffset") ? brushTag.getFloat("CollisionSideOffset") : railExtra != null ? railExtra.getCollisionSideOffset() : 0F);
        collisionColumns.set(brushTag.contains("CollisionColumns") ? brushTag.getString("CollisionColumns") : RailCollisionManager.getColumns(railExtra));
    }

    private CompoundTag brushTag() {
        if (direct) {
            return railTag;
        }
        final CompoundTag tag = RailBrushHelper.getBrushTag();
        return tag == null ? new CompoundTag() : tag;
    }

    private void followClientRail() {
        final Rail current = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        if (current != pickedRail && ((Object) current) instanceof RailExtraSupplier extra) {
            pickedRail = current;
            railExtra = extra;
            railChanged = true;
        }
        if (railChanged && !ImGui.isAnyItemActive()) {
            railChanged = false;
            if (direct) {
                railTag = readRail(railExtra);
                loadInputs();
            }
            if (rollLoaded && !rollMatchesRail()) {
                rollLoaded = false;
            }
        }
    }

    private boolean rollMatchesRail() {
        final Map<Double, Float> stored = railExtra.getRollAngleMap();
        if (stored.size() != rollNodes.size() || Math.abs(rollOffset[0] - railExtra.getRollingOffset()) > 1E-4F) {
            return false;
        }
        for (final Map.Entry<Double, Float> entry : stored.entrySet()) {
            if (rollNodes.stream().noneMatch(node -> Math.abs(node[0] - entry.getKey()) < 0.01 && Math.abs(node[1] - entry.getValue()) < 1E-4)) {
                return false;
            }
        }
        return true;
    }

    private boolean applies(String label, String id, boolean enabled, Runnable toggle) {
        if (direct) {
            return true;
        }
        if (ImGui.checkbox(t(label) + "###" + id, enabled)) {
            toggle.run();
        }
        return enabled;
    }

    @Override
    protected void init() {
        super.init();
        if (rte$openSnapshot == null) {
            rte$openSnapshot = rte$snapshotOfBrush();
        }
    }

    @Override
    protected void buildWindow() {
        ImGui.setNextWindowSize(RteImGuiHost.scaled(600), RteImGuiHost.scaled(640), ImGuiCond.FirstUseEver);
        ImGui.begin(title.getString() + (direct ? "###rte_rail_edit" : "###rte_brush_edit"));
        followClientRail();

        drawNodeSection();
        drawRatingSection();
        drawToolsSection();
        ImGui.separator();
        ImGui.textDisabled(t(direct ? "gui.rte.rail_edit.hint" : "gui.rte.brush_edit_rail.brush_hint"));
        drawBrushSection();
        drawCustomConfigSection();
        drawTrainTriggerSection();
        RailScriptEditorPanel.drawSection(pickedRail);

        ImGui.separator();
        {
            final CompoundTag bt = brushTag();
            final boolean has = bt.contains("RenderReversed");
            final imgui.type.ImBoolean mirror = new imgui.type.ImBoolean(has && bt.getBoolean("RenderReversed"));
            if (ImGui.checkbox(t("gui.rte.brush_edit_rail.mirror_direction") + "###brush_mirror", mirror)) {
                rte$updateBrushTag(tag -> tag.putBoolean("RenderReversed", mirror.get()));
            }
            if (has && !direct) {
                ImGui.sameLine();
            }
            if (has && !direct && ImGui.button(t("gui.rte.brush_edit_rail.reset") + "###brush_mirror_reset")) {
                rte$updateBrushTag(tag -> tag.remove("RenderReversed"));
            }
        }
        if (!direct) {
            drawBrushButtons();
        }
        ImGui.separator();
        if (ImGui.button(t(direct ? "gui.rte.imgui.back" : "gui.rte.imgui.apply_and_back") + "###brush_apply")) {
            onClose();
        }
        ImGui.end();
        RailScriptEditorPanel.drawWindow();
    }

    private void drawBrushButtons() {
        ImGui.separator();
        if (ImGui.button(t("gui.rte.brush_edit_rail.pick_from_rail") + "###brush_pick")) {
            rte$pickFromRail();
        }
        ImGui.sameLine();
        if (ImGui.button(t("gui.rte.brush_edit_rail.clear_brush") + "###brush_clear")) {
            rte$updateBrushTag(tag -> {
                for (final String key : new String[]{"ModelKey", "ModelKeys", "VerticalCurveRadius", "VerticalCurvePlacement", "RollAngleMap",
                    "RollingOffset", "RailType", "SpeedLimitKph", "OpeningDirection", "RenderReversed",
                    "CollisionEnabled", "CollisionWidth", "CollisionHeight", "CollisionLength", "CollisionSpacing",
                    "CollisionYOffset", "CollisionSideOffset", "CollisionColumns"}) {
                    tag.remove(key);
                }
            });
        }
    }

    private void drawNodeSection() {
        final net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        final Object blockEntity = client.level.getBlockEntity(posStart);
        if (blockEntity instanceof BlockDirectNode.BlockEntityDirectNode directNode) {
            if (ImGui.button(t("gui.rte.brush_edit_rail.adjust_angle") + "###brush_adjust_angle")) {
                client.setScreen(DirectNodeScreen.createScreen(directNode, () -> reopen(), this::rebuildPickedRailFromWorldNodes));
            }
        } else if (pickedRail.getTransportMode() == TransportMode.TRAIN) {
            final net.minecraft.world.level.block.state.BlockState startState = client.level.getBlockState(posStart);
            if (cn.jstxjf_.rte.bridge.MtrBridge.isNode(startState)) {
                if (ImGui.button(t("gui.rte.brush_edit_rail.switch_to_direct_node") + "###brush_to_direct")) {
                    PacketReplaceRailNode.sendUpdateC2S(client.level, posStart, startState, this::reopen);
                }
            }
        }

        if (railExtra != null && posStart != null && posEnd != null) {
            ImGui.sameLine();
            final String pathModeKey = switch (railExtra.getPathMode()) {
                case RailExtraSupplier.PATH_MODE_AUTO_BEZIER -> "tooltip.rte.rail.path_mode.bezier";
                case RailExtraSupplier.PATH_MODE_MANUAL_BEZIER -> "tooltip.rte.rail.path_mode.manual_bezier";
                case RailExtraSupplier.PATH_MODE_CURVE_FITTING -> "tooltip.rte.rail.path_mode.fitting";
                default -> "tooltip.rte.rail.path_mode.original";
            };
            if (ImGui.button(t("gui.rte.brush_edit_rail.path_mode", t(pathModeKey)) + "###brush_path_mode")) {
                final org.mtr.mapping.holder.Screen pathEditorScreen = RailPathEditorScreen.createScreen(
                    posStart, posEnd, pickedRail,
                    () -> new org.mtr.mapping.holder.Screen(reopen()));
                if (pathEditorScreen != null) {
                    net.minecraft.client.Minecraft.getInstance().setScreen(pathEditorScreen.data);
                }
            }
        }
    }

    private void drawRatingSection() {
        final RailGeometryAnalysis.Analysis analysis = RailGeometryAnalysis.analyze(pickedRail);
        if (analysis == null) {
            return;
        }
        final float[] color = switch (analysis.rating()) {
            case RailGeometryAnalysis.RATING_GREEN -> new float[]{0.35f, 0.9f, 0.4f};
            case RailGeometryAnalysis.RATING_YELLOW -> new float[]{0.95f, 0.85f, 0.3f};
            default -> new float[]{0.95f, 0.35f, 0.3f};
        };
        final String ratingKey = switch (analysis.rating()) {
            case RailGeometryAnalysis.RATING_GREEN -> "gui.rte.rail_rating.green";
            case RailGeometryAnalysis.RATING_YELLOW -> "gui.rte.rail_rating.yellow";
            default -> "gui.rte.rail_rating.red";
        };
        ImGui.textColored(color[0], color[1], color[2], 1f, "● " + t(ratingKey));
        ImGui.sameLine();
        ImGui.text(String.format(Locale.ROOT, " %.1f m | R min %s m | %.1f‰ | %.0f km/h",
            analysis.lengthMeters(),
            analysis.minRadiusMeters() == null ? "∞" : String.format(Locale.ROOT, "%.0f", analysis.minRadiusMeters()),
            analysis.maxGradePermille(), analysis.suggestedSpeedKph()));
        final double[] straights = analysis.minRadiusMeters() == null || railExtra == null ? null : cn.jstxjf_.rte.data.RailAngleExtra.straightEnds(pickedRail);
        if (straights != null) {
            ImGui.textDisabled(t("gui.rte.rail_straight_nodes",
                nodeText(railExtra.getExtraPosition1()), PreviewMetrics.metres(straights[0]),
                nodeText(railExtra.getExtraPosition2()), PreviewMetrics.metres(straights[1])));
            if (ImGui.isItemHovered()) {
                ImGui.setTooltip(t("gui.rte.rail_straight_ends.hint"));
            }
        }
    }

    private static String nodeText(org.mtr.core.data.Position node) {
        return node == null ? "?" : node.getX() + ", " + node.getY() + ", " + node.getZ();
    }

    private void drawToolsSection() {
        if (railExtra != null && posStart != null && posEnd != null && pickedRail.getTransportMode() == TransportMode.TRAIN) {
            if (ImGui.button(t("gui.rte.rail_shape_tools") + "###brush_shape_tools")) {
                net.minecraft.client.Minecraft.getInstance().setScreen(new ImGuiShapeToolsScreen(pickedRail, posStart, posEnd, this));
            }
        }
    }

    private void drawBrushSection() {
        final CompoundTag brushTag = brushTag();

        if (railExtra != null) {
            final boolean enabled = brushTag.contains("OpeningDirection");
            if (applies("gui.rte.brush_edit_rail.enable_opening_direction", "brush_od_toggle", enabled, () -> {
                rte$updateBrushTag(tag -> {
                    if (!enabled) {
                        tag.putInt("OpeningDirection", railExtra.getOpeningDirection());
                    } else {
                        tag.remove("OpeningDirection");
                    }
                });
                openingDirection.set(railExtra.getOpeningDirection());
            })) {
                final int[] holder = {openingDirection.get()};
                if (ImGui.sliderInt(t("gui.rte.brush_edit_rail.opening_direction") + "###brush_od", holder, 0, 3)) {
                    openingDirection.set(holder[0]);
                    rte$updateBrushTag(tag -> tag.putInt("OpeningDirection", holder[0]));
                }
                if (ImGui.isItemHovered()) {
                    ImGui.setTooltip(t("gui.rte.brush_edit_rail.opening_direction_tooltip"));
                }
            }
        }

        final boolean railTypeEnabled = brushTag.contains("RailType");
        if (applies("gui.rte.brush_edit_rail.enable_rail_type", "brush_rt_toggle", railTypeEnabled, () ->
            rte$updateBrushTag(tag -> {
                if (!railTypeEnabled) {
                    tag.putString("RailType", railType.get());
                } else {
                    tag.remove("RailType");
                }
            }))) {
            final boolean valid = RailRebuildHelper.isRailTypeValid(railType.get());
            if (!valid) {
                ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, 0.95f, 0.35f, 0.3f, 1f);
            }
            if (ImGui.inputText(t("gui.rte.brush_edit_rail.rail_type") + "###brush_rt", railType) && RailRebuildHelper.isRailTypeValid(railType.get())) {
                rte$updateBrushTag(tag -> tag.putString("RailType", railType.get()));
            }
            if (!valid) {
                ImGui.popStyleColor();
                ImGui.textColored(0.95f, 0.35f, 0.3f, 1f, t("gui.rte.brush_edit_rail.rail_type_error"));
            }
        }

        final boolean modelKeyEnabled = brushTag.contains("ModelKey") || brushTag.contains("ModelKeys");
        final String modelKey = normalizeModelKey(railExtra != null ? railExtra.getModelKey() : "");
        if (applies("gui.rte.brush_edit_rail.enable_model_key", "brush_mk_toggle", modelKeyEnabled, () -> {
            if (!modelKeyEnabled) {
                final java.util.List<String> railKeys = railExtra != null ? new java.util.ArrayList<>(railExtra.getModelKeys()) : new java.util.ArrayList<>();
                if (railKeys.isEmpty() && !modelKey.isEmpty()) {
                    railKeys.add(modelKey);
                }
                rte$updateBrushTag(tag -> {
                    tag.putString("ModelKeys", RailBrushHelper.joinModelKeys(railKeys));
                    tag.putString("ModelKey", railKeys.isEmpty() ? "" : railKeys.get(0));
                });
            } else {
                rte$updateBrushTag(tag -> {
                    tag.remove("ModelKey");
                    tag.remove("ModelKeys");
                });
            }
        })) {
            if (direct) {
                ImGui.text(t("gui.rte.rail_edit.model"));
            }
            final java.util.List<String> stored = rte$brushModelKeys(brushTag);

            if (stored.isEmpty()) {
                ImGui.text(t("gui.rte.brush_edit_rail.present", "Default"));
            } else {
                for (int i = 0; i < stored.size(); i++) {
                    final String key = stored.get(i);
                    final RailModelProperties properties = RailModelRegistry.getProperty(key);
                    final String displayName = properties != null && properties.name != null
                        && !properties.name.getString().isEmpty() ? properties.name.getString() : key;
                    ImGui.text((i == 0 ? "  " : "+ ") + displayName);
                    ImGui.sameLine();
                    if (ImGui.button(t("gui.rte.brush_edit_rail.model_remove") + "###brush_mk_del_" + i)) {
                        final java.util.List<String> next = new java.util.ArrayList<>(stored);
                        next.remove(i);
                        rte$applyModelKeys(next);
                        break;
                    }
                }
            }

            if (ImGui.button(t("gui.rte.imgui.select") + "###brush_mk_select")) {
                rte$openModelPicker(stored, true);
            }
            ImGui.sameLine();
            if (ImGui.button(t("gui.rte.brush_edit_rail.model_add") + "###brush_mk_add")) {
                rte$openModelPicker(stored, false);
            }
            ImGui.textDisabled(t("gui.rte.brush_edit_rail.model_add.hint"));
        }

        final boolean vcrEnabled = brushTag.contains("VerticalCurveRadius");
        if (applies("gui.rte.brush_edit_rail.enable_vertical_curve_radius", "brush_vcr_toggle", vcrEnabled, () ->
            rte$updateBrushTag(tag -> {
                if (!vcrEnabled) {
                    tag.putFloat("VerticalCurveRadius", verticalCurveRadius.get());
                    tag.putInt("VerticalCurvePlacement", verticalCurvePlacement.get());
                } else {
                    tag.remove("VerticalCurveRadius");
                    tag.remove("VerticalCurvePlacement");
                }
            }))) {
            if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.vertical_curve_radius") + "###brush_vcr", verticalCurveRadius)) {
                rte$updateBrushTag(tag -> tag.putFloat("VerticalCurveRadius", verticalCurveRadius.get()));
            }
            if (!bezierRail() && ImGui.combo(t("gui.rte.brush_edit_rail.vertical_curve_placement") + "###brush_vcp", verticalCurvePlacement, verticalPlacementLabels())) {
                rte$updateBrushTag(tag -> tag.putInt("VerticalCurvePlacement", verticalCurvePlacement.get()));
            }
            for (final String line : verticalValueLines(verticalCurveRadius.get())) {
                ImGui.textDisabled(line);
            }
        }
        drawNodeGrades();

        if (railExtra != null) {
            final boolean speedEnabled = brushTag.contains("SpeedLimitKph");
            if (applies("gui.rte.brush_edit_rail.enable_speed_limit", "brush_sl_toggle", speedEnabled, () ->
                rte$updateBrushTag(tag -> {
                    if (!speedEnabled) {
                        tag.putInt("SpeedLimitKph", speedLimitKph.get());
                    } else {
                        tag.remove("SpeedLimitKph");
                    }
                }))) {
                if (ImGui.inputInt(t("gui.rte.brush_edit_rail.speed_limit_kph") + "###brush_sl", speedLimitKph)) {
                    final int value = Math.max(0, speedLimitKph.get());
                    speedLimitKph.set(value);
                    rte$updateBrushTag(tag -> tag.putInt("SpeedLimitKph", value));
                }
            }

            drawCollisionEditor(brushTag);

            final boolean rollEnabled = brushTag.contains("RollAngleMap");
            if (direct) {
                ImGui.text(t("gui.rte.rail_edit.roll"));
            }
            final boolean rollShown = applies("gui.rte.brush_edit_rail.enable_roll_angle", "brush_ra_toggle", rollEnabled, () -> {
                rte$updateBrushTag(tag -> {
                    if (!rollEnabled) {
                        tag.putString("RollAngleMap", cn.jstxjf_.rte.util.DoubleFloatMapSerializer.serializeToString(getNormalizedRollAngleMap()));
                        tag.putFloat("RollingOffset", railExtra.getRollingOffset());
                    } else {
                        tag.remove("RollAngleMap");
                        tag.remove("RollingOffset");
                    }
                });
                rollLoaded = false;
            });
            ImGui.sameLine();
            if (ImGui.button(t("gui.rte.brush_edit_rail.roll_set_clear") + "###brush_ra_setclear")) {
                rte$updateBrushTag(tag -> {
                    tag.putString("RollAngleMap", "");
                    tag.putFloat("RollingOffset", 0f);
                });
                rollNodes.clear();
                rollSelected = -1;
                rollOffset[0] = 0f;
                rollLoaded = true;
            }
            if (ImGui.isItemHovered()) {
                ImGui.setTooltip(t("gui.rte.brush_edit_rail.roll_set_clear_tooltip"));
            }
            if (rollShown) {
                drawRollEditor();
            }
        }
    }

    private void drawCustomConfigSection() {
        if (railExtra == null) {
            return;
        }
        final Map<String, String> customConfigs = railExtra.getCustomConfigs();
        final Map<String, cn.jstxjf_.rte.data.ConfigResponder> responders = railExtra.getCustomResponders();
        if (responders == null || responders.isEmpty()) {
            return;
        }
        ImGui.separator();
        ImGuiWidgets.drawResponders("brush_custom", customConfigs, responders);
    }

    private final java.util.List<ImString[]> triggerRows = new java.util.ArrayList<>();
    private boolean triggerRowsLoaded;

    private void drawTrainTriggerSection() {
        if (railExtra == null) {
            return;
        }
        if (!triggerRowsLoaded) {
            triggerRowsLoaded = true;
            for (final Map.Entry<String, String> entry : new java.util.TreeMap<>(railExtra.getCustomConfigs()).entrySet()) {
                if (cn.jstxjf_.rte.data.RailTrainTriggers.isTriggerKey(entry.getKey())) {
                    triggerRows.add(triggerRow(entry.getKey().substring(cn.jstxjf_.rte.data.RailTrainTriggers.PREFIX.length()), entry.getValue()));
                }
            }
        }
        ImGui.separator();
        if (!ImGui.collapsingHeader(t("gui.rte.rail_trigger.header") + "###rte_rail_trigger")) {
            return;
        }
        ImGui.textWrapped(t("gui.rte.rail_trigger.hint"));
        int removed = -1;
        for (int i = 0; i < triggerRows.size(); i++) {
            final ImString[] row = triggerRows.get(i);
            ImGui.pushID("rail_trigger_" + i);
            ImGui.setNextItemWidth(160);
            ImGui.inputTextWithHint("##key", t("gui.rte.rail_trigger.key"), row[0]);
            ImGui.sameLine();
            ImGui.setNextItemWidth(200);
            ImGui.inputTextWithHint("##value", t("gui.rte.rail_trigger.value"), row[1]);
            ImGui.sameLine();
            if (ImGui.button(t("gui.rte.rail_trigger.remove") + "###remove")) {
                removed = i;
            }
            ImGui.popID();
        }
        if (removed >= 0) {
            triggerRows.remove(removed);
        }
        if (ImGui.button(t("gui.rte.rail_trigger.add") + "###rail_trigger_add")) {
            triggerRows.add(triggerRow("", ""));
        }
        ImGui.sameLine();
        if (ImGui.button(t("gui.rte.rail_trigger.save") + "###rail_trigger_save")) {
            saveTrainTriggers();
        }
    }

    private static ImString[] triggerRow(String key, String value) {
        final ImString keyText = new ImString(64);
        keyText.set(key == null ? "" : key);
        final ImString valueText = new ImString(256);
        valueText.set(value == null ? "" : value);
        return new ImString[]{keyText, valueText};
    }

    private void saveTrainTriggers() {
        final Rail resolved = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        if (resolved == null) {
            return;
        }
        final Map<String, String> configs = new HashMap<>(((RailExtraSupplier) (Object) resolved).getCustomConfigs());
        configs.keySet().removeIf(cn.jstxjf_.rte.data.RailTrainTriggers::isTriggerKey);
        for (final ImString[] row : triggerRows) {
            final String key = row[0].get().trim();
            if (!key.isEmpty()) {
                configs.put(cn.jstxjf_.rte.data.RailTrainTriggers.PREFIX + key, row[1].get());
            }
        }
        ((RailExtraSupplier) (Object) resolved).setCustomConfigs(configs);
        railExtra.setCustomConfigs(new HashMap<>(configs));
        PacketUpdateRail.sendUpdateC2S(resolved);
    }

    private void drawCollisionEditor(CompoundTag brushTag) {
        final boolean apply = brushTag.contains("CollisionEnabled");
        if (!applies("gui.rte.brush_edit_rail.enable_collision", "brush_collision_apply", apply, () ->
            rte$updateBrushTag(tag -> {
                if (apply) {
                    for (final String key : new String[]{"CollisionEnabled", "CollisionWidth", "CollisionHeight",
                        "CollisionLength", "CollisionSpacing", "CollisionYOffset", "CollisionSideOffset", "CollisionColumns"}) {
                        tag.remove(key);
                    }
                } else {
                    tag.putBoolean("CollisionEnabled", railExtra.isCollisionEnabled());
                    tag.putFloat("CollisionWidth", collisionWidth.get());
                    tag.putFloat("CollisionHeight", collisionHeight.get());
                    tag.putFloat("CollisionLength", collisionLength.get());
                    tag.putFloat("CollisionSpacing", collisionSpacing.get());
                    tag.putFloat("CollisionYOffset", collisionYOffset.get());
                    tag.putFloat("CollisionSideOffset", collisionSideOffset.get());
                    tag.putString("CollisionColumns", collisionColumns.get());
                }
            }))) {
            return;
        }

        final boolean enabled = brushTag.getBoolean("CollisionEnabled");
        if (ImGui.checkbox(t("gui.rte.brush_edit_rail.collision_enabled") + "###brush_collision_enabled", enabled)) {
            rte$updateBrushTag(tag -> tag.putBoolean("CollisionEnabled", !enabled));
        }
        if (!enabled) {
            return;
        }

        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_width") + "###brush_collision_width", collisionWidth)) {
            collisionWidth.set(clamp(collisionWidth.get(), 0.05F, 32F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionWidth", collisionWidth.get()));
        }
        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_height") + "###brush_collision_height", collisionHeight)) {
            collisionHeight.set(clamp(collisionHeight.get(), 0.05F, 16F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionHeight", collisionHeight.get()));
        }
        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_length") + "###brush_collision_length", collisionLength)) {
            collisionLength.set(clamp(collisionLength.get(), 0.05F, 16F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionLength", collisionLength.get()));
        }
        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_spacing") + "###brush_collision_spacing", collisionSpacing)) {
            collisionSpacing.set(clamp(collisionSpacing.get(), RailCollisionManager.MIN_SPACING, 16F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionSpacing", collisionSpacing.get()));
        }
        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_y_offset") + "###brush_collision_y", collisionYOffset)) {
            collisionYOffset.set(clamp(collisionYOffset.get(), -32F, 32F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionYOffset", collisionYOffset.get()));
        }
        if (ImGui.inputFloat(t("gui.rte.brush_edit_rail.collision_side_offset") + "###brush_collision_side", collisionSideOffset)) {
            collisionSideOffset.set(clamp(collisionSideOffset.get(), -32F, 32F));
            rte$updateBrushTag(tag -> tag.putFloat("CollisionSideOffset", collisionSideOffset.get()));
        }
        if (ImGui.inputText(t("gui.rte.brush_edit_rail.collision_columns") + "###brush_collision_columns", collisionColumns)) {
            rte$updateBrushTag(tag -> tag.putString("CollisionColumns", collisionColumns.get()));
        }
        ImGui.textDisabled(t("gui.rte.brush_edit_rail.collision_hint"));
    }

    private static float clamp(float value, float min, float max) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : min;
    }

    static String[] verticalPlacementLabels() {
        return new String[]{
            t("gui.rte.brush_edit_rail.vertical_curve_placement.both"),
            t("gui.rte.brush_edit_rail.vertical_curve_placement.low"),
            t("gui.rte.brush_edit_rail.vertical_curve_placement.high")
        };
    }

    private void drawNodeGrades() {
        final Rail current = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        if (!(((Object) current) instanceof RailExtraSupplier extra) || usesBezier(extra) || extra.getExtraPosition1() == null || extra.getExtraPosition2() == null) {
            return;
        }
        ImGui.text(t("gui.rte.brush_edit_rail.node_grade"));
        if (ImGui.isItemHovered()) {
            ImGui.setTooltip(t("gui.rte.brush_edit_rail.node_grade.hint"));
        }
        ImGui.indent();
        drawNodeGrade(current, extra, true);
        drawNodeGrade(current, extra, false);
        ImGui.unindent();
    }

    private void drawNodeGrade(Rail current, RailExtraSupplier extra, boolean atP1) {
        final String id = atP1 ? "1" : "2";
        final org.mtr.core.data.Position node = atP1 ? extra.getExtraPosition1() : extra.getExtraPosition2();
        final double requested = RailExtraSupplier.requestedGradeLeavingNode(extra, atP1);
        final double actual = RailExtraSupplier.gradeLeavingNode(extra, atP1);
        final boolean custom = Double.isFinite(requested);
        if (ImGui.checkbox(node.getX() + ", " + node.getY() + ", " + node.getZ() + "###node_grade_" + id, custom)) {
            applyNodeGrade(current, atP1, custom ? Double.NaN : actual);
        }
        ImGui.sameLine();
        if (custom) {
            final ImFloat typed = new ImFloat((float) (requested * 1000));
            ImGui.setNextItemWidth(ImGui.getFontSize() * 6);
            ImGui.inputFloat("\u2030###node_grade_value_" + id, typed, 0, 0, "%.1f");
            if (ImGui.isItemDeactivatedAfterEdit() && Float.isFinite(typed.get())) {
                applyNodeGrade(current, atP1, Math.max(-RailExtraSupplier.MAX_GRADE, Math.min(RailExtraSupplier.MAX_GRADE, typed.get() / 1000D)));
            }
            ImGui.sameLine();
            final ImFloat typedAngle = new ImFloat((float) TrackUnits.degreesFromPermille(requested * 1000));
            ImGui.setNextItemWidth(ImGui.getFontSize() * 6);
            ImGui.inputFloat("\u00B0###node_grade_angle_" + id, typedAngle, 0, 0, "%.4f");
            if (ImGui.isItemDeactivatedAfterEdit()) {
                final double grade = TrackUnits.permilleFromDegrees(typedAngle.get()) / 1000;
                if (Double.isFinite(grade)) {
                    applyNodeGrade(current, atP1, Math.max(-RailExtraSupplier.MAX_GRADE, Math.min(RailExtraSupplier.MAX_GRADE, grade)));
                }
            }
            ImGui.sameLine();
            ImGui.textDisabled(TrackUnits.degreesMinutesSeconds(typedAngle.get()));
        } else {
            ImGui.textDisabled(permille(actual) + " = " + TrackUnits.degreesMinutesSeconds(TrackUnits.degreesFromPermille(actual * 1000)));
        }
        if (!(RailExtraSupplier.neighborRail(current, atP1) instanceof Rail neighbor) || !(((Object) neighbor) instanceof RailExtraSupplier neighborExtra)) {
            return;
        }
        final boolean neighborAtP1 = RailExtraSupplier.startsAtNode(neighborExtra, node);
        final double continued = -RailExtraSupplier.gradeLeavingNode(neighborExtra, neighborAtP1);
        if (Math.abs(continued - actual) < 5E-5) {
            ImGui.textDisabled(t("gui.rte.brush_edit_rail.node_grade.continuous"));
            drawCompromiseGrade(current, extra, atP1, neighbor, neighborExtra, neighborAtP1, actual);
            return;
        }
        if (ImGui.button(t("gui.rte.brush_edit_rail.node_grade.follow", permille(continued)) + "###node_grade_follow_" + id)) {
            applyNodeGrade(current, atP1, continued);
        }
        if (!usesBezier(neighborExtra)) {
            ImGui.sameLine();
            if (ImGui.button(t("gui.rte.brush_edit_rail.node_grade.lead", permille(actual)) + "###node_grade_lead_" + id)) {
                applyNodeGrade(neighbor, neighborAtP1, -actual);
            }
            drawCompromiseGrade(current, extra, atP1, neighbor, neighborExtra, neighborAtP1, Double.NaN);
        }
    }

    private void drawCompromiseGrade(Rail current, RailExtraSupplier extra, boolean atP1, Rail neighbor, RailExtraSupplier neighborExtra, boolean neighborAtP1, double shared) {
        if (usesBezier(neighborExtra)) {
            return;
        }
        final double compromise = compromiseGrade(extra, atP1, neighborExtra, neighborAtP1);
        if (!Double.isFinite(compromise) || Math.abs(compromise - shared) < 5E-5) {
            return;
        }
        ImGui.sameLine();
        if (ImGui.button(t("gui.rte.brush_edit_rail.node_grade.compromise", permille(compromise)) + "###node_grade_compromise_" + (atP1 ? "1" : "2"))) {
            applyNodeGrade(current, atP1, compromise);
            applyNodeGrade(neighbor, neighborAtP1, -compromise);
        }
        if (ImGui.isItemHovered()) {
            ImGui.setTooltip(t("gui.rte.brush_edit_rail.node_grade.compromise.hint"));
        }
    }

    private double compromiseGrade(RailExtraSupplier extra, boolean atP1, RailExtraSupplier neighbor, boolean neighborAtP1) {
        final double[] inputs = {
            averageGradeLeavingNode(neighbor, neighborAtP1), neighbor.getBaseLength(), RailExtraSupplier.gradeLeavingNode(neighbor, !neighborAtP1),
            averageGradeLeavingNode(extra, atP1), extra.getBaseLength(), RailExtraSupplier.gradeLeavingNode(extra, !atP1)
        };
        final int slot = atP1 ? 0 : 1;
        if (!java.util.Arrays.equals(inputs, compromiseInputs[slot])) {
            compromiseInputs[slot] = inputs;
            compromiseGrades[slot] = inputs[1] > 0 && inputs[4] > 0
                ? NodeCompromise.grade(-inputs[0], inputs[1], inputs[2], inputs[3], inputs[4], -inputs[5]) : Double.NaN;
        }
        return compromiseGrades[slot];
    }

    private static double averageGradeLeavingNode(RailExtraSupplier rail, boolean atP1) {
        final double rise = rail.getExtraPosition2().getY() - rail.getExtraPosition1().getY();
        return (atP1 ? rise : -rise) / rail.getBaseLength();
    }

    private static void applyNodeGrade(Rail rail, boolean atP1, double grade) {
        RailExtraSupplier.requestGradeLeavingNode((RailExtraSupplier) (Object) rail, atP1, grade);
        PacketUpdateRail.sendUpdateC2S(rail);
    }

    private static boolean usesBezier(RailExtraSupplier extra) {
        return RailExtraSupplier.usesBezierCurve(extra.getPathMode()) && extra.getBezierCurve() != null;
    }

    private static String permille(double grade) {
        return String.format(Locale.ROOT, "%.1f\u2030", Math.abs(grade) < 5E-5 ? 0 : grade * 1000);
    }

    private String[] verticalValueLines(float verticalRadius) {
        if (railExtra == null) {
            return new String[]{"(???)"};
        }
        if (bezierRail()) {
            return bezierValueLines(verticalRadius);
        }
        if (((Object) RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail)) instanceof RailExtraSupplier current && current.hasNodeGrade()) {
            return new String[0];
        }
        final int height = Math.abs(railExtra.getHeight());
        if (verticalCurvePlacement.get() != RailVerticalProfile.BOTH_ENDS) {
            final double baseLength = railExtra.getBaseLength();
            return new String[]{
                t("gui.rte.brush_edit_rail.vertical_curve_radius_values.2", String.format(Locale.ROOT, "%.1f", RailVerticalProfile.maximumRadius(height, baseLength))),
                t("gui.rte.brush_edit_rail.vertical_curve_open_end_gradient", String.format(Locale.ROOT, "%.1f", RailVerticalProfile.openEndGradient(height, baseLength, verticalRadius) * 1000D))
            };
        }
        final double length = railExtra.getLength();
        final double maxRadius = height == 0 ? 0 : (height * height + length * length) / (height * 4D);
        final double gradient;
        if (verticalRadius < 0) {
            gradient = length == 0 ? 0 : height / length * 1000D;
        } else if (verticalRadius == 0 || verticalRadius > maxRadius) {
            gradient = Math.tan(RailExtraSupplier.getVTheta(pickedRail, maxRadius)) * 1000D;
        } else {
            gradient = Math.tan(RailExtraSupplier.getVTheta(pickedRail, verticalRadius)) * 1000D;
        }
        return new String[]{
            t("gui.rte.brush_edit_rail.vertical_curve_radius_values.1"),
            t("gui.rte.brush_edit_rail.vertical_curve_radius_values.2", String.format(Locale.ROOT, "%.1f", maxRadius)),
            t("gui.rte.brush_edit_rail.vertical_curve_radius_values.3", String.format(Locale.ROOT, "%.1f", gradient))
        };
    }

    private boolean bezierRail() {
        return railExtra != null && usesBezier(railExtra);
    }

    private String[] bezierValueLines(float verticalRadius) {
        final CurveHeightProfile heights = railExtra.getCurveHeightProfile();
        if (heights == null) {
            return new String[]{t("gui.rte.brush_edit_rail.vertical_curve_radius_bezier")};
        }
        if (!heights.isGentle()) {
            return new String[]{t("gui.rte.brush_edit_rail.vertical_curve_radius_bezier_steep")};
        }
        final String ends = t("gui.rte.brush_edit_rail.vertical_curve_radius_bezier_ends");
        final double largest = heights.largestRadius();
        final String limit = t("gui.rte.brush_edit_rail.vertical_curve_radius_values.2", largest > LARGEST_SHOWN_RADIUS ? "\u221E" : String.format(Locale.ROOT, "%.1f", largest));
        return verticalRadius == 0
            ? new String[]{ends, limit}
            : new String[]{ends, limit, t("gui.rte.brush_edit_rail.vertical_curve_radius_values.3", String.format(Locale.ROOT, "%.1f", heights.withRadius(verticalRadius).steepestGrade() * 1000))};
    }

    private void drawRollEditor() {
        if (!rollLoaded) {
            rollNodes.clear();
            for (final Map.Entry<Double, Float> entry : railExtra.getRollAngleMap().entrySet()) {
                rollNodes.add(new float[]{entry.getKey().floatValue(), entry.getValue()});
            }
            rollNodes.sort((a, b) -> Float.compare(a[0], b[0]));
            rollOffset[0] = railExtra.getRollingOffset();
            rollSelected = rollNodes.isEmpty() ? -1 : 0;
            rollLoaded = true;
        }

        final cn.jstxjf_.rte.ClientConfig.Entry rotation = cn.jstxjf_.rte.ClientConfig.rollAnglesListEntryGroup.entries[0];
        final cn.jstxjf_.rte.ClientConfig.Entry offset = cn.jstxjf_.rte.ClientConfig.rollAnglesListEntryGroup.entries[1];
        final float length = (float) railExtra.getLength();

        ImGui.indent();
        if (sliderWithInput("roll_offset", t("gui.rte.brush_edit_rail.offset_input"), rollOffset, offset.min, offset.max, "%.4f m", "%.4f")) {
            railExtra.setRollingOffset(rollOffset[0]);
            rte$refreshPreview();
            rte$updateBrushTag(tag -> tag.putFloat("RollingOffset", rollOffset[0]), false);
        }

        if (ImGui.button("+###roll_add")) {
            rollNodes.add(new float[]{length / 2f, 0f});
            rollSelected = rollNodes.size() - 1;
            pushRollChanges();
        }
        ImGui.sameLine();
        final boolean hasSelection = rollSelected >= 0 && rollSelected < rollNodes.size();
        if (!hasSelection) {
            ImGui.beginDisabled();
        }
        if (ImGui.button(t("gui.rte.brush_edit_rail.copy") + "###roll_copy") && hasSelection) {
            final float[] source = rollNodes.get(rollSelected);
            rollNodes.add(new float[]{source[0], source[1]});
            rollSelected = rollNodes.size() - 1;
            pushRollChanges();
        }
        ImGui.sameLine();
        if (ImGui.button("-###roll_remove") && hasSelection) {
            rollNodes.remove(rollSelected);
            rollSelected = rollNodes.isEmpty() ? -1 : 0;
            pushRollChanges();
        }
        if (!hasSelection) {
            ImGui.endDisabled();
        }
        ImGui.sameLine();
        final boolean rollEmpty = rollNodes.isEmpty();
        if (rollEmpty) {
            ImGui.beginDisabled();
        }
        if (ImGui.button(t("gui.rte.brush_edit_rail.clear") + "###roll_clear") && !rollEmpty) {
            rollNodes.clear();
            rollSelected = -1;
            pushRollChanges();
        }
        if (rollEmpty) {
            ImGui.endDisabled();
        }
        ImGui.textDisabled(t("gui.rte.imgui.roll_origin_hint",
            railExtra.getExtraPosition1() == null ? "?" : railExtra.getExtraPosition1().getX() + "," + railExtra.getExtraPosition1().getY() + "," + railExtra.getExtraPosition1().getZ()));

        final Rail resolvedRail = cn.jstxjf_.rte.util.RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        final Float alignP1 = resolvedRail == null ? null : RailExtraSupplier.neighborEdgeRollForAlignment(resolvedRail, true);
        final Float alignP2 = resolvedRail == null ? null : RailExtraSupplier.neighborEdgeRollForAlignment(resolvedRail, false);
        if (alignP1 != null || alignP2 != null) {
            if (alignP1 != null) {
                if (ImGui.button(t("gui.rte.imgui.roll_align_p1", String.format(Locale.ROOT, "%.2f", Math.toDegrees(alignP1))) + "###roll_align_p1")) {
                    alignJunctionNode(0f, alignP1);
                }
                if (alignP2 != null) {
                    ImGui.sameLine();
                }
            }
            if (alignP2 != null) {
                if (ImGui.button(t("gui.rte.imgui.roll_align_p2", String.format(Locale.ROOT, "%.2f", Math.toDegrees(alignP2))) + "###roll_align_p2")) {
                    alignJunctionNode((float) railExtra.getLength(), alignP2);
                }
            }
        }

        for (int i = 0; i < rollNodes.size(); i++) {
            final float[] node = rollNodes.get(i);
            final String label = String.format(Locale.ROOT, "#%d  %.2f m  %.2f° / %.1f cm###roll_node_%d", i + 1, node[0], Math.toDegrees(node[1]), TrackUnits.cantCentimetres(node[1]), i);
            if (ImGui.selectable(label, i == rollSelected)) {
                rollSelected = i;
            }
        }

        if (rollSelected >= 0 && rollSelected < rollNodes.size()) {
            final float[] node = rollNodes.get(rollSelected);
            final float[] positionHolder = {node[0]};
            if (sliderWithInput("roll_pos", t("gui.rte.brush_edit_rail.position_input"), positionHolder, 0f, length, "%.2f m", "%.2f")) {
                node[0] = positionHolder[0];
                pushRollChanges();
            }
            final float[] angleHolder = {(float) Math.toDegrees(node[1])};
            if (sliderWithInput("roll_angle", t("gui.rte.brush_edit_rail.angle_input"), angleHolder, rotation.min, rotation.max, "%.2f°", "%.2f")) {
                node[1] = (float) Math.toRadians(angleHolder[0]);
                pushRollChanges();
            }
            if (drawCantInput("roll_cant", node, rotation.min, rotation.max)) {
                pushRollChanges();
            }
        }
        ImGui.unindent();
    }

    static boolean drawCantInput(String id, float[] node, float minDegrees, float maxDegrees) {
        final float lowest = (float) TrackUnits.cantCentimetres(Math.toRadians(Math.max(-90, minDegrees)));
        final float highest = (float) TrackUnits.cantCentimetres(Math.toRadians(Math.min(90, maxDegrees)));
        final float[] cantHolder = {(float) TrackUnits.cantCentimetres(node[1])};
        if (!sliderWithInput(id, t("gui.rte.brush_edit_rail.cant_input"), cantHolder, lowest, highest, "%.1f cm", "%.2f")) {
            return false;
        }
        node[1] = (float) TrackUnits.rollFromCant(cantHolder[0]);
        return true;
    }

    static boolean sliderWithInput(String id, String label, float[] value, float min, float max, String sliderFormat, String inputFormat) {
        boolean changed = false;
        if (cn.jstxjf_.rte.ClientConfig.useEditBoxSetRailRolling) {
            final float width = ImGui.calcItemWidth();
            final float spacing = ImGui.getStyle().getItemInnerSpacingX();
            final float inputWidth = width * 0.3f;
            ImGui.setNextItemWidth(width - inputWidth - spacing);
            if (ImGui.sliderFloat("###" + id, value, min, max, sliderFormat)) {
                value[0] = Math.max(min, Math.min(max, value[0]));
                changed = true;
            }
            ImGui.sameLine(0, spacing);
            ImGui.setNextItemWidth(inputWidth);
        }
        final ImFloat typed = new ImFloat(value[0]);
        if (ImGui.inputFloat(label + "###" + id + "_input", typed, 0, 0, inputFormat) && Float.isFinite(typed.get())) {
            value[0] = Math.max(min, Math.min(max, typed.get()));
            changed = true;
        }
        return changed;
    }

    private void alignJunctionNode(float distance, float angle) {
        rollNodes.removeIf(node -> Math.abs(node[0] - distance) < 0.5f);
        rollNodes.add(new float[]{distance, angle});
        rollNodes.sort((a, b) -> Float.compare(a[0], b[0]));
        rollSelected = rollNodes.isEmpty() ? -1 : 0;
        pushRollChanges();
    }

    private void pushRollChanges() {
        final Map<Double, Float> map = new HashMap<>();
        for (final float[] node : rollNodes) {
            map.put((double) node[0], node[1]);
        }
        railExtra.setRollAngleMap(map);
        rte$refreshPreview();
        final double length = railExtra.getLength();
        final Map<Double, Float> normalized = new HashMap<>();
        for (final Map.Entry<Double, Float> entry : map.entrySet()) {
            normalized.put(length == 0 ? 0 : entry.getKey() / length, entry.getValue());
        }
        rte$updateBrushTag(tag -> tag.putString("RollAngleMap", cn.jstxjf_.rte.util.DoubleFloatMapSerializer.serializeToString(normalized)), false);
    }

    private Map<Double, Float> getNormalizedRollAngleMap() {
        final Map<Double, Float> normalized = new HashMap<>();
        if (railExtra == null) {
            return normalized;
        }
        final double length = railExtra.getLength();
        for (final Map.Entry<Double, Float> entry : railExtra.getRollAngleMap().entrySet()) {
            normalized.put(length == 0 ? 0 : entry.getKey() / length, entry.getValue());
        }
        return normalized;
    }

    private void rebuildPickedRailFromWorldNodes() {
        final net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        final Rail resolvedRail = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        final Rail rebuilt = RailRebuildHelper.rebuildFromWorldNodeAngles(client.level, posStart, posEnd, resolvedRail);
        if (rebuilt != null && rebuilt != resolvedRail) {
            PacketUpdateRail.sendUpdateC2S(resolvedRail, rebuilt);
        }
    }

    private net.minecraft.client.gui.screens.Screen reopen() {
        return new ImGuiBrushEditRailScreen(pickedRail, posStart, posEnd, mtrParent, direct);
    }

    private java.util.List<String> rte$brushModelKeys(org.mtr.mapping.holder.CompoundTag brushTag) {
        if (brushTag.contains("ModelKeys")) {
            return RailBrushHelper.splitModelKeys(brushTag.getString("ModelKeys"));
        }
        final java.util.List<String> single = new java.util.ArrayList<>();
        final String key = normalizeModelKey(brushTag.getString("ModelKey"));
        if (!key.isEmpty()) {
            single.add(key);
        }
        return single;
    }

    private void rte$applyModelKeys(java.util.List<String> keys) {
        final String packed = RailBrushHelper.joinModelKeys(keys);
        rte$updateBrushTag(tag -> {
            tag.putString("ModelKeys", packed);
            tag.putString("ModelKey", keys.isEmpty() ? "" : keys.get(0));
        });
        if (railExtra != null) {
            railExtra.setModelKeys(keys);
            rte$refreshPreview();
        }
    }

    private void rte$updateBrushTag(java.util.function.Consumer<org.mtr.mapping.holder.CompoundTag> modifier) {
        rte$updateBrushTag(modifier, true);
    }

    private void rte$updateBrushTag(java.util.function.Consumer<org.mtr.mapping.holder.CompoundTag> modifier, boolean flush) {
        if (!direct) {
            RailBrushHelper.updateBrushTag(modifier, flush, posStart, posEnd, pickedRail);
            return;
        }
        final CompoundTag edited = new CompoundTag(railTag.data.copy());
        modifier.accept(edited);
        final CompoundTag changes = RailBrushHelper.changedKeys(railTag, edited);
        railTag = edited;
        if (!changes.data.isEmpty()) {
            RailBrushHelper.applyBrushToPickedRail(posStart, posEnd, pickedRail, changes, false);
        }
    }

    private void rte$refreshPreview() {
        try {
            cn.jstxjf_.rte.RTEClient.railRenderDispatcher.evictRailByHexId(pickedRail.getHexId());
            cn.jstxjf_.rte.RTEClient.railRenderDispatcher.evictRailByHexId(railExtra.getTransposition().getHexId());
        } catch (Exception ignored) {
        }
    }

    private void rte$openModelPicker(java.util.List<String> current, boolean replace) {
        net.minecraft.client.Minecraft.getInstance().setScreen(ImGuiSelectScreen.create(
            () -> this,
            RailModelRegistry.TREE,
            () -> current.isEmpty() ? "" : current.get(0),
            (mc, screen0, key) -> {
                final String normalizedKey = normalizeModelKey(key);
                final java.util.List<String> next = replace
                    ? new java.util.ArrayList<>()
                    : new java.util.ArrayList<>(current);
                if (!normalizedKey.isEmpty() && !next.contains(normalizedKey)) {
                    next.add(normalizedKey);
                }
                rte$applyModelKeys(next);
            },
            "https://aphrodite281.github.io/mtr-ante/#/railmodel"));
    }

    private static String normalizeModelKey(String key) {
        if (key == null) {
            return "";
        }
        final String value = key.trim();
        return RailModelRegistry.ELEMENTS.containsKey(value) ? value : "";
    }

    private String rte$openSnapshot = null;
    private boolean rte$flushed = false;

    private String rte$snapshotOfBrush() {
        try {
            final CompoundTag tag = RailBrushHelper.getBrushTag();
            return tag == null ? "" : tag.data.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void rte$pickFromRail() {
        final Rail resolved = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        if (!(((Object) resolved) instanceof cn.jstxjf_.rte.data.RailExtraSupplier source)) {
            return;
        }
        rte$updateBrushTag(tag -> copyRail(source, tag));
        RailBrushHelper.flushBrushTag();
        rte$openSnapshot = rte$snapshotOfBrush();
    }

    private static void copyRail(RailExtraSupplier source, CompoundTag tag) {
        try {
            final java.util.List<String> modelKeys = source.getModelKeys();
            if (modelKeys.isEmpty()) {
                tag.remove("ModelKey");
                tag.remove("ModelKeys");
            } else {
                tag.putString("ModelKey", modelKeys.get(0));
                tag.putString("ModelKeys", RailBrushHelper.joinModelKeys(modelKeys));
            }
            tag.putFloat("VerticalCurveRadius", source.getVerticalCurveRadius());
            tag.putInt("VerticalCurvePlacement", source.getVerticalCurvePlacement());
            tag.putFloat("RollingOffset", source.getRollingOffset());
            tag.putInt("OpeningDirection", source.getOpeningDirection());
            tag.putInt("SpeedLimitKph", source.getSpeedLimitKph());
            tag.putBoolean("CollisionEnabled", source.isCollisionEnabled());
            tag.putFloat("CollisionWidth", source.getCollisionWidth());
            tag.putFloat("CollisionHeight", source.getCollisionHeight());
            tag.putFloat("CollisionLength", source.getCollisionLength());
            tag.putFloat("CollisionSpacing", source.getCollisionSpacing());
            tag.putFloat("CollisionYOffset", source.getCollisionYOffset());
            tag.putFloat("CollisionSideOffset", source.getCollisionSideOffset());
            tag.putString("CollisionColumns", RailCollisionManager.getColumns(source));
            final String railType = source.getRailType();
            if (railType == null || railType.isEmpty()) {
                tag.remove("RailType");
            } else {
                tag.putString("RailType", railType);
            }
            final java.util.Map<Double, Float> rollAngleMap = source.getRollAngleMap();
            final double length = source.getLength();
            if (rollAngleMap == null || rollAngleMap.isEmpty() || !(length > 0)) {
                tag.remove("RollAngleMap");
            } else {
                final java.util.Map<Double, Float> normalized = new java.util.HashMap<>();
                for (final java.util.Map.Entry<Double, Float> entry : rollAngleMap.entrySet()) {
                    normalized.put(entry.getKey() / length, entry.getValue());
                }
                tag.putString("RollAngleMap",
                    cn.jstxjf_.rte.util.DoubleFloatMapSerializer.serializeToString(normalized));
            }
        } catch (Exception ignored) {
        }
    }

    private CompoundTag readRail(RailExtraSupplier source) {
        final CompoundTag tag = new CompoundTag();
        if (source == null) {
            return tag;
        }
        copyRail(source, tag);
        tag.putString("ModelKeys", RailBrushHelper.joinModelKeys(source.getModelKeys()));
        tag.putString("RailType", RailRebuildHelper.getStoredOrInferredRailTypeName(pickedRail));
        tag.putInt("SpeedLimitKph", RailRebuildHelper.getStoredOrCurrentSpeedLimitKph(pickedRail));
        tag.putString("RollAngleMap", cn.jstxjf_.rte.util.DoubleFloatMapSerializer.serializeToString(getNormalizedRollAngleMap()));
        tag.putBoolean("RenderReversed", source.getRenderReversed());
        return tag;
    }

    private void rte$syncAndFlush() {
        if (direct || rte$flushed) {
            return;
        }
        rte$flushed = true;
        final String now = rte$snapshotOfBrush();
        if (rte$openSnapshot != null && now != null && rte$openSnapshot.equals(now)) {
            return;
        }
        final CompoundTag tag = RailBrushHelper.getBrushTag();
        final Rail resolved = RailRebuildHelper.resolveClientRail(posStart, posEnd, pickedRail);
        if (tag != null && resolved != null) {
            if (!RailBrushHelper.applyBrushToPickedRail(posStart, posEnd, resolved, tag, false)) {
                PacketUpdateRail.sendUpdateC2S(resolved);
            }
        } else {
            RailBrushHelper.applyBrushToPickedRail(RailBrushHelper.getBrushTag(), false);
        }
        RailBrushHelper.flushBrushTag();
    }

    @Override
    public void onClose() {
        ImGuiWorkspace.close(this);
        rte$syncAndFlush();
        super.onClose();
    }

    @Override
    public void removed() {
        rte$syncAndFlush();
        super.removed();
    }
}
