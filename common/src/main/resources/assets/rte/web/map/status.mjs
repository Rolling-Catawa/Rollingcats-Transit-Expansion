export const FLAG_DWELLING = 1;
export const FLAG_HELD = 2;
export const FLAG_STOPPED = 4;
export const FLAG_SKIP = 8;
export const FLAG_LIMITED = 16;
export const FLAG_CUSTOM = 32;
export const FLAG_DEPOT = 64;
export const FLAG_YIELD = 128;

export function decodeStatus(value) {
    const flags = Number(value) || 0;
    return {
        dwelling: (flags & FLAG_DWELLING) !== 0,
        held: (flags & FLAG_HELD) !== 0,
        stopped: (flags & FLAG_STOPPED) !== 0,
        skip: (flags & FLAG_SKIP) !== 0,
        limited: (flags & FLAG_LIMITED) !== 0,
        custom: (flags & FLAG_CUSTOM) !== 0,
        depot: (flags & FLAG_DEPOT) !== 0,
        yielding: (flags & FLAG_YIELD) !== 0
    };
}

export function statusKey(status, speed) {
    if (status.stopped) {
        return 'emergencyStopped';
    }
    if (status.held) {
        return 'held';
    }
    if (status.yielding) {
        return 'yielding';
    }
    if (status.depot) {
        return 'inDepot';
    }
    if (status.dwelling) {
        return 'dwelling';
    }
    return speed < 0.05 ? 'stopped' : 'running';
}

export function badges(status) {
    const result = [];
    if (status.stopped) {
        result.push('■');
    }
    if (status.held) {
        result.push('⏸');
    }
    if (status.skip) {
        result.push('»');
    }
    if (status.limited) {
        result.push('⚠');
    }
    if (status.custom) {
        result.push('◆');
    }
    if (status.yielding) {
        result.push('⇄');
    }
    return result.join('');
}
