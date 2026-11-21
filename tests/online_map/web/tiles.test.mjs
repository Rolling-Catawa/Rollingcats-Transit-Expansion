import test from 'node:test';
import assert from 'node:assert/strict';
import {levelFor, visibleTiles, tileKey} from '../../../common/src/main/resources/assets/rte/web/map/tiles.mjs';

test('tile level follows zoom', () => {
    assert.equal(levelFor(0.5, 6), 0);
    assert.equal(levelFor(1, 6), 0);
    assert.equal(levelFor(1.9, 6), 0);
    assert.equal(levelFor(2, 6), 1);
    assert.equal(levelFor(5, 6), 2);
    assert.equal(levelFor(1000, 6), 6);
});

test('visible tiles around the origin', () => {
    const tiles = visibleTiles([-10, -10, 10, 10], 0, 256);
    assert.deepEqual(tiles.map(tile => [tile.x, tile.z]).sort(), [[-1, -1], [-1, 0], [0, -1], [0, 0]]);
    const first = tiles.find(tile => tile.x === -1 && tile.z === -1);
    assert.deepEqual([first.minX, first.minZ, first.maxX, first.maxZ], [-256, -256, 0, 0]);
});

test('higher levels cover more blocks', () => {
    const [tile] = visibleTiles([0, 0, 10, 10], 1, 256);
    assert.equal(tile.maxX - tile.minX, 512);
    assert.equal(tileKey(tile), '1/0/0');
});
