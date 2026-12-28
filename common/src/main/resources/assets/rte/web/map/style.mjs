import {themePalette} from '../theme.mjs';

export function hexColor(hex) {
    const value = parseInt(hex.slice(1), 16);
    return [(value >> 16 & 255) / 255, (value >> 8 & 255) / 255, (value & 255) / 255, 1];
}

export function intColor(value, alpha) {
    return [(value >> 16 & 255) / 255, (value >> 8 & 255) / 255, (value & 255) / 255, alpha];
}

export function railTypeColor(type) {
    const palette = themePalette();
    return Object.prototype.hasOwnProperty.call(palette.railTypes, type) ? palette.railTypes[type] : palette.defaultRail;
}

export function railSpeedColor(speed) {
    const palette = themePalette().railSpeed;
    return hexColor(speed <= 40 ? palette.low : speed <= 80 ? palette.mid : speed <= 160 ? palette.high : palette.max);
}

export function railColor(rail, mode) {
    if (mode === 'speed') {
        return railSpeedColor(rail.speed);
    }
    if (mode === 'route' && Number.isFinite(rail.rc)) {
        return intColor(rail.rc, 1);
    }
    return hexColor(railTypeColor(rail.type));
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
