import test from 'node:test';
import assert from 'node:assert/strict';
import {createTrainState, applyMeta, applyPositions, interpolate, carQuad} from '../../../common/src/main/resources/assets/rte/web/map/trains.mjs';

function frame(t, rows) {
    return {t, v: rows};
}

test('meta defines trains by index', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 255, name: 'L', dest: 'D', next: 'N', mode: 'TRAIN', route: 'R', cars: [['x', 20, 3]]}]});
    assert.equal(state.meta.get(0).id, 'A');
});

test('positions interpolate between the last two frames', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 255, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 100, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[0, 100, 0, 100, 40, 0]]), 10500);
    const [train] = interpolate(state, 10750, 500);
    assert.equal(train.id, 'A');
    assert.ok(Math.abs(train.cars[0].x - 5) < 1e-9);
    assert.ok(Math.abs(train.cars[0].z - 2) < 1e-9);
    assert.equal(train.cars[0].length, 20);
});

test('interpolation clamps outside the frame interval', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 255, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[0, 0, 0, 100, 0, 0]]), 10500);
    assert.ok(Math.abs(interpolate(state, 20000, 500)[0].cars[0].x - 10) < 1e-9);
    assert.ok(Math.abs(interpolate(state, 0, 500)[0].cars[0].x) < 1e-9);
});

test('yaw takes the shortest way round', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 255, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 3100]]), 10000);
    applyPositions(state, frame(1500, [[0, 0, 0, 0, 0, -3100]]), 10500);
    const yaw = interpolate(state, 10750, 500)[0].cars[0].yaw;
    assert.ok(Math.abs(Math.abs(yaw) - Math.PI) < 0.01);
});

test('trains missing from a frame are removed', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}, {n: 1, id: 'B', color: 2, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0], [1, 0, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[1, 0, 0, 0, 0, 0]]), 10500);
    assert.deepEqual(interpolate(state, 10750, 500).map(train => train.id), ['B']);
});

test('speed and dwelling come from the latest frame', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 452, 1, 0, 0, 0]]), 10000);
    const [train] = interpolate(state, 10000, 500);
    assert.equal(train.speed, 45.2);
    assert.equal(train.dwelling, true);
});

test('car quad covers the car footprint', () => {
    const quad = carQuad({x: 0, z: 0, yaw: 0, length: 10, width: 2});
    assert.equal(quad.length, 12);
    const xs = [];
    const zs = [];
    for (let i = 0; i < quad.length; i += 2) {
        xs.push(quad[i]);
        zs.push(quad[i + 1]);
    }
    assert.ok(Math.abs(Math.min(...xs) + 5) < 1e-6 && Math.abs(Math.max(...xs) - 5) < 1e-6);
    assert.ok(Math.abs(Math.min(...zs) + 1) < 1e-6 && Math.abs(Math.max(...zs) - 1) < 1e-6);
});

test('a point inside a rotated car hits its train', async () => {
    const {trainAt} = await import('../../../common/src/main/resources/assets/rte/web/map/trains.mjs');
    const trains = [{id: 'A', cars: [{x: 0, z: 0, yaw: Math.PI / 2, length: 10, width: 2}]}];
    assert.equal(trainAt(trains, 0.5, 4, 0)?.id, 'A');
    assert.equal(trainAt(trains, 3, 0, 0), null);
    assert.equal(trainAt(trains, 1.5, 0, 1)?.id, 'A');
});

test('interpolation follows server time, not arrival jitter', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[0, 0, 0, 100, 0, 0]]), 10560);
    assert.ok(Math.abs(interpolate(state, 10750, 500)[0].cars[0].x - 5) < 1e-9);
});

test('an older frame is kept so a late frame does not jump', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[0, 0, 0, 100, 0, 0]]), 10500);
    applyPositions(state, frame(2000, [[0, 0, 0, 200, 0, 0]]), 11000);
    assert.ok(Math.abs(interpolate(state, 11050, 800)[0].cars[0].x - 5) < 1e-9);
});

import {shouldSwapStream} from '../../../common/src/main/resources/assets/rte/web/map/trains.mjs';

test('a new train stream replaces the old one only once it can interpolate', () => {
    assert.equal(shouldSwapStream({frames: 0, openedAt: 1000}, 1500), false);
    assert.equal(shouldSwapStream({frames: 1, openedAt: 1000}, 2000), false);
    assert.equal(shouldSwapStream({frames: 2, openedAt: 1000}, 1100), true);
    assert.equal(shouldSwapStream({frames: 0, openedAt: 1000}, 4000), true);
});

test('car heights come from the parallel height list and interpolate', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, {t: 1000, v: [[0, 0, 0, 0, 0, 0]], h: [[-600]]}, 10000);
    applyPositions(state, {t: 1500, v: [[0, 0, 0, 0, 0, 0]], h: [[-480]]}, 10500);
    assert.ok(Math.abs(interpolate(state, 10750, 500)[0].cars[0].y + 54) < 1e-9);
});

test('frames without heights leave the height undefined', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0]]), 10000);
    assert.equal(interpolate(state, 10000, 500)[0].cars[0].y, undefined);
});

test('a single height applies to every car', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3], ['x', 20, 3]]}]});
    applyPositions(state, {t: 1000, v: [[0, 0, 0, 0, 0, 0, 200, 0, 0]], h: [-360]}, 10000);
    assert.deepEqual(interpolate(state, 10000, 500)[0].cars.map(car => car.y), [-36, -36]);
});

test('a car that teleports is not dragged across the map', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 'A', color: 1, cars: [['x', 20, 3]]}]});
    applyPositions(state, frame(1000, [[0, 0, 0, 0, 0, 0]]), 10000);
    applyPositions(state, frame(1500, [[0, 0, 0, 0, 12000, 0]]), 10500);
    const car = interpolate(state, 10750, 500)[0].cars[0];
    assert.equal(car.x, 0);
    assert.equal(car.z, 1200);
});
