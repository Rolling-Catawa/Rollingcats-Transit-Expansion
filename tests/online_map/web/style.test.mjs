import test from 'node:test';
import assert from 'node:assert/strict';
import {railColor, hexColor, areaFill, areaStroke} from '../../../common/src/main/resources/assets/rte/web/map/style.mjs';

test('speed colours', () => {
    assert.deepEqual(railColor({speed: 40, type: 'BRICKS'}, 'speed'), hexColor('#2E7D32'));
    assert.deepEqual(railColor({speed: 41, type: 'BRICKS'}, 'speed'), hexColor('#F9A825'));
    assert.deepEqual(railColor({speed: 80, type: 'BRICKS'}, 'speed'), hexColor('#F9A825'));
    assert.deepEqual(railColor({speed: 160, type: 'BRICKS'}, 'speed'), hexColor('#EF6C00'));
    assert.deepEqual(railColor({speed: 200, type: 'BRICKS'}, 'speed'), hexColor('#C62828'));
});

test('type colours', () => {
    assert.deepEqual(railColor({speed: 80, type: 'PLATFORM'}, 'type'), hexColor('#FFB000'));
    assert.deepEqual(railColor({speed: 80, type: 'SIDING'}, 'type'), hexColor('#3FA7FF'));
    assert.deepEqual(railColor({speed: 80, type: 'TURN_BACK'}, 'type'), hexColor('#B36BFF'));
    assert.deepEqual(railColor({speed: 80, type: 'BRICKS'}, 'type'), hexColor('#D0D0D0'));
});

test('hex colour parsing', () => {
    assert.deepEqual(hexColor('#FF8000'), [1, 128 / 255, 0, 1]);
});

test('area colours use the object colour with fixed alpha', () => {
    assert.deepEqual(areaFill(0xFF0000), [1, 0, 0, 0.18]);
    assert.deepEqual(areaStroke(0x0000FF), [0, 0, 1, 0.9]);
});

test('integer colours to rgba and css', async () => {
    const {intColor, cssColor} = await import('../../../common/src/main/resources/assets/rte/web/map/style.mjs');
    assert.deepEqual(intColor(0x00FF00, 0.5), [0, 1, 0, 0.5]);
    assert.equal(cssColor(0xAB12), '#00ab12');
    assert.equal(cssColor(-1), '#ffffff');
});

test('route colours fall back to type colours', () => {
    assert.deepEqual(railColor({speed: 80, type: 'BRICKS', rc: 0x00897B}, 'route'), [0, 0x89 / 255, 0x7B / 255, 1]);
    assert.deepEqual(railColor({speed: 80, type: 'PLATFORM'}, 'route'), hexColor('#FFB000'));
});

test('unknown or prototype rail types fall back safely', () => {
    assert.deepEqual(railColor({speed: 80, type: 'toString'}, 'type'), hexColor('#D0D0D0'));
    assert.deepEqual(railColor({speed: 80, type: '__proto__'}, 'type'), hexColor('#D0D0D0'));
});
