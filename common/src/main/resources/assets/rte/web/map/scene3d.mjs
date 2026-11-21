export const VERTICAL_SCALE = 3;
export const DEFAULT_BASE = 64;
const MITER_LIMIT = 2;

export function baseHeight(rails) {
    let lowest = Infinity;
    for (const rail of rails) {
        const points = rail.p ?? [];
        for (let i = 1; i < points.length; i += 3) {
            lowest = Math.min(lowest, points[i]);
        }
    }
    return Number.isFinite(lowest) ? lowest : DEFAULT_BASE;
}

export function sceneY(y, base) {
    return (y - base) * VERTICAL_SCALE;
}

function direction(points, from, to) {
    const dx = points[to * 3] - points[from * 3];
    const dz = points[to * 3 + 2] - points[from * 3 + 2];
    const length = Math.hypot(dx, dz);
    return length > 1e-9 ? [dx / length, dz / length] : null;
}

function lateral(points, index, count) {
    const incoming = index > 0 ? direction(points, index - 1, index) : null;
    const outgoing = index + 1 < count ? direction(points, index, index + 1) : null;
    const reference = outgoing ?? incoming ?? [1, 0];
    let ax = (incoming?.[0] ?? 0) + (outgoing?.[0] ?? 0);
    let az = (incoming?.[1] ?? 0) + (outgoing?.[1] ?? 0);
    let length = Math.hypot(ax, az);
    if (length < 1e-9) {
        [ax, az] = reference;
        length = 1;
    }
    const nx = -az / length;
    const nz = ax / length;
    const cosine = nx * -reference[1] + nz * reference[0];
    const scale = Math.min(MITER_LIMIT, 1 / Math.max(Math.abs(cosine), 1 / MITER_LIMIT));
    return [nx * scale, nz * scale];
}

export function railStrip(points, base, width, depth) {
    const count = Math.floor(points.length / 3);
    if (count < 2) {
        return new Float32Array(0);
    }
    const half = width / 2;
    const corners = [];
    for (let i = 0; i < count; i++) {
        const [nx, nz] = lateral(points, i, count);
        const x = points[i * 3];
        const y = sceneY(points[i * 3 + 1], base);
        const z = points[i * 3 + 2];
        corners.push({
            leftTop: [x - nx * half, y + depth / 2, z - nz * half],
            rightTop: [x + nx * half, y + depth / 2, z + nz * half],
            leftBottom: [x - nx * half, y - depth / 2, z - nz * half],
            rightBottom: [x + nx * half, y - depth / 2, z + nz * half]
        });
    }
    const result = new Float32Array((count - 1) * 18 * 3);
    let offset = 0;
    const put = (...vertices) => {
        for (const vertex of vertices) {
            result[offset++] = vertex[0];
            result[offset++] = vertex[1];
            result[offset++] = vertex[2];
        }
    };
    for (let i = 0; i + 1 < count; i++) {
        const a = corners[i];
        const b = corners[i + 1];
        put(a.leftTop, b.leftTop, b.rightTop, a.leftTop, b.rightTop, a.rightTop);
        put(a.leftBottom, b.leftBottom, b.leftTop, a.leftBottom, b.leftTop, a.leftTop);
        put(a.rightTop, b.rightTop, b.rightBottom, a.rightTop, b.rightBottom, a.rightBottom);
    }
    return result;
}

export function pillarSpots(points, base, spacing, minHeight) {
    const spots = [];
    let next = spacing / 2;
    let travelled = 0;
    for (let i = 0; i + 5 < points.length; i += 3) {
        const [x1, y1, z1, x2, y2, z2] = points.slice(i, i + 6);
        const length = Math.hypot(x2 - x1, z2 - z1);
        while (length > 0 && next < travelled + length) {
            const alpha = (next - travelled) / length;
            const y = y1 + (y2 - y1) * alpha;
            if (y - base >= minHeight) {
                spots.push({x: x1 + (x2 - x1) * alpha, z: z1 + (z2 - z1) * alpha, height: sceneY(y, base)});
            }
            next += spacing;
        }
        travelled += length;
    }
    return spots;
}

export function stationLevels(station, platforms, base) {
    const levels = new Map();
    for (const platform of platforms) {
        if (platform.areaId !== station.id || !platform.points || platform.points.length < 3) {
            continue;
        }
        const points = platform.points;
        let sum = 0;
        let minX = Infinity;
        let maxX = -Infinity;
        let minZ = Infinity;
        let maxZ = -Infinity;
        for (let i = 0; i + 2 < points.length; i += 3) {
            sum += points[i + 1];
            minX = Math.min(minX, points[i]);
            maxX = Math.max(maxX, points[i]);
            minZ = Math.min(minZ, points[i + 2]);
            maxZ = Math.max(maxZ, points[i + 2]);
        }
        const key = Math.round(sum / (points.length / 3));
        const level = levels.get(key);
        if (level) {
            level.minX = Math.min(level.minX, minX);
            level.maxX = Math.max(level.maxX, maxX);
            level.minZ = Math.min(level.minZ, minZ);
            level.maxZ = Math.max(level.maxZ, maxZ);
        } else {
            levels.set(key, {y: sceneY(key, base), minX, maxX, minZ, maxZ});
        }
    }
    const sorted = [...levels.values()].sort((a, b) => a.y - b.y);
    return {
        id: station.id, name: station.name,
        x: (station.minX + station.maxX + 1) / 2, z: (station.minZ + station.maxZ + 1) / 2,
        levels: sorted, top: sorted.length ? sorted[sorted.length - 1].y : 0
    };
}

export function carPlacement(car, base) {
    return {x: car.x, y: sceneY(Number.isFinite(car.y) ? car.y : base, base), z: car.z, rotation: -car.yaw};
}

export function viewBox(x, z, radius) {
    return [x - radius, z - radius, x + radius, z + radius];
}

export function lodForDistance(distance) {
    return distance < 800 ? 0 : distance < 2000 ? 1 : distance < 5000 ? 2 : 3;
}
