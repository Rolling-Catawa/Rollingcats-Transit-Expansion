package cn.jstxjf_.rte.render;

//#if MC>=11903
import org.joml.Matrix3f;
//#else
//$$ import com.mojang.math.Matrix3f;
//#endif
//#if MC>=11903
import org.joml.Matrix4f;
//#else
//$$ import com.mojang.math.Matrix4f;
//#endif
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.ArrayList;
import java.util.List;

public final class SwitchArrowClient {

    private static final double LIFT = 1.5;
    private static final double SELECTED_LENGTH = 4;
    private static final double OTHER_LENGTH = 2;
    private static final double VIEW_DISTANCE = 64;

    private static volatile String dimension = "";
    private static volatile List<Junction> junctions = List.of();

    private SwitchArrowClient() {
    }

    public static void update(String dimensionKey, String json) {
        final List<Junction> parsed = new ArrayList<>();
        try {
            for (final JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
                final JsonObject value = element.getAsJsonObject();
                final JsonArray directions = value.getAsJsonArray("d");
                final double[] d = new double[directions.size()];
                for (int i = 0; i < d.length; i++) {
                    d[i] = directions.get(i).getAsDouble();
                }
                parsed.add(new Junction(value.get("x").getAsDouble() + 0.5, value.get("y").getAsDouble(), value.get("z").getAsDouble() + 0.5, d, value.get("s").getAsInt()));
            }
        } catch (RuntimeException e) {
            return;
        }
        junctions = List.copyOf(parsed);
        dimension = dimensionKey;
    }

    public static boolean isActive() {
        final Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.level != null && !junctions.isEmpty()
            && minecraft.level.dimension().location().toString().equals(dimension)
            && minecraft.player.getMainHandItem().getItem() == cn.jstxjf_.rte.item.RTEItems.railPathEditor();
    }

    public static void render(PoseStack matrices, MultiBufferSource vertexConsumers) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        final VertexConsumer buffer = vertexConsumers.getBuffer(RenderType.lines());
        final Matrix4f mat = matrices.last().pose();
        final Matrix3f normal = matrices.last().normal();
        final double px = minecraft.player.getX();
        final double pz = minecraft.player.getZ();
        for (final Junction junction : junctions) {
            if (Math.hypot(junction.x - px, junction.z - pz) > VIEW_DISTANCE) {
                continue;
            }
            final double y = junction.y + LIFT;
            for (int i = 0; i * 2 + 1 < junction.directions.length; i++) {
                final boolean selected = i == junction.selected;
                final double length = selected ? SELECTED_LENGTH : OTHER_LENGTH;
                final double dx = junction.directions[i * 2];
                final double dz = junction.directions[i * 2 + 1];
                final double tx = junction.x + dx * length;
                final double tz = junction.z + dz * length;
                final int r = selected ? 255 : 140;
                final int g = selected ? 220 : 140;
                final int b = selected ? 40 : 140;
                DepotRailMarkingRenderer.line(buffer, mat, normal, junction.x, y, junction.z, tx, y, tz, r, g, b, 255);
                if (selected) {
                    DepotRailMarkingRenderer.line(buffer, mat, normal, tx, y, tz, tx - dx * 1.2 - dz * 0.8, y, tz - dz * 1.2 + dx * 0.8, r, g, b, 255);
                    DepotRailMarkingRenderer.line(buffer, mat, normal, tx, y, tz, tx - dx * 1.2 + dz * 0.8, y, tz - dz * 1.2 - dx * 0.8, r, g, b, 255);
                }
            }
        }
    }

    private record Junction(double x, double y, double z, double[] directions, int selected) {
    }
}
