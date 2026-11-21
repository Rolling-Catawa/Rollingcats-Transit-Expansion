const DEFAULT_LENGTH = 20;
const DEFAULT_WIDTH = 3;

const HISTORY = 4;
const TELEPORT_DISTANCE = 100;

export function createTrainState() {
    return {meta: new Map(), frames: new Map(), offset: Infinity};
}

export function applyMeta(state, meta) {
    for (const train of meta.trains ?? []) {
        state.meta.set(train.n, train);
    }
}

export function applyPositions(state, frame, receivedAt, historyLimit = HISTORY, prune = true) {
    state.offset = Math.min(state.offset, receivedAt - frame.t);
    const seen = new Set();
    const rows = frame.v ?? [];
    for (let rowIndex = 0; rowIndex < rows.length; rowIndex++) {
        const row = rows[rowIndex];
        const heights = frame.h?.[rowIndex];
        const n = row[0];
        const cars = [];
        for (let i = 3; i + 2 < row.length; i += 3) {
            const height = typeof heights === 'number' ? heights : heights?.[(i - 3) / 3];
            cars.push({x: row[i] / 10, y: height === undefined ? undefined : height / 10, z: row[i + 1] / 10, yaw: row[i + 2] / 1000});
        }
        const history = state.frames.get(n) ?? [];
        history.push({time: frame.t, speed: row[1] / 10, status: row[2], dwelling: (row[2] & 1) === 1, cars});
        if (history.length > historyLimit) {
            history.shift();
        }
        state.frames.set(n, history);
        seen.add(n);
    }
    if (!prune) {
        return;
    }
    for (const n of [...state.frames.keys()]) {
        if (!seen.has(n)) {
            state.frames.delete(n);
        }
    }
}

export function createReplayState(history) {
    const state = createTrainState();
    for (const block of history.meta ?? []) {
        applyMeta(state, block);
    }
    for (const frame of history.frames ?? []) {
        applyPositions(state, frame, frame.t, Infinity, false);
    }
    state.offset = 0;
    const times = (history.frames ?? []).map(frame => frame.t);
    state.start = times.length ? Math.min(...times) : 0;
    state.end = times.length ? Math.max(...times) : 0;
    return state;
}

export function replayAt(state, time) {
    return interpolate(state, time, 0).filter(train => {
        const history = state.frames.get(train.n);
        return history && history[0].time <= time && history[history.length - 1].time >= time - 2500;
    });
}

export function interpolate(state, now, delayMs = 600) {
    const renderTime = now - state.offset - delayMs;
    const result = [];
    for (const [n, history] of state.frames) {
        const meta = state.meta.get(n);
        if (!meta || history.length === 0) {
            continue;
        }
        let index = 0;
        while (index + 1 < history.length && history[index + 1].time <= renderTime) {
            index++;
        }
        const previous = history[index];
        const next = history[Math.min(index + 1, history.length - 1)];
        const span = next.time - previous.time;
        const alpha = span <= 0 ? (renderTime >= next.time ? 1 : 0) : Math.min(1, Math.max(0, (renderTime - previous.time) / span));
        const cars = next.cars.map((car, carIndex) => {
            const sample = previous.cars[carIndex] ?? car;
            const before = Math.hypot(car.x - sample.x, car.z - sample.z) > TELEPORT_DISTANCE ? car : sample;
            const size = meta.cars?.[carIndex];
            return {
                x: before.x + (car.x - before.x) * alpha,
                y: car.y === undefined ? undefined : (before.y ?? car.y) + (car.y - (before.y ?? car.y)) * alpha,
                z: before.z + (car.z - before.z) * alpha,
                yaw: before.yaw + shortestAngle(before.yaw, car.yaw) * alpha,
                length: size ? size[1] : DEFAULT_LENGTH,
                width: size ? size[2] : DEFAULT_WIDTH
            };
        });
        result.push({
            n, id: meta.id, color: meta.color, name: meta.name ?? '', dest: meta.dest ?? '', next: meta.next ?? '',
            mode: meta.mode ?? '', route: meta.route ?? '', depot: meta.depot ?? '', limit: meta.limit, speed: next.speed,
            status: next.status ?? 0, dwelling: next.dwelling, cars
        });
    }
    return result;
}

export function carQuad(car) {
    const dx = Math.cos(car.yaw);
    const dz = Math.sin(car.yaw);
    const hl = car.length / 2;
    const hw = car.width / 2;
    const corner = (along, across) => [car.x + dx * along - dz * across, car.z + dz * along + dx * across];
    const [ax, az] = corner(-hl, -hw);
    const [bx, bz] = corner(hl, -hw);
    const [cx, cz] = corner(hl, hw);
    const [ex, ez] = corner(-hl, hw);
    return new Float32Array([ax, az, bx, bz, cx, cz, ax, az, cx, cz, ex, ez]);
}

function shortestAngle(from, to) {
    let delta = (to - from) % (Math.PI * 2);
    if (delta > Math.PI) {
        delta -= Math.PI * 2;
    } else if (delta < -Math.PI) {
        delta += Math.PI * 2;
    }
    return delta;
}

export function trainAt(trains, x, z, padding) {
    for (const train of trains) {
        for (const car of train.cars) {
            const dx = x - car.x;
            const dz = z - car.z;
            const along = dx * Math.cos(car.yaw) + dz * Math.sin(car.yaw);
            const across = -dx * Math.sin(car.yaw) + dz * Math.cos(car.yaw);
            if (Math.abs(along) <= car.length / 2 + padding && Math.abs(across) <= car.width / 2 + padding) {
                return train;
            }
        }
    }
    return null;
}

export const STREAM_SWAP_FRAMES = 2;
export const STREAM_SWAP_TIMEOUT_MS = 3000;

export function shouldSwapStream(pending, now) {
    return pending.frames >= STREAM_SWAP_FRAMES || now - pending.openedAt >= STREAM_SWAP_TIMEOUT_MS;
}
