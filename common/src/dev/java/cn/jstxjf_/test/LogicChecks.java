package cn.jstxjf_.test;

import cn.jstxjf_.rte.block.BlockDirectNode.BlockEntityDirectNode;
import cn.jstxjf_.rte.data.RailExtraSupplier;
import cn.jstxjf_.rte.item.CompoundCreatorLogic;
import cn.jstxjf_.rte.scripting.ScriptUseBox;

import java.util.ArrayList;
import java.util.List;

public final class LogicChecks {

    private LogicChecks() {
    }

    public static void run(List<TestResult> out) {
        sliceSegmentCycle(out);
        sliceSerialisationRoundTrip(out);
        namedBlockStateRoundTrip(out);
        useBoxIntersection(out);
        engineOverrideResolution(out);
        verticalCurvePlacement(out);
        nodeGrades(out);
        bezierVerticalCurves(out);
        nodeRestore(out);
        customCurveReload(out);
        nodeAngleCompromise(out);
        unevenReverseCurves(out);
        straightEnds(out);
    }

    private static void unevenReverseCurves(List<TestResult> out) {
        final org.mtr.core.data.Position first = new org.mtr.core.data.Position(0, 64, 0);
        for (final int[] shape : new int[][]{{118, 18, 59, 9}, {118, 26, 59, 9}, {118, 12, 59, 9}, {150, 20, 40, 8}, {90, 20, 30, 3}}) {
            final String name = "rail/node-compromise-reverse-" + shape[0] + "-" + shape[1] + "-" + shape[2] + "-" + shape[3];
            try {
                final org.mtr.core.data.Position node = new org.mtr.core.data.Position(shape[0], 64, shape[1]);
                final org.mtr.core.data.Position last = new org.mtr.core.data.Position(shape[0] + shape[2], 64, shape[1] + shape[3]);
                final List<org.mtr.core.data.Rail> rails = List.of(
                    nodeRail(node, first, Math.PI, 0, true, false), nodeRail(node, last, 0, Math.PI, true, false));
                final cn.jstxjf_.rte.data.NodeAngleCompromise.Result result = cn.jstxjf_.rte.data.NodeAngleCompromise.solve(node, 0, rails);
                if (result == null) {
                    out.add(TestResult.fail(name, "no angle"));
                    continue;
                }
                final double chosen = java.util.Collections.min(result.radii());
                final double longBest = Math.toDegrees(2 * Math.atan2(shape[1], shape[0]));
                final double shortBest = Math.toDegrees(2 * Math.atan2(shape[3], shape[2]));
                final List<Double> atLong = cn.jstxjf_.rte.data.NodeAngleCompromise.radii(node, longBest, rails);
                final List<Double> atShort = cn.jstxjf_.rte.data.NodeAngleCompromise.radii(node, shortBest, rails);
                final boolean ok = chosen >= java.util.Collections.min(atLong) * 0.99 && chosen >= java.util.Collections.min(atShort) * 0.99;
                out.add(TestResult.check(name, ok, String.format(java.util.Locale.ROOT, "angle %.2f radii %s; long side alone %.2f %s; short side alone %.2f %s",
                    result.angleDegrees(), rounded(result.radii()), longBest, rounded(atLong), shortBest, rounded(atShort))));
            } catch (Throwable e) {
                out.add(TestResult.fail(name, e.toString()));
            }
        }
    }

    private static String rounded(List<Double> values) {
        return values.stream().map(value -> String.format(java.util.Locale.ROOT, "%.0f", value)).toList().toString();
    }

