package cn.jstxjf_.rte.render;

//#if MC>=11903
import org.joml.Matrix3f;
import org.joml.Matrix4f;
//#else
//$$ import com.mojang.math.Matrix3f;
//$$ import com.mojang.math.Matrix4f;
//#endif
import cn.jstxjf_.rte.ClientConfig;
import cn.jstxjf_.rte.RTE;
import cn.jstxjf_.rte.compat.ItemData;
import cn.jstxjf_.rte.compat.VertexCompat;
import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.item.CompoundCreator;
import cn.jstxjf_.rte.item.CompoundCreatorLogic;
import cn.jstxjf_.rte.item.RoutePathCreator;
import cn.jstxjf_.rte.item.SlicePlan;
import cn.jstxjf_.rte.util.RailRebuildHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.mtr.core.data.Rail;
import org.mtr.mod.block.BlockNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class SliceRailPreview {

    public static final int KIND_NEW = 0;
    public static final int KIND_REPLACE = 1;
    public static final int KIND_REMOVE = 2;

    public enum Phase {
        DISABLED, NO_TASKS, NO_RAIL, COMPUTING, READY
    }

    public record Status(Phase phase, int added, int replaced, int removed, boolean truncated) {
    }

    private record Quad(float x1, float y1, float z1, float x2, float y2, float z2, int baseX, int baseY, int baseZ,
                        Direction side, TextureAtlasSprite sprite) {
    }

    private record Result(List<Quad> quads, List<SliceOutline.Line> lines, int[] counts, boolean truncated) {
    }

    private static final long BUDGET_NANOS = 2_000_000L;
    private static final long INSPECT_MILLIS = 200;
    private static final long REFRESH_MILLIS = 2_000;
    private static final int MAX_BLOCKS = 40_000;
    private static final int MAX_QUADS_PER_FRAME = 16_000;
    private static final int MAX_LINES_PER_FRAME = 12_000;
    private static final double MAX_DISTANCE = 96;
    private static final float INFLATE = 0.004F;
    private static final int QUAD_ALPHA = 170;
    private static final int[][] LINE_COLORS = {{90, 235, 150}, {255, 190, 60}, {255, 80, 80}};

    private static CompoundCreatorLogic.SliceTask edited;
    private static List<CompoundCreatorLogic.SliceTask> tasks = List.of();
    private static int tasksFingerprint;
    private static Rail rail;
    private static boolean reversed;
    private static long nextInspect;
    private static long nextRefresh;
    private static Computation computation;
    private static Result result;

    private SliceRailPreview() {
    }

    public static void edit(CompoundCreatorLogic.SliceTask task) {
        edited = task;
        nextInspect = 0;
    }

    public static Status status() {
        if (!ClientConfig.sliceRailPreview) {
            return new Status(Phase.DISABLED, 0, 0, 0, false);
        }
        if (tasks.isEmpty()) {
            return new Status(Phase.NO_TASKS, 0, 0, 0, false);
        }
        if (rail == null) {
            return new Status(Phase.NO_RAIL, 0, 0, 0, false);
        }
        final Result current = result;
        if (current == null) {
            return new Status(Phase.COMPUTING, 0, 0, 0, false);
        }
        return new Status(Phase.READY, current.counts[KIND_NEW], current.counts[KIND_REPLACE], current.counts[KIND_REMOVE], current.truncated);
    }

    public static void render(PoseStack matrices, MultiBufferSource buffers, Vec3 camera) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ItemStack stack = minecraft.player == null ? ItemStack.EMPTY : heldCreator(minecraft.player);
        if (!ClientConfig.sliceRailPreview || minecraft.level == null || stack.isEmpty()) {
            reset();
            return;
        }
        try {
            update(minecraft, stack);
            if (result != null) {
                drawQuads(matrices, buffers, camera, result.quads);
                drawLines(matrices, buffers, camera, result.lines);
            }
        } catch (Exception e) {
            RTE.LOGGER.warn("[SlicePreview] disabled after an error", e);
            ClientConfig.sliceRailPreview = false;
            reset();
        }
    }

    private static void reset() {
        tasks = List.of();
        tasksFingerprint = 0;
        rail = null;
        computation = null;
        result = null;
        nextInspect = 0;
    }

    private static ItemStack heldCreator(Player player) {
        if (player.getMainHandItem().getItem() instanceof CompoundCreator) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().getItem() instanceof CompoundCreator ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    private static void update(Minecraft minecraft, ItemStack stack) {
        final long now = System.currentTimeMillis();
        boolean changed = false;
        if (now >= nextInspect) {
            nextInspect = now + INSPECT_MILLIS;
            changed = inspectTasks(stack);
            changed |= inspectRail(minecraft, stack);
        }
        if (tasks.isEmpty() || rail == null) {
            computation = null;
            result = null;
            return;
        }
        if (changed || computation == null && now >= nextRefresh) {
            computation = new Computation(minecraft.level, rail, reversed, tasks);
        }
        if (computation != null) {
            final Result finished = computation.advance(System.nanoTime() + BUDGET_NANOS);
            if (finished != null) {
                result = finished;
                computation = null;
                nextRefresh = now + REFRESH_MILLIS;
            }
        }
    }

    private static boolean inspectTasks(ItemStack stack) {
        final CompoundTag root = ItemData.getTag(stack);
        final CompoundTag stored = root == null ? new CompoundTag() : root.getCompound("tasks");
        final CompoundCreatorLogic.SliceTask live = edited;
        final int fingerprint = 31 * stored.hashCode() + (live == null ? 0 : live.toCompoundTag().data.hashCode());
        if (fingerprint == tasksFingerprint) {
            return false;
        }
        tasksFingerprint = fingerprint;
        final List<CompoundCreatorLogic.SliceTask> found = new ArrayList<>();
        if (!stored.isEmpty()) {
            for (final CompoundCreatorLogic.Task task : CompoundCreatorLogic.getTasks(new org.mtr.mapping.holder.ItemStack(stack))) {
                if (task instanceof CompoundCreatorLogic.SliceTask sliceTask) {
                    found.add(live != null && live.order == task.order ? new CompoundCreatorLogic.SliceTask(live) : sliceTask);
                }
            }
        }
        tasks = found;
        return true;
    }

    private static boolean inspectRail(Minecraft minecraft, ItemStack stack) {
        if (minecraft.screen != null && rail != null) {
            final RailExtraSupplier extra = (RailExtraSupplier) (Object) rail;
            final Rail current = RailRebuildHelper.findClientRail(extra.getExtraPosition1(), extra.getExtraPosition2());
            if (current == null || current == rail) {
                return false;
            }
            rail = current;
            return true;
        }
        final Rail target = targetRail(minecraft, stack);
        final BlockPos first = firstNode(stack);
        final RailExtraSupplier targetExtra = (RailExtraSupplier) (Object) target;
        final boolean against = target != null && (first == null
            ? SlicePlan.walksAgainstRail(targetExtra, minecraft.player) : SlicePlan.startsAtFarEnd(targetExtra, first));
        if (target == rail && against == reversed) {
            return false;
        }
        if (!sameTrack(target, rail)) {
            result = null;
        }
        rail = target;
        reversed = against;
        return true;
    }

    private static boolean sameTrack(Rail first, Rail second) {
        return first != null && second != null && first.getHexId().equals(second.getHexId());
    }

    private static BlockPos firstNode(ItemStack stack) {
        //#if MC>=12101
        //$$ return stack.get(org.mtr.registry.DataComponentTypes.START_POS.get());
        //#else
        final CompoundTag tag = ItemData.getTag(stack);
        return tag != null && tag.contains(org.mtr.mod.item.ItemBlockClickingBase.TAG_POS) ? BlockPos.of(tag.getLong(org.mtr.mod.item.ItemBlockClickingBase.TAG_POS)) : null;
        //#endif
    }

    private static Rail targetRail(Minecraft minecraft, ItemStack stack) {
        final BlockPos first = firstNode(stack);
        if (first != null) {
            final org.mtr.mapping.holder.BlockPos start = new org.mtr.mapping.holder.BlockPos(first);
            final BlockPos aimed = RailPicker.pickedPosStart;
            final Rail connected = aimed == null ? null : RailRebuildHelper.findClientRail(first, aimed);
            if (connected != null) {
                return connected;
            }
            final RoutePathCreator.RailSelection selection = RoutePathCreator.findRailSelection(start, minecraft.player.getYRot());
            return selection == null ? null : selection.rail;
        }
        if (RailPicker.pickedRail != null) {
            return RailPicker.pickedRail;
        }
        final RailPicker.RayHit hit = RailPicker.rayPickRail(48, 0.75);
        return hit == null ? null : hit.rail();
    }

    private static void drawQuads(PoseStack matrices, MultiBufferSource buffers, Vec3 camera, List<Quad> quads) {
        if (quads.isEmpty()) {
            return;
        }
        final VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        final Matrix4f pose = matrices.last().pose();
        final Matrix3f normal = matrices.last().normal();
        int drawn = 0;
        for (final Quad quad : quads) {
            final float x = (float) (quad.baseX - camera.x);
            final float y = (float) (quad.baseY - camera.y);
            final float z = (float) (quad.baseZ - camera.z);
            if (x * x + y * y + z * z > MAX_DISTANCE * MAX_DISTANCE || !facesCamera(quad, x, y, z)) {
                continue;
            }
            drawQuad(buffer, pose, normal, quad, x, y, z);
            if (++drawn >= MAX_QUADS_PER_FRAME) {
                return;
            }
        }
    }

    private static boolean facesCamera(Quad quad, float x, float y, float z) {
        return switch (quad.side) {
            case DOWN -> y + quad.y1 > 0;
            case UP -> y + quad.y2 < 0;
            case NORTH -> z + quad.z1 > 0;
            case SOUTH -> z + quad.z2 < 0;
            case WEST -> x + quad.x1 > 0;
            case EAST -> x + quad.x2 < 0;
        };
    }

    private static void drawQuad(VertexConsumer buffer, Matrix4f pose, Matrix3f normal, Quad quad, float x, float y, float z) {
        final Direction side = quad.side;
        final boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        for (int corner = 0; corner < 4; corner++) {
            final boolean first = corner == 1 || corner == 2;
            final boolean second = corner >= 2;
            final float localX;
            final float localY;
            final float localZ;
            final float u;
            final float v;
            switch (side.getAxis()) {
                case X -> {
                    localX = positive ? quad.x2 : quad.x1;
                    localZ = first ? quad.z2 : quad.z1;
                    localY = second ? quad.y2 : quad.y1;
                    u = localZ;
                    v = 1 - localY;
                }
                case Y -> {
                    localY = positive ? quad.y2 : quad.y1;
                    localX = first ? quad.x2 : quad.x1;
                    localZ = second ? quad.z2 : quad.z1;
                    u = localX;
                    v = localZ;
                }
                default -> {
                    localZ = positive ? quad.z2 : quad.z1;
                    localX = first ? quad.x2 : quad.x1;
                    localY = second ? quad.y2 : quad.y1;
                    u = localX;
                    v = 1 - localY;
                }
            }
            VertexCompat.of(buffer).vertex(pose, x + localX, y + localY, z + localZ)
                .color(255, 255, 255, QUAD_ALPHA)
                .uv(mix(quad.sprite.getU0(), quad.sprite.getU1(), u), mix(quad.sprite.getV0(), quad.sprite.getV1(), v))
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, side.getStepX(), side.getStepY(), side.getStepZ())
                .endVertex();
        }
    }

    private static float mix(float from, float to, float amount) {
        return from + (to - from) * Math.max(0, Math.min(1, amount));
    }

    private static void drawLines(PoseStack matrices, MultiBufferSource buffers, Vec3 camera, List<SliceOutline.Line> lines) {
        if (lines.isEmpty()) {
            return;
        }
        final VertexConsumer buffer = buffers.getBuffer(RenderType.lines());
        final Matrix4f pose = matrices.last().pose();
        final Matrix3f normal = matrices.last().normal();
        int drawn = 0;
        for (final SliceOutline.Line line : lines) {
            final float stepX = line.axis() == 0 ? 1 : 0;
            final float stepY = line.axis() == 1 ? 1 : 0;
            final float stepZ = line.axis() == 2 ? 1 : 0;
            final float x = (float) (line.x() - camera.x);
            final float y = (float) (line.y() - camera.y);
            final float z = (float) (line.z() - camera.z);
            final float nearest = Math.max(0, Math.min(line.length(), -(x * stepX + y * stepY + z * stepZ)));
            final float nearX = x + stepX * nearest;
            final float nearY = y + stepY * nearest;
            final float nearZ = z + stepZ * nearest;
            if (nearX * nearX + nearY * nearY + nearZ * nearZ > MAX_DISTANCE * MAX_DISTANCE) {
                continue;
            }
            final int[] color = LINE_COLORS[line.kind()];
            final float reach = line.length();
            VertexCompat.of(buffer).vertex(pose, x, y, z).color(color[0], color[1], color[2], 230).normal(normal, stepX, stepY, stepZ).endVertex();
            VertexCompat.of(buffer).vertex(pose, x + stepX * reach, y + stepY * reach, z + stepZ * reach)
                .color(color[0], color[1], color[2], 230).normal(normal, stepX, stepY, stepZ).endVertex();
            if (++drawn >= MAX_LINES_PER_FRAME) {
                return;
            }
        }
    }

    private static final class Computation implements SlicePlan.Target {

        private final ClientLevel level;
        private final List<SlicePlan> plans = new ArrayList<>();
        private final Map<Long, BlockState> placed = new LinkedHashMap<>();
        private final Map<SliceOutline.Cell, Integer> kinds = new HashMap<>();
        private final List<Quad> quads = new ArrayList<>();
        private final int[] counts = new int[3];
        private int planIndex;
        private boolean truncated;
        private Iterator<Map.Entry<Long, BlockState>> remaining;
        private CompletableFuture<List<SliceOutline.Line>> outline;

        private Computation(ClientLevel level, Rail rail, boolean reversed, List<CompoundCreatorLogic.SliceTask> tasks) {
            this.level = level;
            for (final CompoundCreatorLogic.SliceTask task : tasks) {
                plans.add(new SlicePlan(rail, new CompoundCreatorLogic.SliceTask(task), reversed, level.getMinBuildHeight()));
            }
        }

        private Result advance(long deadline) {
            while (planIndex < plans.size()) {
                if (placed.size() >= MAX_BLOCKS) {
                    truncated = true;
                    planIndex = plans.size();
                } else if (plans.get(planIndex).advance(this)) {
                    planIndex++;
                }
                if (System.nanoTime() > deadline) {
                    return null;
                }
            }
            if (remaining == null) {
                remaining = placed.entrySet().iterator();
            }
            while (remaining.hasNext()) {
                final Map.Entry<Long, BlockState> entry = remaining.next();
                classify(BlockPos.of(entry.getKey()), entry.getValue());
                if (System.nanoTime() > deadline) {
                    return null;
                }
            }
            if (outline == null) {
                outline = CompletableFuture.supplyAsync(() -> SliceOutline.build(kinds));
            }
            return outline.isDone() ? new Result(quads, outline.join(), counts, truncated) : null;
        }

        private void classify(BlockPos pos, BlockState state) {
            final BlockState original = level.getBlockState(pos);
            if (original == state) {
                return;
            }
            final int kind = state.isAir() ? KIND_REMOVE : original.isAir() ? KIND_NEW : KIND_REPLACE;
            counts[kind]++;
            kinds.put(new SliceOutline.Cell(pos.getX(), pos.getY(), pos.getZ()), kind);
            if (kind == KIND_REMOVE) {
                return;
            }
            final VoxelShape shape = state.getShape(level, pos);
            final AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
            final TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
            for (final Direction side : Direction.values()) {
                if (reachesBoundary(box, side) && coversFace(pos.relative(side))) {
                    continue;
                }
                quads.add(new Quad(
                    (float) box.minX - INFLATE, (float) box.minY - INFLATE, (float) box.minZ - INFLATE,
                    (float) box.maxX + INFLATE, (float) box.maxY + INFLATE, (float) box.maxZ + INFLATE,
                    pos.getX(), pos.getY(), pos.getZ(), side, sprite));
            }
        }

        private static boolean reachesBoundary(AABB box, Direction side) {
            return side.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? box.max(side.getAxis()) > 0.999 : box.min(side.getAxis()) < 0.001;
        }

        private boolean coversFace(BlockPos neighbour) {
            final BlockState state = stateAt(neighbour);
            return state.canOcclude() && state.isCollisionShapeFullBlock(level, neighbour);
        }

        @Override
        public BlockState stateAt(BlockPos pos) {
            final BlockState planned = placed.get(pos.asLong());
            return planned == null ? level.getBlockState(pos) : planned;
        }

        @Override
        public boolean isProtected(BlockPos pos) {
            if (!level.isLoaded(pos)) {
                truncated = true;
                return true;
            }
            return level.getBlockEntity(pos) != null || stateAt(pos).getBlock() instanceof BlockNode;
        }

        @Override
        public void place(BlockPos pos, BlockState state) {
            if (!level.isOutsideBuildHeight(pos)) {
                placed.put(pos.asLong(), state);
            }
        }
    }
}
