package cn.jstxjf_.rte.item;

import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.gfx.math.Matrix4f;
import cn.jstxjf_.rte.gfx.math.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.mtr.core.data.Rail;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SlicePlan {

    public interface Target {

        BlockState stateAt(BlockPos pos);

        boolean isProtected(BlockPos pos);

        void place(BlockPos pos, BlockState state);
    }

    private final CompoundCreatorLogic.SliceTask task;
    private final Rail rail;
    private final RailExtraSupplier railExtra;
    private final boolean reversed;
    private final int minBuildHeight;
    private final double railLength;
    private final double sectionLength;
    private final double increment;
    private final int width;
    private final int height;
    private final double[] starts;
    private final Set<Long> placedPositions = new HashSet<>();

    private int startIndex;
    private double distance;
    private Vec3 last;

    public SlicePlan(Rail rail, CompoundCreatorLogic.SliceTask task, boolean reversed, int minBuildHeight) {
        this.task = task;
        this.rail = rail;
        this.railExtra = (RailExtraSupplier) (Object) rail;
        this.reversed = reversed;
        this.minBuildHeight = minBuildHeight;
        this.railLength = railExtra.getLength();
        this.sectionLength = task.length == null ? railLength : Math.max(0, task.length);
        this.increment = Math.max(0.1, task.increment);
        this.width = Math.max(1, task.width);
        this.height = Math.max(1, task.height);
        this.starts = buildStarts(task, railLength);
        this.distance = starts.length == 0 ? railLength : starts[0];
        this.last = starts.length == 0 ? positionAt(0) : positionAt(distance);
    }

    public double railLength() {
        return railLength;
    }

    public double distance() {
        return distance;
    }

    public boolean advance(Target target) {
        if (startIndex >= starts.length) {
            return true;
        }

        final double sectionStart = starts[startIndex];
        final double sectionEnd = task.length == null ? railLength : Math.min(railLength, sectionStart + sectionLength);
        if (distance >= sectionEnd) {
            startIndex++;
            if (startIndex >= starts.length) {
                return true;
            }
            distance = starts[startIndex];
            last = positionAt(distance);
            return false;
        }

        distance += increment;
        if (distance >= railLength - 0.1) {
            startIndex = starts.length;
            return true;
        }

        final Vec3 next = positionAt(distance);
        final double middle = distance - increment / 2;
        final Matrix4f matrix = createTransform(last, next, middle);
        last = next;

        final List<CompoundCreatorLogic.Lump> activeLumps = task.lumpsAt(middle - task.start);
        matrix.translate(width / 2F - 0.5F, height / 2F - 0.5F, 0);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                final int lumpIndex = y * width + x;
                if (lumpIndex < activeLumps.size()) {
                    placeLump(target, activeLumps.get(lumpIndex), matrix);
                }
                matrix.translate(-1, 0, 0);
            }
            matrix.translate(width, -1, 0);
        }

        if (shouldPlacePier(middle)) {
            placePier(target, next);
        }
        return false;
    }

    public static boolean walksAgainstRail(RailExtraSupplier railExtra, Player player) {
        final double railLength = railExtra.getLength();
        if (player == null || railLength <= 0) {
            return false;
        }
        final double step = Math.min(1, railLength);
        final Vec3 start = railExtra.getPosition(0);
        final Vec3 end = railExtra.getPosition(railLength);
        final boolean nearStart = player.position().distanceToSqr(start) <= player.position().distanceToSqr(end);
        final Vec3 from = nearStart ? start : railExtra.getPosition(railLength - step);
        final Vec3 to = nearStart ? railExtra.getPosition(step) : end;
        final Vec3 look = player.getLookAngle();
        return SliceDirection.reversed(look.x, look.z, to.x - from.x, to.z - from.z);
    }

    private boolean shouldPlacePier(double along) {
        if (task.pierInterval <= 0 || task.pierDepth <= 0) {
            return false;
        }
        final double previous = along - increment;
        return Math.floor(along / task.pierInterval) > Math.floor(previous / task.pierInterval);
    }

    private void placePier(Target target, Vec3 position) {
        final CompoundCreatorLogic.Lump pierLump = pierLump();
        if (pierLump == null || pierLump.blockState == null) {
            return;
        }
        final int baseX = (int) Math.floor(position.x);
        final int baseZ = (int) Math.floor(position.z);
        int y = (int) Math.floor(position.y) - 1;
        for (int placed = 0; placed < task.pierDepth && y > minBuildHeight; placed++, y--) {
            if (placed > 0 && !target.stateAt(new BlockPos(baseX, y, baseZ)).isAir()) {
                break;
            }
            final Matrix4f pierMatrix = new Matrix4f();
            pierMatrix.translate(baseX + 0.5F, y + 0.5F, baseZ + 0.5F);
            placeLump(target, pierLump, pierMatrix);
        }
    }

    private CompoundCreatorLogic.Lump pierLump() {
        final List<CompoundCreatorLogic.Lump> source = task.lumps;
        if (source == null || source.isEmpty()) {
            return null;
        }
        final int centre = (height / 2) * width + (width / 2);
        if (centre < source.size() && source.get(centre).blockState != null) {
            return source.get(centre);
        }
        for (final CompoundCreatorLogic.Lump lump : source) {
            if (lump.blockState != null) {
                return lump;
            }
        }
        return null;
    }

    private Vec3 positionAt(double walked) {
        return railExtra.getPosition(SliceDirection.railDistance(reversed, walked, railLength));
    }

    private Matrix4f createTransform(Vec3 start, Vec3 end, double rollDistance) {
        final Matrix4f matrix = new Matrix4f();
        matrix.translate((float) start.x, (float) start.y, (float) start.z);

        if (task.useYaw) {
            matrix.rotateY((float) Math.atan2(end.x - start.x, end.z - start.z));
        }

        if (task.usePitch) {
            final double dx = end.x - start.x;
            final double dz = end.z - start.z;
            matrix.rotateX((float) Math.atan2(end.y - start.y, Math.sqrt(dx * dx + dz * dz)));
        }

        if (task.useRoll) {
            final float railRoll = RailExtraSupplier.getRollAngle(rail, SliceDirection.railDistance(reversed, rollDistance, railLength));
            matrix.rotateZ(reversed ? -railRoll : railRoll);
        }

        return matrix;
    }

    private void placeLump(Target target, CompoundCreatorLogic.Lump lump, Matrix4f matrix) {
        if (lump == null || lump.blockState == null) {
            return;
        }

        final Vector3f position = matrix.getTranslationPart();
        final BlockPos blockPos = new BlockPos(
            (int) Math.floor(position.x()),
            (int) Math.floor(position.y()),
            (int) Math.floor(position.z())
        );
        final long key = blockPos.asLong();

        if (placedPositions.contains(key)) {
            return;
        }
        if (!lump.replacement && !target.stateAt(blockPos).isAir()) {
            return;
        }
        if (target.isProtected(blockPos)) {
            return;
        }

        target.place(blockPos, rotateState(lump.blockState.data, matrix));
        placedPositions.add(key);
    }

    private static BlockState rotateState(BlockState state, Matrix4f matrix) {
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, rotateDirection(state.getValue(BlockStateProperties.FACING), matrix));
        } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotateDirection(state.getValue(BlockStateProperties.HORIZONTAL_FACING), matrix));
        } else if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) {
            return state.setValue(BlockStateProperties.FACING_HOPPER, rotateDirection(state.getValue(BlockStateProperties.FACING_HOPPER), matrix));
        }
        return state;
    }

    private static Direction rotateDirection(Direction direction, Matrix4f matrix) {
        if (direction == Direction.UP || direction == Direction.DOWN) {
            return direction;
        }

        final Vector3f vector = switch (direction) {
            case SOUTH -> new Vector3f(0, 0, 1);
            case EAST -> new Vector3f(1, 0, 0);
            case WEST -> new Vector3f(-1, 0, 0);
            default -> new Vector3f(0, 0, -1);
        };
        final Vector3f transformed = matrix.transform3(vector);
        return Direction.fromYRot(Math.toDegrees(Math.atan2(transformed.x(), -transformed.z())));
    }

    private static double[] buildStarts(CompoundCreatorLogic.SliceTask task, double railLength) {
        final List<Double> result = new ArrayList<>();
        if (task.start < railLength) {
            if (task.interval != null && task.length != null) {
                final double step = task.length + task.interval;
                if (step > 0) {
                    for (double current = task.start; current + step < railLength; current += step) {
                        result.add(current);
                    }
                }
            }
            if (result.isEmpty()) {
                result.add(task.start);
            }
        }
        return result.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
