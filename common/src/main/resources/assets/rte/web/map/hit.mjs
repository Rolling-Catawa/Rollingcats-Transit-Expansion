export function nearestRail(rails, x, z, maxDistance) {
    let best = null;
    for (const rail of rails) {
        const p = rail.p;
        for (let i = 0; i + 5 < p.length; i += 3) {
            const distance = segmentDistance(x, z, p[i], p[i + 2], p[i + 3], p[i + 5]);
            if (distance <= maxDistance && (best === null || distance < best.distance)) {
                best = {id: rail.id, distance};
            }
        }
    }
    return best;
}

export function pointInArea(area, x, z) {
    return x >= area.minX && x <= area.maxX && z >= area.minZ && z <= area.maxZ;
}

export function polylineLength(points) {
    let length = 0;
    for (let i = 0; i + 5 < points.length; i += 3) {
        length += Math.hypot(points[i + 3] - points[i], points[i + 4] - points[i + 1], points[i + 5] - points[i + 2]);
    }
    return length;
}

function segmentDistance(px, pz, ax, az, bx, bz) {
    const dx = bx - ax;
    const dz = bz - az;
    const lengthSquared = dx * dx + dz * dz;
    const t = lengthSquared === 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / lengthSquared));
    return Math.hypot(ax + t * dx - px, az + t * dz - pz);
}
