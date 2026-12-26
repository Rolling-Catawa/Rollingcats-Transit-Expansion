import test from 'node:test';
import assert from 'node:assert/strict';
import {createCamera, worldToScreen, screenToWorld, zoomAt, viewportBox, lodFor, MIN_BLOCKS_PER_PIXEL, MAX_BLOCKS_PER_PIXEL} from '../../../common/src/main/resources/assets/rte/web/map/camera.mjs';

test('world and screen conversions round trip', () => {
    const cam = createCamera({centerX: 120, centerZ: -40, blocksPerPixel: 0.5});
    const [sx, sy] = worldToScreen(cam, 133.25, -12.5, 800, 600);
    const [x, z] = screenToWorld(cam, sx, sy, 800, 600);
    assert.ok(Math.abs(x - 133.25) < 1e-9);
    assert.ok(Math.abs(z + 12.5) < 1e-9);
});

test('screen y grows with world z', () => {
    const cam = createCamera({centerX: 0, centerZ: 0, blocksPerPixel: 1});
    assert.ok(worldToScreen(cam, 0, 10, 800, 600)[1] > worldToScreen(cam, 0, 0, 800, 600)[1]);
});

test('zooming keeps the point under the cursor fixed', () => {
    const cam = createCamera({centerX: 10, centerZ: 20, blocksPerPixel: 1});
    const before = screenToWorld(cam, 100, 100, 800, 600);
    zoomAt(cam, 100, 100, 2, 800, 600);
    const after = screenToWorld(cam, 100, 100, 800, 600);
    assert.ok(Math.abs(before[0] - after[0]) < 1e-9);
    assert.ok(Math.abs(before[1] - after[1]) < 1e-9);
    assert.equal(cam.blocksPerPixel, 0.5);
});

test('zoom is clamped', () => {
    const cam = createCamera({centerX: 0, centerZ: 0, blocksPerPixel: 1});
    zoomAt(cam, 0, 0, 1e9, 800, 600);
    assert.equal(cam.blocksPerPixel, MIN_BLOCKS_PER_PIXEL);
    zoomAt(cam, 0, 0, 1e-9, 800, 600);
    assert.equal(cam.blocksPerPixel, MAX_BLOCKS_PER_PIXEL);
    assert.equal(MIN_BLOCKS_PER_PIXEL, 1 / 32);
    assert.equal(MAX_BLOCKS_PER_PIXEL, 64);
});

test('viewport box covers the canvas', () => {
    const cam = createCamera({centerX: 100, centerZ: 50, blocksPerPixel: 2});
    assert.deepEqual(viewportBox(cam, 800, 600), [-700, -550, 900, 650]);
});

test('lod follows zoom', () => {
    const lods = [0.2, 0.5, 2, 10].map(blocksPerPixel => lodFor(createCamera({centerX: 0, centerZ: 0, blocksPerPixel})));
    assert.deepEqual(lods, [0, 1, 2, 3]);
});

test('request box snaps outward to the request grid', async () => {
    const {requestBox, REQUEST_GRID} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    assert.equal(REQUEST_GRID, 512);
    assert.deepEqual(requestBox([-10, 5, 600, 1000]), [-512, 0, 1024, 1024]);
    assert.deepEqual(requestBox([-10, 5, 600, 1000]), requestBox([-20, 1, 700, 1020]));
});

test('panning moves the centre opposite to the drag', async () => {
    const {panBy} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    const cam = createCamera({centerX: 0, centerZ: 0, blocksPerPixel: 2});
    panBy(cam, 10, -5);
    assert.equal(cam.centerX, -20);
    assert.equal(cam.centerZ, 10);
});

test('request box is limited to the span allowed for the level of detail', async () => {
    const {requestBox, MAX_SPAN_BY_LOD} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    assert.deepEqual(MAX_SPAN_BY_LOD, [2048, 8192, 32768, 65536]);
    const box = requestBox([-61440, -33750, 61440, 33750], 3);
    assert.ok(box[2] - box[0] <= 65536 && box[3] - box[1] <= 65536);
    assert.ok(box[0] <= 0 && box[2] >= 0);
    const small = requestBox([-10, 5, 600, 1000], 0);
    assert.deepEqual(small, [-512, 0, 1024, 1024]);
});

test('eased zoom moves part of the way and settles', async () => {
    const {easeZoomFactor} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    const step = easeZoomFactor(1, 0.5, 16, 80);
    assert.ok(step > 1 && step < 2);
    assert.equal(easeZoomFactor(1, 0.5, 100000, 80), 2);
    assert.equal(easeZoomFactor(1, 1, 16, 80), 1);
});

test('request box is padded beyond the viewport', async () => {
    const {paddedBox} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    assert.deepEqual(paddedBox([0, 0, 100, 50], 0.5), [-50, -25, 150, 75]);
});

test('fitting a box centres it in the visible rect beside the panel', async () => {
    const {fitCamera} = await import('../../../common/src/main/resources/assets/rte/web/map/camera.mjs');
    const cam = createCamera({centerX: 0, centerZ: 0, blocksPerPixel: 1});
    fitCamera(cam, [0, 0, 100, 50], {width: 800, height: 600, insetLeft: 300, insetTop: 0, insetRight: 0, insetBottom: 0});
    const [sx, sy] = worldToScreen(cam, 50, 25, 800, 600);
    assert.ok(Math.abs(sx - (300 + 500 / 2)) < 1e-9);
    assert.ok(Math.abs(sy - 300) < 1e-9);
    assert.ok(50 / cam.blocksPerPixel <= 500 / 1.15 + 1e-9);
});
