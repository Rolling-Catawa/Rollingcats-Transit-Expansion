export const MIN_BLOCKS_PER_PIXEL = 1 / 32;
export const MAX_BLOCKS_PER_PIXEL = 64;
export const REQUEST_GRID = 512;
export const MAX_SPAN_BY_LOD = [2048, 8192, 32768, 65536];

export function createCamera({centerX, centerZ, blocksPerPixel}) {
    return {centerX, centerZ, blocksPerPixel: clamp(blocksPerPixel)};
}

export function worldToScreen(cam, x, z, width, height) {
    return [width / 2 + (x - cam.centerX) / cam.blocksPerPixel, height / 2 + (z - cam.centerZ) / cam.blocksPerPixel];
}

export function screenToWorld(cam, sx, sy, width, height) {
    return [cam.centerX + (sx - width / 2) * cam.blocksPerPixel, cam.centerZ + (sy - height / 2) * cam.blocksPerPixel];
}

export function zoomAt(cam, sx, sy, factor, width, height) {
    const [x, z] = screenToWorld(cam, sx, sy, width, height);
    cam.blocksPerPixel = clamp(cam.blocksPerPixel / factor);
    const [afterX, afterZ] = screenToWorld(cam, sx, sy, width, height);
    cam.centerX += x - afterX;
    cam.centerZ += z - afterZ;
}

export function panBy(cam, dx, dy) {
    cam.centerX -= dx * cam.blocksPerPixel;
    cam.centerZ -= dy * cam.blocksPerPixel;
}

export function viewportBox(cam, width, height) {
    const halfWidth = width / 2 * cam.blocksPerPixel;
    const halfHeight = height / 2 * cam.blocksPerPixel;
    return [cam.centerX - halfWidth, cam.centerZ - halfHeight, cam.centerX + halfWidth, cam.centerZ + halfHeight];
}

export function requestBox(box, lod = 3) {
    const span = MAX_SPAN_BY_LOD[Math.max(0, Math.min(MAX_SPAN_BY_LOD.length - 1, lod))];
    const centerX = (box[0] + box[2]) / 2;
    const centerZ = (box[1] + box[3]) / 2;
    const half = span / 2 - REQUEST_GRID;
    const minX = Math.max(box[0], centerX - half);
    const minZ = Math.max(box[1], centerZ - half);
    const maxX = Math.min(box[2], centerX + half);
    const maxZ = Math.min(box[3], centerZ + half);
    return [
        Math.floor(minX / REQUEST_GRID) * REQUEST_GRID,
        Math.floor(minZ / REQUEST_GRID) * REQUEST_GRID,
        Math.ceil(maxX / REQUEST_GRID) * REQUEST_GRID,
        Math.ceil(maxZ / REQUEST_GRID) * REQUEST_GRID
    ];
}

export function lodFor(cam) {
    const value = cam.blocksPerPixel;
    return value < 0.25 ? 0 : value < 1 ? 1 : value < 4 ? 2 : 3;
}

function clamp(value) {
    return Math.min(MAX_BLOCKS_PER_PIXEL, Math.max(MIN_BLOCKS_PER_PIXEL, value));
}

export function easeZoomFactor(currentBlocksPerPixel, targetBlocksPerPixel, dtMs, tauMs) {
    if (currentBlocksPerPixel === targetBlocksPerPixel) {
        return 1;
    }
    const progress = 1 - Math.exp(-dtMs / tauMs);
    const next = currentBlocksPerPixel * (targetBlocksPerPixel / currentBlocksPerPixel) ** progress;
    return currentBlocksPerPixel / next;
}

export function pinchFactor(previousDistance, currentDistance) {
    if (!(previousDistance > 0) || !(currentDistance > 0)) {
        return 1;
    }
    return currentDistance / previousDistance;
}

export function centerOn(cam, x, z) {
    cam.centerX = x;
    cam.centerZ = z;
}

export function paddedBox(box, fraction) {
    const padX = (box[2] - box[0]) * fraction;
    const padZ = (box[3] - box[1]) * fraction;
    return [box[0] - padX, box[1] - padZ, box[2] + padX, box[3] + padZ];
}

export function fitCamera(cam, box, rect, margin = 1.15) {
    const width = Math.max(1, rect.width);
    const height = Math.max(1, rect.height);
    const visibleWidth = Math.max(1, width - (rect.insetLeft ?? 0) - (rect.insetRight ?? 0));
    const visibleHeight = Math.max(1, height - (rect.insetTop ?? 0) - (rect.insetBottom ?? 0));
    const spanX = Math.max(1, box[2] - box[0]);
    const spanZ = Math.max(1, box[3] - box[1]);
    const bpp = clamp(Math.max(spanX / visibleWidth, spanZ / visibleHeight) * margin);
    const worldX = (box[0] + box[2]) / 2;
    const worldZ = (box[1] + box[3]) / 2;
    const screenX = (rect.insetLeft ?? 0) + visibleWidth / 2;
    const screenY = (rect.insetTop ?? 0) + visibleHeight / 2;
    cam.blocksPerPixel = bpp;
    cam.centerX = worldX - (screenX - width / 2) * bpp;
    cam.centerZ = worldZ - (screenY - height / 2) * bpp;
    return cam;
}
