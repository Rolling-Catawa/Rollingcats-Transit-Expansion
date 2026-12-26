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
import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.network.PacketUpdateRail;
import cn.jstxjf_.rte.util.CurveRay;
import cn.jstxjf_.rte.util.RailRebuildHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.mtr.mapping.holder.*;
import net.minecraft.core.BlockPos;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.core.data.Rail;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.mtr.mod.block.BlockNode;

import org.mtr.core.data.Position;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

public class RailPicker {

    public static Rail pickedRail;
    public static BlockPos pickedPosStart;
    public static BlockPos pickedPosEnd;
    private static long lastAngleSyncMillis = 0;

    public static void pick() {
        pickedRail = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        HitResult hitResult = minecraft.player.pick(20.0, 0.0f, false);
        if (hitResult.getType() != HitResult.Type.BLOCK) return;
        net.minecraft.core.BlockPos pos = ((BlockHitResult)hitResult).getBlockPos();
        pickedPosStart = new BlockPos(pos);
        net.minecraft.world.level.block.state.BlockState blockState = minecraft.level.getBlockState(pos);
        if (!(blockState.getBlock() instanceof BlockNode)) return;

        Position posStartCore = new Position(pickedPosStart.getX(), pickedPosStart.getY(), pickedPosStart.getZ());
        var railsAtPos = MinecraftClientData.getInstance().positionsToRail.get(posStartCore);
        if (railsAtPos == null || railsAtPos.isEmpty()) return;

        Optional<Map.Entry<Position, Rail>> closestEntry = railsAtPos.entrySet().stream().min(Comparator.comparingDouble(entry ->
                Mth.degreesDifferenceAbs((float) -Math.toDegrees(Math.atan2(entry.getKey().getX() - pos.getX(), entry.getKey().getZ() - pos.getZ())), minecraft.player.getYRot())
        ));
        if (closestEntry.isEmpty()) return;

        Position endPos = closestEntry.get().getKey();
        pickedPosEnd = new BlockPos((int)endPos.getX(), (int)endPos.getY(), (int)endPos.getZ());
        pickedRail = closestEntry.get().getValue();
        syncPickedRailFromWorldNodeAngles(minecraft);
    }

    public record RayHit(Rail rail, Position from, Position to, double distance) {}

    public static RayHit rayPickRail(double maxDistance, double maxPerpendicular) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return null;
        }
        final var graph = MinecraftClientData.getInstance().positionsToRail;
        if (graph == null) {
            return null;
        }
        final net.minecraft.world.phys.Vec3 eye = minecraft.player.getEyePosition(1f);
        final net.minecraft.world.phys.Vec3 look = minecraft.player.getViewVector(1f).normalize();
        final double[] eyePoint = {eye.x, eye.y, eye.z};
        final double[] lookVector = {look.x, look.y, look.z};

        RayHit best = null;
        double bestScore = Double.MAX_VALUE;
        for (final var entry : graph.entrySet()) {
            final Position from = entry.getKey();
            for (final var neighbour : entry.getValue().entrySet()) {
                final Position to = neighbour.getKey();
                final Rail rail = neighbour.getValue();
                if (rail == null || !(((Object) rail) instanceof RailExtraSupplier extra)) {
                    continue;
                }
                final CurveRay.Hit hit;
                try {
                    final double length = extra.getLength();
                    final double reach = maxDistance + 32 + length;
                    if (eye.distanceToSqr(from.getX() + 0.5, from.getY(), from.getZ() + 0.5) > reach * reach) {
                        continue;
                    }
                    hit = CurveRay.nearest(distance -> {
                        final net.minecraft.world.phys.Vec3 sample = extra.getPosition(distance);
                        return new double[]{sample.x, sample.y + 0.5, sample.z};
                    }, length, eyePoint, lookVector, maxDistance, maxPerpendicular);
                } catch (Exception e) {
                    continue;
                }
                if (hit != null && hit.score() < bestScore) {
                    bestScore = hit.score();
                    best = new RayHit(rail, from, to, hit.along());
                }
            }
        }
        return best;
    }

    public static boolean pickAlongLookRay() {
        final Minecraft minecraft = Minecraft.getInstance();
        final RayHit hit = rayPickRail(48, 1.5);
        if (hit == null) {
            return false;
        }
        pickedRail = hit.rail();
        pickedPosStart = new BlockPos((int) hit.from().getX(), (int) hit.from().getY(), (int) hit.from().getZ());
        pickedPosEnd = new BlockPos((int) hit.to().getX(), (int) hit.to().getY(), (int) hit.to().getZ());
        syncPickedRailFromWorldNodeAngles(minecraft);
        return true;
    }

    private static void syncPickedRailFromWorldNodeAngles(Minecraft minecraft) {
        if (minecraft.level == null || pickedRail == null || pickedPosStart == null || pickedPosEnd == null) {
            return;
        }
        final long now = System.currentTimeMillis();
        if (now - lastAngleSyncMillis < 350) {
            return;
        }
        lastAngleSyncMillis = now;
        final World world = new World(minecraft.level);
        final Rail resolvedRail = RailRebuildHelper.resolveClientRail(pickedPosStart, pickedPosEnd, pickedRail);
        if (!RailRebuildHelper.needsWorldNodeAngleRebuild(cn.jstxjf_.rte.bridge.MtrTypes.level(world), pickedPosStart, pickedPosEnd, resolvedRail)) {
            return;
        }
        final Rail rebuilt = RailRebuildHelper.rebuildFromWorldNodeAngles(cn.jstxjf_.rte.bridge.MtrTypes.level(world), pickedPosStart, pickedPosEnd, resolvedRail);
        if (rebuilt != null && rebuilt != resolvedRail) {
            PacketUpdateRail.sendUpdateC2S(resolvedRail, rebuilt);
            pickedRail = rebuilt;
        }
    }

    public static void render(PoseStack matrices, MultiBufferSource vertexConsumers) {
        if (pickedRail == null || pickedPosStart == null || pickedPosEnd == null) return;

        drawLine(matrices, vertexConsumers,
                pickedPosStart.getX() + 0.5f, pickedPosStart.getY() + 0.2f, pickedPosStart.getZ() + 0.5f,
                pickedPosEnd.getX() + 0.5f, pickedPosEnd.getY() + 0.2f, pickedPosEnd.getZ() + 0.5f,
                255, 255, 180);
    }

    private static void drawLine(PoseStack matrices, MultiBufferSource vertexConsumers,
                                  float x1, float y1, float z1, float x2, float y2, float z2,
                                  int r, int g, int b) {
        VertexConsumer buffer = vertexConsumers.getBuffer(RenderType.lines());
        Matrix4f mat = matrices.last().pose();
        Matrix3f normal = matrices.last().normal();
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len == 0) return;
        dx /= len; dy /= len; dz /= len;
        cn.jstxjf_.rte.compat.VertexCompat.of(buffer).vertex(mat, x1, y1, z1).color(r, g, b, 255).normal(normal, dx, dy, dz).endVertex();
        cn.jstxjf_.rte.compat.VertexCompat.of(buffer).vertex(mat, x2, y2, z2).color(r, g, b, 255).normal(normal, dx, dy, dz).endVertex();
    }
}
