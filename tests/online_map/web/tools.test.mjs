import test from 'node:test';
import assert from 'node:assert/strict';
import {parseHash, formatHash} from '../../../common/src/main/resources/assets/rte/web/map/urlstate.mjs';
import {decodeStatus, statusKey, badges} from '../../../common/src/main/resources/assets/rte/web/map/status.mjs';
import {routeStops, project, buildSeries, pathLength} from '../../../common/src/main/resources/assets/rte/web/map/diagram.mjs';
import {pinchFactor} from '../../../common/src/main/resources/assets/rte/web/map/camera.mjs';
import {createReplayState, replayAt, createTrainState, applyMeta, applyPositions, interpolate} from '../../../common/src/main/resources/assets/rte/web/map/trains.mjs';

test('hash round trip keeps position, zoom and selection', () => {
    const hash = formatHash({dim: 'minecraft:overworld', x: 120.4, z: -45.6, zoom: 0.123456, train: '00000000000000ab'});
    assert.equal(hash, '#dim=minecraft%3Aoverworld&x=120&z=-46&zoom=0.1235&train=00000000000000ab');
    assert.deepEqual(parseHash(hash), {dim: 'minecraft:overworld', x: 120, z: -46, zoom: 0.1235, train: '00000000000000ab'});
});

test('hash parsing ignores junk and unsafe values', () => {
    assert.deepEqual(parseHash(''), {});
    assert.deepEqual(parseHash('#x=abc&zoom=&station=<script>&foo=1'), {});
    assert.deepEqual(parseHash('#embed=1'), {embed: true});
    assert.deepEqual(parseHash('#embed=0'), {embed: false});
});

test('status bits decode into dispatch states', () => {
    assert.deepEqual(decodeStatus(1), {dwelling: true, held: false, stopped: false, skip: false, limited: false, custom: false, depot: false, yielding: false});
    assert.equal(statusKey(decodeStatus(128), 0), 'yielding');
    assert.equal(statusKey(decodeStatus(64), 0), 'inDepot');
    assert.equal(decodeStatus(32).custom, true);
    assert.equal(badges(decodeStatus(32)), '◆');
    const all = decodeStatus(31);
    assert.ok(all.held && all.stopped && all.skip && all.limited);
    assert.equal(statusKey(decodeStatus(4 | 2), 0), 'emergencyStopped');
    assert.equal(statusKey(decodeStatus(2 | 1), 0), 'held');
    assert.equal(statusKey(decodeStatus(1), 0), 'dwelling');
    assert.equal(statusKey(decodeStatus(0), 0), 'stopped');
    assert.equal(statusKey(decodeStatus(0), 40), 'running');
    assert.equal(badges(decodeStatus(2 | 16)), '⏸⚠');
    assert.equal(badges(decodeStatus(0)), '');
});

test('route stops accumulate straight-line distance', () => {
    const platforms = [
        {id: 'a', name: 'A', areaId: 's1', points: [0, 64, 0, 10, 64, 0]},
        {id: 'b', name: 'B', areaId: 's2', points: [100, 64, 0, 110, 64, 0]},
        {id: 'c', name: 'C', areaId: 's3', points: [105, 64, 50, 105, 64, 60]}
    ];
    const stops = routeStops({platformIds: ['a', 'missing', 'b', 'c']}, platforms);
    assert.deepEqual(stops.map(stop => stop.id), ['a', 'b', 'c']);
    assert.equal(stops[1].distance, 100);
    assert.equal(stops[2].distance, 155);
    const point = project(stops, 55, 3);
    assert.equal(point.distance, 50);
    assert.equal(point.offset, 3);
});

test('diagram series follow trains of the chosen route', () => {
    const stops = [{x: 0, z: 0, distance: 0}, {x: 100, z: 0, distance: 100}];
    const history = {
        meta: [{trains: [{n: 0, id: 't1', route: 'r1', color: 255, name: 'L1'}, {n: 1, id: 't2', route: 'r2', color: 0}]}],
        frames: [
            {t: 1000, v: [[0, 500, 0, 100, 0, 0], [1, 0, 0, 500, 0, 0]]},
            {t: 3000, v: [[0, 500, 0, 300, 0, 0], [1, 0, 0, 500, 0, 0]]},
            {t: 5000, v: [[0, 500, 0, 500, 5000, 0]]}
        ]
    };
    const series = buildSeries(history, 'r1', stops);
    assert.equal(series.length, 1);
    assert.deepEqual(series[0].points, [[1000, 10], [3000, 30]]);
});

test('path length and pinch zoom', () => {
    assert.equal(pathLength([[0, 0], [3, 4], [3, 10]]), 11);
    assert.equal(pathLength([[0, 0]]), 0);
    assert.equal(pinchFactor(100, 200), 2);
    assert.equal(pinchFactor(0, 200), 1);
    assert.equal(pinchFactor(200, 100), 0.5);
});

test('replay keeps the whole history and interpolates by time', () => {
    const history = {
        meta: [{trains: [{n: 0, id: 't1', cars: [['c', 20, 3]]}]}],
        frames: [
            {t: 1000, v: [[0, 100, 2, 0, 0, 0]]},
            {t: 3000, v: [[0, 100, 2, 200, 0, 0]]},
            {t: 5000, v: [[0, 100, 0, 400, 0, 0]]},
            {t: 7000, v: [[0, 100, 0, 600, 0, 0]]},
            {t: 9000, v: [[0, 100, 0, 800, 0, 0]]}
        ]
    };
    const state = createReplayState(history);
    assert.equal(state.start, 1000);
    assert.equal(state.end, 9000);
    assert.equal(state.frames.get(0).length, 5);
    const trains = replayAt(state, 2000);
    assert.equal(trains.length, 1);
    assert.equal(trains[0].cars[0].x, 10);
    assert.equal(trains[0].status, 2);
    assert.equal(replayAt(state, 500).length, 0);
});

test('live state exposes status bits and meta extras', () => {
    const state = createTrainState();
    applyMeta(state, {trains: [{n: 0, id: 't', limit: 60, depot: 'd1', cars: [['c', 20, 3]]}]});
    applyPositions(state, {t: 1000, v: [[0, 0, 1 | 2, 0, 0, 0]]}, 1000);
    const [train] = interpolate(state, 1000, 0);
    assert.equal(train.status, 3);
    assert.equal(train.dwelling, true);
    assert.equal(train.limit, 60);
    assert.equal(train.depot, 'd1');
});
