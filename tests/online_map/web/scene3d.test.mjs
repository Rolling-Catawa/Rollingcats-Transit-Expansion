import test from 'node:test';
import assert from 'node:assert/strict';
import {VERTICAL_SCALE, DEFAULT_BASE, baseHeight, sceneY, railStrip, pillarSpots, stationLevels, carPlacement, viewBox, lodForDistance} from '../../../common/src/main/resources/assets/rte/web/map/scene3d.mjs';

test('the base height is the lowest rail point', () => {
    assert.equal(baseHeight([{p: [0, -48, 0, 10, -36, 0]}, {p: [0, -60, 5, 1, -60, 5]}]), -60);
    assert.equal(baseHeight([]), DEFAULT_BASE);
});

test('heights are exaggerated above the base', () => {
    assert.equal(sceneY(-48, -60), 12 * VERTICAL_SCALE);
    assert.equal(sceneY(-60, -60), 0);
});

test('a straight rail becomes a box-section strip', () => {
    const strip = railStrip([0, -60, 0, 10, -60, 0, 20, -60, 0], -60, 2, 1);
    assert.equal(strip.length, 2 * 18 * 3);
    const ys = [];
    const zs = [];
    for (let i = 0; i < strip.length; i += 3) {
        ys.push(strip[i + 1]);
        zs.push(strip[i + 2]);
    }
    assert.equal(Math.max(...ys), 0.5);
    assert.equal(Math.min(...ys), -0.5);
    assert.ok(Math.abs(Math.min(...zs) + 1) < 1e-9 && Math.abs(Math.max(...zs) - 1) < 1e-9);
});

test('a strip keeps its width round a corner', () => {
    const strip = railStrip([0, -60, 0, 10, -60, 0, 10, -60, 10], -60, 2, 1);
    for (let i = 0; i < strip.length; i += 3) {
        assert.ok(strip[i] <= 11 + 1e-9 && strip[i + 2] >= -1 - 1e-9);
    }
});

test('pillars stand under elevated track only', () => {
    const elevated = pillarSpots([0, -48, 0, 100, -48, 0], -60, 40, 3);
    assert.deepEqual(elevated.map(spot => spot.x), [20, 60]);
    assert.equal(elevated[0].height, 12 * VERTICAL_SCALE);
    assert.deepEqual(pillarSpots([0, -60, 0, 100, -60, 0], -60, 40, 3), []);
});

test('station levels group platforms by height', () => {
    const station = {id: 's', name: '中央|Central', minX: 0, maxX: 20, minZ: 0, maxZ: 10};
    const platforms = [
        {areaId: 's', points: [0, -48, 2, 10, -48, 2]},
        {areaId: 's', points: [0, -36, 6, 10, -36, 6]},
        {areaId: 's', points: [0, -36.2, 8, 10, -36.2, 8]},
        {areaId: 'other', points: [0, -24, 0, 10, -24, 0]}
    ];
    const result = stationLevels(station, platforms, -60);
    assert.equal(result.x, 10.5);
    assert.equal(result.z, 5.5);
    assert.deepEqual(result.levels.map(level => level.y), [sceneY(-48, -60), sceneY(-36, -60)]);
    assert.equal(result.levels[1].minZ, 6);
    assert.equal(result.levels[1].maxZ, 8);
    assert.equal(result.top, sceneY(-36, -60));
});

test('a station without platforms sits at the base', () => {
    const result = stationLevels({id: 's', name: 'S', minX: 0, maxX: 0, minZ: 0, maxZ: 0, minY: -60, maxY: -50}, [], -60);
    assert.equal(result.levels.length, 0);
    assert.equal(result.top, 0);
});

test('cars face their yaw and stand at their height', () => {
    const placed = carPlacement({x: 1, y: -48, z: 2, yaw: 0.5}, -60);
    assert.equal(placed.rotation, -0.5);
    assert.equal(placed.y, sceneY(-48, -60));
    assert.equal(carPlacement({x: 0, z: 0, yaw: 0}, -60).y, 0);
});

test('the request box surrounds the target', () => {
    assert.deepEqual(viewBox(100, -50, 30), [70, -80, 130, -20]);
});

test('detail drops with distance', () => {
    assert.equal(lodForDistance(300), 0);
    assert.equal(lodForDistance(1200), 1);
    assert.equal(lodForDistance(3000), 2);
    assert.equal(lodForDistance(9000), 3);
});