    private static void straightEnds(List<TestResult> out) {
        final org.mtr.core.data.Position corner = new org.mtr.core.data.Position(0, 64, 0);
        final org.mtr.core.data.Position far = new org.mtr.core.data.Position(100, 64, 60);
        for (final boolean storedFromCorner : new boolean[]{true, false}) {
            final String name = "rail/straight-ends-" + (storedFromCorner ? "forward" : "backward");
            try {
                final org.mtr.core.data.Rail rail = nodeRail(corner, far, 0, Math.toRadians(270), storedFromCorner, false);
                final double[] ends = cn.jstxjf_.rte.data.RailAngleExtra.straightEnds(rail);
                final boolean cornerFirst = cn.jstxjf_.rte.data.RailExtraSupplier.startsAtNode((cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail, corner);
                final double atCorner = ends[cornerFirst ? 0 : 1];
                final double atFar = ends[cornerFirst ? 1 : 0];
                out.add(TestResult.check(name, Math.abs(atCorner - 40) < 0.5 && atFar < 0.5, "corner " + atCorner + ", far " + atFar));
            } catch (Throwable e) {
                out.add(TestResult.fail(name, e.toString()));
            }
        }
    }

    private static void nodeRestore(List<TestResult> out) {
        final String name = "rail/node-restore";
        try {
            final int[] updates = {0};
            final var node = new BlockEntityDirectNode(new org.mtr.mapping.holder.BlockPos(0, 64, 0),
                    new org.mtr.mapping.holder.BlockState(cn.jstxjf_.rte.block.RTEBlocks.directNode().defaultBlockState())) {
                @Override
                public void scheduleUpdateRailwayData() {
                    updates[0]++;
                }
            };
            final var tag = new org.mtr.mapping.holder.CompoundTag();
            tag.putDouble(BlockEntityDirectNode.KEY_ANGLE, 45);
            tag.putDouble(BlockEntityDirectNode.KEY_Z_OFFSET, 0.25);
            node.readCompoundTag(tag);
            final boolean restored = updates[0] == 0 && node.getAngleDegrees() == 45 && node.getZOffset() == 0.25;
            tag.putDouble(BlockEntityDirectNode.KEY_ANGLE, 60);
            node.readCompoundTag(tag, true);
            node.readCompoundTag(tag, true);
            out.add(TestResult.check(name, restored && updates[0] == 1 && node.getAngleDegrees() == 60,
                    "restored=" + restored + ", updates=" + updates[0]));
        } catch (Throwable e) {
            out.add(TestResult.fail(name, e.toString()));
        }
    }

    private static void customCurveReload(List<TestResult> out) {
        for (final int mode : new int[]{RailExtraSupplier.PATH_MODE_MANUAL_BEZIER, RailExtraSupplier.PATH_MODE_CURVE_FITTING}) {
            final String name = "rail/custom-curve-reload-" + mode;
            try {
                final var rail = nodeRail(new org.mtr.core.data.Position(0, 64, 0),
                        new org.mtr.core.data.Position(64, 64, 0), 0, Math.PI, true, false);
                final RailExtraSupplier extra = (RailExtraSupplier) (Object) rail;
                extra.setNodeZOffset1(0.25);
                extra.setPathModeRaw(mode);
                final var curve = new cn.jstxjf_.rte.data.BezierCurve(0.1,
                        0, 64, 0, 20, 66, 12, 41, 68, 9, 64, 64, 0);
                extra.setBezier(curve);
                final var loaded = new org.mtr.core.data.Rail(new org.mtr.core.serializer.JsonReader(
                        org.mtr.core.tool.Utilities.getJsonObjectFromData(rail)));
                final RailExtraSupplier saved = (RailExtraSupplier) (Object) loaded;
                boolean matches = saved.getPathMode() == mode && saved.getNodeZOffset1() == 0.25
                        && !cn.jstxjf_.rte.data.NodeAngleCompromise.reactsToNode(loaded)
                        && saved.getBezierCurve() != null && saved.getBezierCurve().getPoints().size() == curve.getPoints().size();
                for (int i = 0; matches && i < curve.getPoints().size(); i++) {
                    matches = saved.getBezierCurve().getPoints().get(i).distanceToSquared(curve.getPoints().get(i)) < 1E-12;
                }
                out.add(TestResult.check(name, matches, "mode=" + saved.getPathMode() + ", offset=" + saved.getNodeZOffset1()));
            } catch (Throwable e) {
                out.add(TestResult.fail(name, e.toString()));
            }
        }
    }

    private static void nodeAngleCompromise(List<TestResult> out) {
        final org.mtr.core.data.Position node = new org.mtr.core.data.Position(-29, 64, 29);
        final org.mtr.core.data.Position west = new org.mtr.core.data.Position(-100, 64, 0);
        final org.mtr.core.data.Position south = new org.mtr.core.data.Position(0, 64, 100);
        for (final boolean storedFromNode : new boolean[]{true, false}) {
            for (final boolean bezier : new boolean[]{false, true}) {
                for (final double current : new double[]{10, 200}) {
                    final String name = "rail/node-compromise-" + (storedFromNode ? "from" : "to") + "-" + (bezier ? "bezier" : "arc") + "-" + (int) current;
                    try {
                        final List<org.mtr.core.data.Rail> rails = List.of(
                            nodeRail(node, west, Math.toRadians(180), 0, storedFromNode, bezier),
                            nodeRail(node, south, Math.toRadians(90), Math.toRadians(270), storedFromNode, bezier));
                        final cn.jstxjf_.rte.data.NodeAngleCompromise.Result result = cn.jstxjf_.rte.data.NodeAngleCompromise.solve(node, current, rails);
                        final double expected = current == 10 ? 45 : 225;
                        final boolean ok = result != null && Math.abs(result.angleDegrees() - expected) < 1
                            && result.radii().size() == 2 && Math.abs(result.radii().get(0) / result.radii().get(1) - 1) < 0.05
                            && (bezier || Math.abs(result.radii().get(0) - 99) < 2)
                            && java.util.Collections.min(result.radii()) >= java.util.Collections.min(cn.jstxjf_.rte.data.NodeAngleCompromise.radii(node, expected - 5, rails))
                            && java.util.Collections.min(result.radii()) >= java.util.Collections.min(cn.jstxjf_.rte.data.NodeAngleCompromise.radii(node, expected + 5, rails));
                        out.add(TestResult.check(name, ok, String.valueOf(result)));
                    } catch (Throwable e) {
                        out.add(TestResult.fail(name, e.toString()));
                    }
                }
            }
        }
        try {
            out.add(TestResult.check("rail/node-compromise-single", cn.jstxjf_.rte.data.NodeAngleCompromise.solve(node, 0,
                List.of(nodeRail(node, west, Math.PI, 0, true, false))) == null, "one rail has nothing to balance"));
        } catch (Throwable e) {
            out.add(TestResult.fail("rail/node-compromise-single", e.toString()));
        }
    }

    private static org.mtr.core.data.Rail nodeRail(org.mtr.core.data.Position node, org.mtr.core.data.Position other, double nodeRad, double otherRad, boolean storedFromNode, boolean bezier) {
        final org.mtr.core.tool.Angle nodeAngle = org.mtr.core.tool.Angle.fromAngle((float) Math.toDegrees(nodeRad));
        final org.mtr.core.tool.Angle otherAngle = org.mtr.core.tool.Angle.fromAngle((float) Math.toDegrees(otherRad));
        final org.mtr.core.data.Rail rail = cn.jstxjf_.rte.compat.RailFactory.newRail(storedFromNode ? node : other, storedFromNode ? nodeAngle : otherAngle,
            storedFromNode ? other : node, storedFromNode ? otherAngle : nodeAngle,
            org.mtr.core.data.Rail.Shape.QUADRATIC, 0, new org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList<>(),
            80, 80, false, false, true, false, true, org.mtr.core.data.TransportMode.TRAIN);
        if (bezier) {
            final cn.jstxjf_.rte.data.RailExtraSupplier extra = (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail;
            extra.setExtraAngle1Rad(storedFromNode ? nodeRad : otherRad);
            extra.setExtraAngle2Rad(storedFromNode ? otherRad : nodeRad);
            extra.setPathModeRaw(cn.jstxjf_.rte.data.RailExtraSupplier.PATH_MODE_AUTO_BEZIER);
            extra.regenerateAutoBezier();
        }
        return rail;
    }

    private static void bezierVerticalCurves(List<TestResult> out) {
        for (final float radius : new float[]{0, -1, 300, 1E6F}) {
            for (final double[] pitches : new double[][]{{0, 0}, {2, 0}, {-1, 3}}) {
                for (final double offset : new double[]{0, 0.4}) {
                    final String name = "rail/bezier-vertical-" + (int) radius + "-" + pitches[0] + "-" + pitches[1] + "-" + offset;
                    try {
                        final String problem = bezierProblem(radius, pitches[0], pitches[1], offset);
                        out.add(TestResult.check(name, problem == null, problem == null ? "plan, ends, train path, save and rebuild agree" : problem));
                    } catch (Throwable e) {
                        out.add(TestResult.fail(name, e.toString()));
                    }
                }
            }
        }
    }

    private static String bezierProblem(float radius, double pitch1, double pitch2, double offset) {
        final org.mtr.core.data.Position start = new org.mtr.core.data.Position(0, 64, 0);
        final org.mtr.core.data.Position end = new org.mtr.core.data.Position(90, 68, 50);
        final org.mtr.core.tool.Angle angle1 = org.mtr.core.tool.Angle.E;
        final org.mtr.core.tool.Angle angle2 = org.mtr.core.tool.Angle.N;
        final org.mtr.core.data.Rail rail = cn.jstxjf_.rte.compat.RailFactory.newRail(start, angle1, end, angle2,
            org.mtr.core.data.Rail.Shape.QUADRATIC, 0, new org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList<>(),
            80, 80, false, false, true, false, true, org.mtr.core.data.TransportMode.TRAIN);
        final cn.jstxjf_.rte.data.RailExtraSupplier extra = (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail;
        extra.setExtraAngle1Rad(0);
        extra.setExtraAngle2Rad(-Math.PI / 2);
        extra.setNodePitch1(pitch1);
        extra.setNodePitch2(pitch2);
        extra.setNodeYOffset1(offset);
        extra.setNodeXOffset2(offset);
        extra.setPathModeRaw(cn.jstxjf_.rte.data.RailExtraSupplier.PATH_MODE_AUTO_BEZIER);
        extra.regenerateAutoBezier();
        final double length = extra.getLength();
        final net.minecraft.world.phys.Vec3[] original = new net.minecraft.world.phys.Vec3[25];
        for (int i = 0; i < original.length; i++) {
            original[i] = extra.getPosition(length * i / 24);
        }
        extra.setVerticalCurveRadius(radius);
        if (differs(length, extra.getLength())) {
            return "length changed from " + length + " to " + extra.getLength();
        }
        if (radius >= 0) {
            final double leaving1 = cn.jstxjf_.rte.data.RailExtraSupplier.gradeLeavingNode(extra, true);
            final double leaving2 = cn.jstxjf_.rte.data.RailExtraSupplier.gradeLeavingNode(extra, false);
            if (Math.abs(leaving1 - Math.tan(Math.toRadians(pitch1))) > 0.005 || Math.abs(leaving2 - Math.tan(Math.toRadians(pitch2))) > 0.005) {
                return "end grades " + leaving1 + " and " + leaving2;
            }
        }
        final cn.jstxjf_.rte.data.RailExtraSupplier loadedExtra = (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) new org.mtr.core.data.Rail(
            new org.mtr.core.serializer.JsonReader(org.mtr.core.tool.Utilities.getJsonObjectFromData(rail)));
        final cn.jstxjf_.rte.data.RailExtraSupplier rebuiltExtra =
            (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) cn.jstxjf_.rte.util.RailRebuildHelper.rebuildFromCurrentState(rail);
        final cn.jstxjf_.rte.data.RailExtraSupplier reversedExtra =
            (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) extra.getTransposition();
        //#if MC<12101
        final org.mtr.core.data.PathData forward = new org.mtr.core.data.PathData(rail, 0, 0, 0, 0, length, start, angle1, end, angle2);
        final org.mtr.core.data.PathData backward = new org.mtr.core.data.PathData(rail, 0, 0, 0, 0, length, end, angle2, start, angle1);
        //#endif
        double largestChange = 0;
        for (int i = 0; i <= 24; i++) {
            final double distance = length * i / 24;
            final net.minecraft.world.phys.Vec3 point = extra.getPosition(distance);
            if (differs(original[i].x, point.x) || differs(original[i].z, point.z)) {
                return "plan changed at " + distance;
            }
            largestChange = Math.max(largestChange, Math.abs(original[i].y - point.y));
            if ((i == 0 || i == 24) && differs(original[i].y, point.y)) {
                return "end moved from " + original[i].y + " to " + point.y;
            }
            if (differs(point.y, extra.getPositionY(distance))) {
                return "height query differs at " + distance;
            }
            if (differs(point.y, loadedExtra.getPosition(distance).y)) {
                return "saved rail differs at " + distance;
            }
            if (differs(point.y, rebuiltExtra.getPosition(distance).y)) {
                return "rebuilt rail differs at " + distance;
            }
            if (Math.abs(point.y - reversedExtra.getPosition(reversedExtra.getLength() * (24 - i) / 24).y) > 0.02) {
                return "reversed rail differs at " + distance + ": " + point.y + " and " + reversedExtra.getPosition(reversedExtra.getLength() * (24 - i) / 24).y;
            }
            //#if MC<12101
            if (differs(point.y, forward.getPosition(distance).y()) || differs(point.y, backward.getPosition(length - distance).y())) {
                return "train path differs at " + distance;
            }
            //#endif
        }
        return (radius != 0) == (largestChange > 0.01) ? null : "largest height change " + largestChange;
    }

    private static void nodeGrades(List<TestResult> out) {
        final org.mtr.core.data.Position west = new org.mtr.core.data.Position(0, 64, 0);
        for (final boolean eastward : new boolean[]{true, false}) {
            for (final int endY : new int[]{60, 64, 68}) {
                for (final double[] grades : new double[][]{{-0.04, Double.NaN}, {Double.NaN, 0.05}, {-0.02, 0.03}, {0.04, 0.04}}) {
                    final String name = "rail/node-grade-" + (eastward ? "east" : "west") + "-" + endY + "-" + grades[0] + "-" + grades[1];
                    try {
                        final org.mtr.core.data.Position east = new org.mtr.core.data.Position(120, endY, 0);
                        final String problem = railProblem(eastward ? west : east, eastward ? east : west, 0, 0, grades[0], grades[1]);
                        out.add(TestResult.check(name, problem == null, problem == null ? "rail, train path, save and rebuild agree" : problem));
                    } catch (Throwable e) {
                        out.add(TestResult.fail(name, e.toString()));
                    }
                }
            }
        }
    }

    private static void verticalCurvePlacement(List<TestResult> out) {
        final org.mtr.core.data.Position low = new org.mtr.core.data.Position(0, 64, 0);
        final org.mtr.core.data.Position high = new org.mtr.core.data.Position(120, 68, 0);
        for (final boolean climbing : new boolean[]{true, false}) {
            for (int placement = 0; placement <= 2; placement++) {
                for (final float radius : new float[]{0, -1, 700}) {
                    final String name = "rail/vertical-curve-" + (climbing ? "up" : "down") + "-" + placement + "-" + (int) radius;
                    try {
                        final String problem = verticalCurveProblem(climbing ? low : high, climbing ? high : low, placement, radius);
                        out.add(TestResult.check(name, problem == null, problem == null ? "rail, train path, save and rebuild agree" : problem));
                    } catch (Throwable e) {
                        out.add(TestResult.fail(name, e.toString()));
                    }
                }
            }
        }
    }

    private static String verticalCurveProblem(org.mtr.core.data.Position start, org.mtr.core.data.Position end, int placement, float radius) {
        return railProblem(start, end, placement, radius, Double.NaN, Double.NaN);
    }

    private static String railProblem(org.mtr.core.data.Position start, org.mtr.core.data.Position end, int placement, float radius, double grade1, double grade2) {
        final org.mtr.core.tool.Angle angle = start.getX() < end.getX() ? org.mtr.core.tool.Angle.E : org.mtr.core.tool.Angle.W;
        final org.mtr.core.data.Rail rail = cn.jstxjf_.rte.compat.RailFactory.newRail(start, angle, end, angle.getOpposite(),
            org.mtr.core.data.Rail.Shape.QUADRATIC, 0, new org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList<>(),
            80, 80, false, false, true, false, true, org.mtr.core.data.TransportMode.TRAIN);
        final cn.jstxjf_.rte.data.RailExtraSupplier extra = (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) rail;
        extra.setVerticalCurveRadius(radius);
        extra.setVerticalCurvePlacement(placement);
        extra.setNodeGrade1(grade1);
        extra.setNodeGrade2(grade2);
        final double leaving1 = cn.jstxjf_.rte.data.RailExtraSupplier.gradeLeavingNode(extra, true);
        final double leaving2 = cn.jstxjf_.rte.data.RailExtraSupplier.gradeLeavingNode(extra, false);
        if (extra.hasNodeGrade() && (differs(Double.isFinite(grade1) ? grade1 : 0, leaving1) || differs(Double.isFinite(grade2) ? -grade2 : 0, leaving2))) {
            return "node grades " + leaving1 + " and " + leaving2;
        }
        final double length = extra.getLength();
        if (Math.abs(extra.getPosition(0).y - start.getY()) > 1E-3 || Math.abs(extra.getPosition(length).y - end.getY()) > 1E-3) {
            return "ends at " + extra.getPosition(0).y + " and " + extra.getPosition(length).y;
        }
        final double startSlope = Math.abs(extra.getPosition(0.5).y - extra.getPosition(0).y) * 2;
        final double endSlope = Math.abs(extra.getPosition(length).y - extra.getPosition(length - 0.5).y) * 2;
        final boolean lowAtStart = start.getY() < end.getY();
        final double lowSlope = lowAtStart ? startSlope : endSlope;
        final double highSlope = lowAtStart ? endSlope : startSlope;
        if (!extra.hasNodeGrade() && radius >= 0 && ((lowSlope < 0.01) != (placement != 2) || (highSlope < 0.01) != (placement != 1))) {
            return "slopes " + lowSlope + " at the low end and " + highSlope + " at the high end";
        }
        final org.mtr.core.data.Rail loaded = new org.mtr.core.data.Rail(new org.mtr.core.serializer.JsonReader(
            org.mtr.core.tool.Utilities.getJsonObjectFromData(rail)));
        final cn.jstxjf_.rte.data.RailExtraSupplier loadedExtra = (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) loaded;
        final cn.jstxjf_.rte.data.RailExtraSupplier rebuiltExtra =
            (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) cn.jstxjf_.rte.util.RailRebuildHelper.rebuildFromCurrentState(rail);
        final cn.jstxjf_.rte.data.RailExtraSupplier reversedExtra =
            (cn.jstxjf_.rte.data.RailExtraSupplier) (Object) extra.getTransposition();
        final cn.jstxjf_.rte.track.RailTrackPath trackPath = new cn.jstxjf_.rte.track.RailTrackPath(rail);
        final boolean trackFromStart = extra.railMathStartsAtPosition1();
        //#if MC<12101
        final org.mtr.core.data.PathData forward = new org.mtr.core.data.PathData(rail, 0, 0, 0, 0, length, start, angle, end, angle.getOpposite());
        final org.mtr.core.data.PathData backward = new org.mtr.core.data.PathData(rail, 0, 0, 0, 0, length, end, angle.getOpposite(), start, angle);
        final org.mtr.core.data.PathData reversedPath = new org.mtr.core.data.PathData((org.mtr.core.data.Rail) (Object) reversedExtra, 0, 0, 0, 0, length, start, angle, end, angle.getOpposite());
        //#endif
        for (int i = 0; i <= 24; i++) {
            final double distance = length * i / 24;
            final double expected = extra.getPosition(distance).y;
            if (differs(expected, loadedExtra.getPosition(distance).y)) {
                return "saved rail differs at " + distance;
            }
            if (differs(expected, rebuiltExtra.getPosition(distance).y)) {
                return "rebuilt rail differs at " + distance;
            }
            if (differs(expected, reversedExtra.getPosition(length - distance).y)) {
                return "reversed rail differs at " + distance + ": rail " + expected + ", reversed " + reversedExtra.getPosition(length - distance).y
                    + ", lengths " + length + " and " + reversedExtra.getLength();
            }
            final double expectedX = extra.getPosition(distance).x;
            if (differs(expectedX, reversedExtra.getPosition(length - distance).x)) {
                return "reversed rail runs sideways at " + distance + ": rail " + expectedX + ", reversed " + reversedExtra.getPosition(length - distance).x;
            }
            if (differs(expected, trackPath.sampleByDistance(trackFromStart ? distance : length - distance).position().y)) {
                return "track tools differ at " + distance;
            }
            //#if MC<12101
            if (differs(expectedX, reversedPath.getPosition(distance).x())) {
                return "train on the reversed rail is at " + reversedPath.getPosition(distance).x() + " instead of " + expectedX;
            }
            if (differs(expected, forward.getPosition(distance).y()) || differs(expected, backward.getPosition(length - distance).y())) {
                return "train path differs at " + distance + ": rail " + expected + ", forward " + forward.getPosition(distance).y()
                    + ", backward " + backward.getPosition(length - distance).y();
            }
            //#endif
        }
        return null;
    }

    private static boolean differs(double expected, double actual) {
        return !(Math.abs(expected - actual) < 1E-3);
    }

    private static void sliceSegmentCycle(List<TestResult> out) {
        final CompoundCreatorLogic.SliceTask task = new CompoundCreatorLogic.SliceTask();
        task.segments.add(new CompoundCreatorLogic.Segment(lumpsOf(task, "A"), 3));
        task.segments.add(new CompoundCreatorLogic.Segment(lumpsOf(task, "B"), 5));

        final double cycle = task.segmentCycleLength();
        out.add(TestResult.check("slice/cycle-length", cycle == 8,
            "expected 8, got " + cycle));

        final boolean ok = task.lumpsAt(0) == task.segments.get(0).lumps
            && task.lumpsAt(2.9) == task.segments.get(0).lumps
            && task.lumpsAt(3) == task.segments.get(1).lumps
            && task.lumpsAt(7.9) == task.segments.get(1).lumps
            && task.lumpsAt(8) == task.segments.get(0).lumps
            && task.lumpsAt(-1) == task.segments.get(1).lumps;
        out.add(TestResult.check("slice/segment-lookup", ok,
            ok ? "0..3 -> A, 3..8 -> B, wraps and handles negatives"
               : "segment boundaries or wrap-around are wrong"));
    }

    private static List<CompoundCreatorLogic.Lump> lumpsOf(CompoundCreatorLogic.SliceTask task, String tag) {
        final List<CompoundCreatorLogic.Lump> lumps = new ArrayList<>();
        for (int i = 0; i < task.width * task.height; i++) {
            lumps.add(new CompoundCreatorLogic.Lump(null, true));
        }
        return lumps;
    }

    private static void sliceSerialisationRoundTrip(List<TestResult> out) {
        try {
            final CompoundCreatorLogic.SliceTask task = new CompoundCreatorLogic.SliceTask();
            task.name = "selftest";
            task.increment = 0.5;
            task.pierInterval = 8;
            task.pierDepth = 20;
            task.segments.add(new CompoundCreatorLogic.Segment(lumpsOf(task, "A"), 3));
            task.segments.add(new CompoundCreatorLogic.Segment(lumpsOf(task, "B"), 5));

            final CompoundCreatorLogic.SliceTask restored =
                new CompoundCreatorLogic.SliceTask(task.toCompoundTag());

            final boolean ok = restored.segments.size() == 2
                && restored.segments.get(0).length == 3
                && restored.segments.get(1).length == 5
                && restored.pierInterval == 8
                && restored.pierDepth == 20;
            out.add(TestResult.check("slice/nbt-round-trip", ok,
                ok ? "segments, pier interval and depth survive save/load"
                   : "restored " + restored.segments.size() + " segments, pier "
                     + restored.pierInterval + "/" + restored.pierDepth));
        } catch (Throwable e) {
            out.add(TestResult.fail("slice/nbt-round-trip", e.toString()));
        }
    }

    private static void namedBlockStateRoundTrip(List<TestResult> out) {
        try {
            final org.mtr.mapping.holder.BlockState state = new org.mtr.mapping.holder.BlockState(
                net.minecraft.world.level.block.Blocks.OAK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING,
                        net.minecraft.core.Direction.EAST)
                    .setValue(net.minecraft.world.level.block.StairBlock.WATERLOGGED, true));

            final String described = CompoundCreatorLogic.Lump.describeState(state);
            final org.mtr.mapping.holder.BlockState parsed = CompoundCreatorLogic.Lump.parseState(described);

            final boolean ok = parsed != null && parsed.data == state.data;
            out.add(TestResult.check("slice/block-name-round-trip", ok,
                ok ? described : "described as " + described + ", parsed back differently"));
        } catch (Throwable e) {
            out.add(TestResult.fail("slice/block-name-round-trip", e.toString()));
        }
    }

    private static void useBoxIntersection(List<TestResult> out) {
        final ScriptUseBox box = new ScriptUseBox("probe", 0, -1, 0, -1, 1, 2, 1);

        final double hit = box.intersect(0, 1, -5, 0, 0, 1, 10);
        out.add(TestResult.check("use-box/head-on", hit >= 3.9 && hit <= 4.1,
            "ray from z=-5 toward +z should enter at 4.0, got " + round(hit)));

        final double miss = box.intersect(0, 5, -5, 0, 0, 1, 10);
        out.add(TestResult.check("use-box/miss-above", miss < 0,
            "ray above the box must miss, got " + round(miss)));

        final double short_ = box.intersect(0, 1, -5, 0, 0, 1, 2);
        out.add(TestResult.check("use-box/range-limit", short_ < 0,
            "hit beyond max distance must be rejected, got " + round(short_)));

        final ScriptUseBox swapped = new ScriptUseBox("swapped", 0, 1, 2, 1, -1, 0, -1);
        out.add(TestResult.check("use-box/corner-order",
            swapped.minX == -1 && swapped.maxY == 2,
            "corners given in reverse order must normalise"));
    }

    private static void engineOverrideResolution(List<TestResult> out) {
        final java.util.Map<String, String> saved =
            cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy.snapshot();
        try {
            final java.util.Map<String, String> overrides = new java.util.LinkedHashMap<>();
            overrides.put("train_alpha", "graal");
            overrides.put("wh_*", "graal");
            overrides.put("wh_special_*", "rhino");
            cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy.restore(overrides);

            final var exact = cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy
                .resolve("train_alpha", "rhino", "");
            final var wildcard = cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy
                .resolve("wh_05a02", "rhino", "");
            final var longest = cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy
                .resolve("wh_special_1", "rhino", "");
            final var fallback = cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy
                .resolve("unrelated", "rhino", "");

            final boolean ok =
                exact == cn.jstxjf_.rte.scripting.engine.ScriptEngineType.GRAAL
                && wildcard == cn.jstxjf_.rte.scripting.engine.ScriptEngineType.GRAAL
                && longest == cn.jstxjf_.rte.scripting.engine.ScriptEngineType.RHINO
                && fallback == cn.jstxjf_.rte.scripting.engine.ScriptEngineType.RHINO;
            out.add(TestResult.check("engine/override-precedence", ok,
                ok ? "exact > longest wildcard > global"
                   : "exact=" + exact + " wildcard=" + wildcard
                     + " longest=" + longest + " fallback=" + fallback));
        } catch (Throwable e) {
            out.add(TestResult.fail("engine/override-precedence", e.toString()));
        } finally {
            cn.jstxjf_.rte.scripting.engine.ScriptEnginePolicy.restore(saved);
        }
    }

    private static String round(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
