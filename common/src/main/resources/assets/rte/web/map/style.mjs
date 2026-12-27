import {themePalette} from '../theme.mjs';

const TYPE_COLORS = {PLATFORM: '#FFB000', SIDING: '#3FA7FF', TURN_BACK: '#B36BFF'};

export function hexColor(hex) {
    const value = parseInt(hex.slice(1), 16);
    return [(value >> 16 & 255) / 255, (value >> 8 & 255) / 255, (value & 255) / 255, 1];
}

export function intColor(value, alpha) {
    return [(value >> 16 & 255) / 255, (value >> 8 & 255) / 255, (value & 255) / 255, alpha];
}

export function railColor(rail, mode) {
    if (mode === 'speed') {
        const speed = rail.speed;
        return hexColor(speed <= 40 ? '#2E7D32' : speed <= 80 ? '#F9A825' : speed <= 160 ? '#EF6C00' : '#C62828');
    }
    if (mode === 'route' && Number.isFinite(rail.rc)) {
        return intColor(rail.rc, 1);
    }
    return hexColor(TYPE_COLORS[rail.type] ?? themePalette().defaultRail);
}

export function areaFill(color) {
    return intColor(color, 0.18);
}

export function areaStroke(color) {
    return intColor(color, 0.9);
}

export function cssColor(color) {
    return '#' + (color & 0xFFFFFF).toString(16).padStart(6, '0');
}
