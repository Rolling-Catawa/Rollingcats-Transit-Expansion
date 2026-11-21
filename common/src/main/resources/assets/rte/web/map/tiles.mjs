export function levelFor(blocksPerPixel, maxLevel) {
    const level = Math.floor(Math.log2(Math.max(1, blocksPerPixel)));
    return Math.max(0, Math.min(maxLevel, level));
}

export function visibleTiles(box, level, tileSize) {
    const span = tileSize * 2 ** level;
    const tiles = [];
    for (let x = Math.floor(box[0] / span); x <= Math.floor(box[2] / span); x++) {
        for (let z = Math.floor(box[1] / span); z <= Math.floor(box[3] / span); z++) {
            tiles.push({level, x, z, minX: x * span, minZ: z * span, maxX: (x + 1) * span, maxZ: (z + 1) * span});
        }
    }
    return tiles;
}

export function tileKey(tile) {
    return `${tile.level}/${tile.x}/${tile.z}`;
}
