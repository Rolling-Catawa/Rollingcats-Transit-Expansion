import test from 'node:test';
import assert from 'node:assert/strict';
import {strokeTriangles} from '../../../common/src/main/resources/assets/rte/web/map/geometry.mjs';

test('a straight segment becomes two triangles', () => {
    const triangles = strokeTriangles([0, 0, 0, 10, 0, 0], 1);
    assert.equal(triangles.length, 12);
    for (let i = 1; i < triangles.length; i += 2) {
        assert.equal(Math.abs(triangles[i]), 1);
    }
});

test('each segment adds two triangles', () => {
    assert.equal(strokeTriangles([0, 0, 0, 10, 0, 0, 10, 0, 10], 1).length, 24);
});

test('a single point produces nothing', () => {
    assert.equal(strokeTriangles([5, 0, 5], 1).length, 0);
});

test('zero length segments are skipped', () => {
    assert.equal(strokeTriangles([0, 0, 0, 0, 0, 0], 1).length, 0);
});

test('rectangle becomes two triangles', async () => {
    const {rectangleTriangles} = await import('../../../common/src/main/resources/assets/rte/web/map/geometry.mjs');
    const triangles = rectangleTriangles(0, 0, 4, 2);
    assert.equal(triangles.length, 12);
    assert.deepEqual(Array.from(triangles.slice(0, 6)), [0, 0, 4, 0, 0, 2]);
});

test('stroke vertices carry the segment normal instead of a baked width', async () => {
    const {strokeVertices} = await import('../../../common/src/main/resources/assets/rte/web/map/geometry.mjs');
    const vertices = strokeVertices([0, 0, 0, 10, 0, 0]);
    assert.equal(vertices.length, 24);
    const normals = [];
    for (let i = 0; i < vertices.length; i += 4) {
        assert.ok([0, 10].includes(vertices[i]));
        assert.equal(vertices[i + 1], 0);
        normals.push(vertices[i + 3]);
    }
    assert.deepEqual(normals.map(Math.abs), [1, 1, 1, 1, 1, 1]);
    assert.equal(normals.filter(value => value > 0).length, 3);
    assert.equal(strokeVertices([1, 0, 1]).length, 0);
    assert.equal(strokeVertices([1, 0, 1, 1, 0, 1]).length, 0);
});
