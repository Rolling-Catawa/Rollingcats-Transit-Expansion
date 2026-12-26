import test from 'node:test';
import assert from 'node:assert/strict';
import {timeTickCount, truncateLabel} from '../../../common/src/main/resources/assets/rte/web/map/diagram.mjs';

test('time ticks shrink with the plot width', () => {
    assert.equal(timeTickCount(600), 6);
    assert.equal(timeTickCount(240), 3);
    assert.equal(timeTickCount(80), 1);
});

test('long station labels are truncated to fit', () => {
    const context = {measureText: text => ({width: text.length * 10})};
    assert.equal(truncateLabel(context, '中央车站', 60), '中央车站');
    assert.equal(truncateLabel(context, '中央车站东广场', 60), '中央车站东…');
});
