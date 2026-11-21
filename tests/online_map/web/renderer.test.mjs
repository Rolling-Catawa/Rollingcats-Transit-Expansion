import test from 'node:test';
import assert from 'node:assert/strict';
import {displayName} from '../../../common/src/main/resources/assets/rte/web/map/renderer.mjs';

test('station names join their language parts', () => {
    assert.equal(displayName('中央站|Central'), '中央站 Central');
    assert.equal(displayName('单名'), '单名');
    assert.equal(displayName('a||b|'), 'a b');
});
