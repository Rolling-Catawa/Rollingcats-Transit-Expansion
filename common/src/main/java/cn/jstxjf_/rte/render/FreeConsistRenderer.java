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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.List;

public final class FreeConsistRenderer {

    private static final double HALF_WIDTH = 1.4;
    private static final double LIFT = 0.3;
    private static final double HEIGHT = 3.6;

    private FreeConsistRenderer() {
    }

    public static boolean isActive() {
        final Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && !FreeConsistClient.cars(minecraft.level.dimension().location().toString()).isEmpty();
    }

    public static void render(PoseStack matrices, MultiBufferSource vertexConsumers) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        final List<FreeConsistClient.Car> cars = FreeConsistClient.cars(minecraft.level.dimension().location().toString());
        if (cars.isEmpty()) {
            return;
        }
        final VertexConsumer buffer = vertexConsumers.getBuffer(RenderType.lines());
        final Matrix4f mat = matrices.last().pose();
        final Matrix3f normal = matrices.last().normal();
        for (final FreeConsistClient.Car car : cars) {
            if (FakeConsistVehicles.hasModel(car.consistId())) {
                continue;
            }
            final double[] p = car.points();
            final double dx = p[3] - p[0];
            final double dz = p[5] - p[2];
            final double length = Math.max(1e-6, Math.hypot(dx, dz));
            final double sx = -dz / length * HALF_WIDTH;
            final double sz = dx / length * HALF_WIDTH;
            final double[][] corners = new double[8][];
            for (int i = 0; i < 8; i++) {
                final boolean front = (i & 1) == 0;
                final double side = (i & 2) == 0 ? 1 : -1;
                final double up = (i & 4) == 0 ? LIFT : LIFT + HEIGHT;
                final double bx = front ? p[0] : p[3];
                final double by = front ? p[1] : p[4];
                final double bz = front ? p[2] : p[5];
                corners[i] = new double[]{bx + sx * side, by + up, bz + sz * side};
            }
            final int r = car.powered() ? 255 : 90;
            final int g = car.powered() ? 170 : 170;
            final int b = car.powered() ? 40 : 255;
            for (final int[] edge : EDGES) {
                final double[] a = corners[edge[0]];
                final double[] c = corners[edge[1]];
                DepotRailMarkingRenderer.line(buffer, mat, normal, a[0], a[1], a[2], c[0], c[1], c[2], r, g, b, 255);
            }
        }
    }

    private static final int[][] EDGES = {
        {0, 1}, {2, 3}, {4, 5}, {6, 7},
        {0, 2}, {1, 3}, {4, 6}, {5, 7},
        {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };
}
