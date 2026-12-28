package cn.jstxjf_.rte.data;

import cn.jstxjf_.rte.block.BlockDirectNode.BlockEntityDirectNode;
import cn.jstxjf_.rte.util.NodeCompromise;
import net.minecraft.world.phys.Vec3;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Angle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class NodeAngleCompromise {

    private static final int ANGLE_STEPS = 180;
    private static final int SAMPLES = 96;

    private NodeAngleCompromise() {
    }

    public record Result(double angleDegrees, List<Double> radii) {
    }

    public static List<Double> radii(Position node, double angleDegrees, List<Rail> rails) {
        final List<Double> radii = new ArrayList<>();
        for (final Rail rail : rails) {
            radii.add(1 / curvature(node, Math.toRadians(angleDegrees), rail));
        }
        return radii;
    }

    public static Result solve(Position node, double currentDegrees, Collection<Rail> connected) {
        final List<Rail> rails = new ArrayList<>();
        for (final Rail rail : connected) {
            if (reactsToNode(rail)) {
                rails.add(rail);
            }
        }
        if (rails.size() < 2) {
            return null;
        }
        final double radians = NodeCompromise.minimize(angle -> sharpest(node, angle, rails), 0, Math.PI, ANGLE_STEPS);
        if (Double.isNaN(radians)) {
            return null;
        }
        final double current = Double.isFinite(currentDegrees) ? Math.toRadians(currentDegrees) : radians;
        final double facing = Math.cos(radians - current) < 0 ? radians + Math.PI : radians;
        return new Result(BlockEntityDirectNode.normalize(Math.toDegrees(facing)), radii(node, Math.toDegrees(radians), rails));
    }

    public static boolean reactsToNode(Rail rail) {
        return ((Object) rail) instanceof RailExtraSupplier extra && extra.getExtraPosition1() != null && extra.getExtraPosition2() != null
            && (!RailExtraSupplier.usesBezierCurve(extra.getPathMode()) || extra.getPathMode() == RailExtraSupplier.PATH_MODE_AUTO_BEZIER);
    }

    private static double sharpest(Position node, double angle, List<Rail> rails) {
        if (rails.size() == 2 && Math.cos(leaving(node, angle, rails.get(0)) - leaving(node, angle, rails.get(1))) > 0) {
            return Double.POSITIVE_INFINITY;
        }
        double sharpest = 0;
        for (final Rail rail : rails) {
            sharpest = Math.max(sharpest, curvature(node, angle, rail));
        }
        return sharpest;
    }

    private static double leaving(Position node, double angle, Rail rail) {
        final RailExtraSupplier extra = (RailExtraSupplier) (Object) rail;
        return RailExtraSupplier.startsAtNode(extra, node) ? towardsOtherEnd(extra, true, angle) : towardsOtherEnd(extra, false, angle);
    }

    private static double towardsOtherEnd(RailExtraSupplier extra, boolean atP1, double angle) {
        final Position p1 = extra.getExtraPosition1();
        final Position p2 = extra.getExtraPosition2();
        final double dx = p2.getX() + extra.getNodeXOffset2() - p1.getX() - extra.getNodeXOffset1();
        final double dz = p2.getZ() + extra.getNodeZOffset2() - p1.getZ() - extra.getNodeZOffset1();
        final double outward = atP1 ? Math.atan2(dz, dx) : Math.atan2(-dz, -dx);
        return Angle.similarFacing((float) Math.toDegrees(outward), (float) Math.toDegrees(angle)) ? angle : angle + Math.PI;
    }

    private static double curvature(Position node, double angle, Rail rail) {
        final RailExtraSupplier extra = (RailExtraSupplier) (Object) rail;
        final boolean atP1 = RailExtraSupplier.startsAtNode(extra, node);
        final double here = towardsOtherEnd(extra, atP1, angle);
        final double there = towardsOtherEnd(extra, !atP1, (atP1 ? extra.getExtraAngle2() : extra.getExtraAngle1()).angleRadians);
        final Rail candidate = BlockEntityDirectNode.rebuildRail(rail,
            BlockEntityDirectNode.normalizeRadians(atP1 ? here : there), BlockEntityDirectNode.normalizeRadians(atP1 ? there : here));
        if (candidate == null) {
            return Double.POSITIVE_INFINITY;
        }
        final RailExtraSupplier shape = (RailExtraSupplier) (Object) candidate;
        final double length = shape.getLength();
        if (!(length > 0) || !Double.isFinite(length)) {
            return Double.POSITIVE_INFINITY;
        }
        final double[] xs = new double[SAMPLES + 1];
        final double[] zs = new double[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            final Vec3 point = shape.getPosition(length * i / SAMPLES);
            xs[i] = point.x;
            zs[i] = point.z;
        }
        return NodeCompromise.sharpestCurvature(xs, zs);
    }
}
