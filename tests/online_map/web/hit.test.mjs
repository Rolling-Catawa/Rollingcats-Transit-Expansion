import test from 'node:test';
import assert from 'node:assert/strict';
import {nearestRail, pointInArea} from '../../../common/src/main/resources/assets/rte/web/map/hit.mjs';

const rails = [{id: 'a', p: [0, 0, 0, 10, 0, 0]}, {id: 'b', p: [0, 0, 5, 10, 0, 5]}];

test('nearest rail distance', () => {
    const hit = nearestRail(rails, 5, 1, 3);
    assert.equal(hit.id, 'a');
    assert.equal(hit.distance, 1);
});

test('picks the closer rail', () => {
    assert.equal(nearestRail(rails, 5, 4, 3).id, 'b');
});

test('nothing beyond the threshold', () => {
    assert.equal(nearestRail(rails, 5, 2.5, 2), null);
});

test('area containment', () => {
    const area = {minX: 0, minZ: 0, maxX: 10, maxZ: 10};
    assert.ok(pointInArea(area, 10, 10));
    assert.ok(!pointInArea(area, 10.5, 5));
});

test('polyline length in three dimensions', async () => {
    const {polylineLength} = await import('../../../common/src/main/resources/assets/rte/web/map/hit.mjs');
    assert.equal(polylineLength([0, 0, 0, 3, 4, 0, 3, 4, 12]), 17);
    assert.equal(polylineLength([1, 2, 3]), 0);
});
