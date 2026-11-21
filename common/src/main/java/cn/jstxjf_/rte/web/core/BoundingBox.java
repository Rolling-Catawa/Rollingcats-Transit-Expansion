package cn.jstxjf_.rte.web.core;

import java.util.Optional;

public record BoundingBox(double minX, double minZ, double maxX, double maxZ) {

    public static final double MAX_SPAN = 65536;
    private static final double[] MAX_SPAN_BY_LOD = {2048, 8192, 32768, MAX_SPAN};

    public static Optional<BoundingBox> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        final String[] parts = text.split(",", -1);
        if (parts.length != 4) {
            return Optional.empty();
        }
        final double[] values = new double[4];
        for (int i = 0; i < 4; i++) {
            try {
                values[i] = Double.parseDouble(parts[i].trim());
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
            if (!Double.isFinite(values[i])) {
                return Optional.empty();
            }
        }
        if (values[0] > values[2] || values[1] > values[3] || values[2] - values[0] > MAX_SPAN || values[3] - values[1] > MAX_SPAN) {
            return Optional.empty();
        }
        return Optional.of(new BoundingBox(values[0], values[1], values[2], values[3]));
    }

    public static double maxSpanFor(int lod) {
        return MAX_SPAN_BY_LOD[Math.max(0, Math.min(MAX_SPAN_BY_LOD.length - 1, lod))];
    }

    public boolean fitsLod(int lod) {
        final double span = maxSpanFor(lod);
        return maxX - minX <= span && maxZ - minZ <= span;
    }

    public boolean intersects(double otherMinX, double otherMinZ, double otherMaxX, double otherMaxZ) {
        return otherMinX <= maxX && otherMaxX >= minX && otherMinZ <= maxZ && otherMaxZ >= minZ;
    }
}
