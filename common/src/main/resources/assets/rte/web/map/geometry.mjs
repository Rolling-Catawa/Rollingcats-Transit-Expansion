export function strokeTriangles(points, halfWidth) {
    const output = [];
    for (let i = 0; i + 5 < points.length; i += 3) {
        const x0 = points[i];
        const z0 = points[i + 2];
        const x1 = points[i + 3];
        const z1 = points[i + 5];
        const dx = x1 - x0;
        const dz = z1 - z0;
        const length = Math.hypot(dx, dz);
        if (length === 0) {
            continue;
        }
        const nx = -dz / length * halfWidth;
        const nz = dx / length * halfWidth;
        output.push(
            x0 + nx, z0 + nz, x0 - nx, z0 - nz, x1 + nx, z1 + nz,
            x1 + nx, z1 + nz, x0 - nx, z0 - nz, x1 - nx, z1 - nz
        );
    }
    return new Float32Array(output);
}

export function rectangleTriangles(minX, minZ, maxX, maxZ) {
    return new Float32Array([minX, minZ, maxX, minZ, minX, maxZ, minX, maxZ, maxX, minZ, maxX, maxZ]);
}

export function strokeVertices(points) {
    const output = [];
    for (let i = 0; i + 5 < points.length; i += 3) {
        const x0 = points[i];
        const z0 = points[i + 2];
        const x1 = points[i + 3];
        const z1 = points[i + 5];
        const dx = x1 - x0;
        const dz = z1 - z0;
        const length = Math.hypot(dx, dz);
        if (length === 0) {
            continue;
        }
        const nx = -dz / length;
        const nz = dx / length;
        output.push(
            x0, z0, nx, nz, x0, z0, -nx, -nz, x1, z1, nx, nz,
            x1, z1, nx, nz, x0, z0, -nx, -nz, x1, z1, -nx, -nz
        );
    }
    return new Float32Array(output);
}
