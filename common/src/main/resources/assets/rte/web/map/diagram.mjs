export function routeStops(route, platforms) {
    const byId = new Map(platforms.map(platform => [platform.id, platform]));
    const stops = [];
    let distance = 0;
    for (const id of route?.platformIds ?? []) {
        const platform = byId.get(id);
        if (!platform || platform.points.length < 3) {
            continue;
        }
        const [x, z] = centerOf(platform.points);
        if (stops.length > 0) {
            const last = stops[stops.length - 1];
            distance += Math.hypot(x - last.x, z - last.z);
        }
        stops.push({id, name: platform.name, areaId: platform.areaId, x, z, distance});
    }
    return stops;
}

export function project(stops, x, z) {
    let best = null;
    for (let i = 0; i + 1 < stops.length; i++) {
        const a = stops[i];
        const b = stops[i + 1];
        const dx = b.x - a.x;
        const dz = b.z - a.z;
        const lengthSquared = dx * dx + dz * dz;
        const t = lengthSquared === 0 ? 0 : Math.max(0, Math.min(1, ((x - a.x) * dx + (z - a.z) * dz) / lengthSquared));
        const offset = Math.hypot(a.x + dx * t - x, a.z + dz * t - z);
        if (best === null || offset < best.offset) {
            best = {distance: a.distance + (b.distance - a.distance) * t, offset};
        }
    }
    if (best === null && stops.length === 1) {
        best = {distance: 0, offset: Math.hypot(stops[0].x - x, stops[0].z - z)};
    }
    return best;
}

export function buildSeries(history, routeId, stops, maxOffset = 64) {
    const meta = new Map();
    for (const block of history.meta ?? []) {
        for (const train of block.trains ?? []) {
            meta.set(train.n, train);
        }
    }
    const series = new Map();
    for (const frame of history.frames ?? []) {
        for (const row of frame.v ?? []) {
            const info = meta.get(row[0]);
            if (!info || (routeId && info.route !== routeId) || row.length < 6) {
                continue;
            }
            const point = project(stops, row[3] / 10, row[4] / 10);
            if (!point || point.offset > maxOffset) {
                continue;
            }
            let entry = series.get(info.id);
            if (!entry) {
                entry = {id: info.id, color: info.color, name: info.name ?? '', points: []};
                series.set(info.id, entry);
            }
            entry.points.push([frame.t, point.distance]);
        }
    }
    return [...series.values()];
}

export function pathLength(points) {
    let total = 0;
    for (let i = 1; i < points.length; i++) {
        total += Math.hypot(points[i][0] - points[i - 1][0], points[i][1] - points[i - 1][1]);
    }
    return total;
}

export function timeTickCount(plotWidth, minSpacing = 72) {
    return Math.max(1, Math.min(6, Math.floor(plotWidth / minSpacing)));
}

export function truncateLabel(context, text, maxWidth) {
    if (maxWidth <= 0) {
        return '';
    }
    if (context.measureText(text).width <= maxWidth) {
        return text;
    }
    let result = text;
    while (result.length > 1 && context.measureText(`${result}…`).width > maxWidth) {
        result = result.slice(0, -1);
    }
    return `${result}…`;
}

function centerOf(points) {
    let x = 0;
    let z = 0;
    const count = points.length / 3;
    for (let i = 0; i < points.length; i += 3) {
        x += points[i];
        z += points[i + 2];
    }
    return [x / count, z / count];
}
