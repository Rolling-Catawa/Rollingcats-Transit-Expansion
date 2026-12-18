package cn.jstxjf_.rte.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SliceOutline {

    public record Cell(int x, int y, int z) {

        Cell along(int axis, int amount) {
            return new Cell(x + (axis == 0 ? amount : 0), y + (axis == 1 ? amount : 0), z + (axis == 2 ? amount : 0));
        }
    }

    public record Line(int x, int y, int z, int axis, int length, int kind) {
    }

    private SliceOutline() {
    }

    public static List<Line> build(Map<Cell, Integer> kinds) {
        final List<Line> lines = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            final Map<Cell, Integer> edges = edges(kinds, axis);
            for (final Map.Entry<Cell, Integer> entry : edges.entrySet()) {
                final Cell start = entry.getKey();
                final Integer kind = entry.getValue();
                if (kind.equals(edges.get(start.along(axis, -1)))) {
                    continue;
                }
                int length = 1;
                while (kind.equals(edges.get(start.along(axis, length)))) {
                    length++;
                }
                lines.add(new Line(start.x, start.y, start.z, axis, length, kind));
            }
        }
        return lines;
    }

    private static Map<Cell, Integer> edges(Map<Cell, Integer> kinds, int axis) {
        final int first = (axis + 1) % 3;
        final int second = (axis + 2) % 3;
        final Map<Cell, Integer> edges = new HashMap<>();
        for (final Map.Entry<Cell, Integer> entry : kinds.entrySet()) {
            final int kind = entry.getValue();
            for (int corner = 0; corner < 4; corner++) {
                final Cell edge = entry.getKey().along(first, corner & 1).along(second, corner >> 1);
                if (isVisible(kinds, edge, first, second, kind)) {
                    edges.merge(edge, kind, Math::max);
                }
            }
        }
        return edges;
    }

    private static boolean isVisible(Map<Cell, Integer> kinds, Cell edge, int first, int second, int kind) {
        final boolean a = matches(kinds, edge, kind);
        final boolean b = matches(kinds, edge.along(first, -1), kind);
        final boolean c = matches(kinds, edge.along(second, -1), kind);
        final boolean d = matches(kinds, edge.along(first, -1).along(second, -1), kind);
        final int count = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0) + (d ? 1 : 0);
        return count == 1 || count == 3 || count == 2 && a == d;
    }

    private static boolean matches(Map<Cell, Integer> kinds, Cell cell, int kind) {
        final Integer found = kinds.get(cell);
        return found != null && found == kind;
    }
}
