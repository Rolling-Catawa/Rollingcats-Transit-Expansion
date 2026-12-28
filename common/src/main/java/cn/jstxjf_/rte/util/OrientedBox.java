package cn.jstxjf_.rte.util;

public record OrientedBox(double cx, double cy, double cz,
                          double rx, double ry, double rz,
                          double ux, double uy, double uz,
                          double fx, double fy, double fz,
                          double halfWidth, double halfHeight, double halfLength) {

    public static OrientedBox along(double cx, double cy, double cz, double dirX, double dirY, double dirZ,
                                    double halfWidth, double halfHeight, double halfLength) {
        double length = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        double fx = dirX;
        double fy = dirY;
        double fz = dirZ;
        if (length < 1e-9) {
            fx = 0;
            fy = 0;
            fz = 1;
            length = 1;
        }
        fx /= length;
        fy /= length;
        fz /= length;
        double rx = -fz;
        double rz = fx;
        final double horizontal = Math.sqrt(rx * rx + rz * rz);
        if (horizontal < 1e-9) {
            rx = 1;
            rz = 0;
        } else {
            rx /= horizontal;
            rz /= horizontal;
        }
        final double ux = rz * fy;
        final double uy = rx * fz - rz * fx;
        final double uz = -rx * fy;
        final double up = Math.sqrt(ux * ux + uy * uy + uz * uz);
        final double sign = uy < 0 ? -1 : 1;
        return new OrientedBox(cx, cy, cz, rx, 0, rz, sign * ux / up, sign * uy / up, sign * uz / up, fx, fy, fz, halfWidth, halfHeight, halfLength);
    }

    public double[] bounds() {
        final double extentX = Math.abs(rx) * halfWidth + Math.abs(ux) * halfHeight + Math.abs(fx) * halfLength;
        final double extentY = Math.abs(ry) * halfWidth + Math.abs(uy) * halfHeight + Math.abs(fy) * halfLength;
        final double extentZ = Math.abs(rz) * halfWidth + Math.abs(uz) * halfHeight + Math.abs(fz) * halfLength;
        return new double[]{cx - extentX, cy - extentY, cz - extentZ, cx + extentX, cy + extentY, cz + extentZ};
    }

    public double[][] corners() {
        final double[][] corners = new double[8][];
        for (int i = 0; i < 8; i++) {
            final double a = (i & 1) == 0 ? -halfWidth : halfWidth;
            final double b = (i & 2) == 0 ? -halfHeight : halfHeight;
            final double c = (i & 4) == 0 ? -halfLength : halfLength;
            corners[i] = new double[]{cx + rx * a + ux * b + fx * c, cy + ry * a + uy * b + fy * c, cz + rz * a + uz * b + fz * c};
        }
        return corners;
    }
}
