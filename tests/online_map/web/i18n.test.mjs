import test from 'node:test';
import assert from 'node:assert/strict';
import {pickLanguage} from '../../../common/src/main/resources/assets/rte/web/map/i18n.mjs';

test('browser languages map to the shipped translations', () => {
    assert.equal(pickLanguage('zh-CN'), 'zh_cn');
    assert.equal(pickLanguage('zh'), 'zh_cn');
    assert.equal(pickLanguage('zh-Hans-CN'), 'zh_cn');
    assert.equal(pickLanguage('zh-TW'), 'zh_tw');
    assert.equal(pickLanguage('zh-Hant'), 'zh_tw');
    assert.equal(pickLanguage('zh-HK'), 'zh_hk');
    assert.equal(pickLanguage('zh-MO'), 'zh_hk');
    assert.equal(pickLanguage('en-GB'), 'en_us');
    assert.equal(pickLanguage(undefined), 'en_us');
});

import {readFileSync, readdirSync} from 'node:fs';

const webRoot = new URL('../../../common/src/main/resources/assets/rte/web/', import.meta.url);
const languages = ['zh_cn', 'zh_tw', 'zh_hk', 'en_us'].map(lang => [lang, JSON.parse(readFileSync(new URL(`i18n/${lang}.json`, webRoot), 'utf8'))]);
const ACTIONS = ['hold', 'release', 'delay', 'skip', 'cancel_skip', 'speed_limit', 'clear_speed_limit', 'stop', 'resume', 'return_depot',
    'depot_generate', 'depot_deploy', 'depot_clear', 'section_limit', 'clear_section_limit', 'block', 'unblock', 'set_time', 'plan_trip', 'custom_trip', 'route_priority'];

test('every language ships the same keys', () => {
    const reference = Object.keys(languages[0][1]).sort();
    for (const [lang, strings] of languages) {
        assert.deepEqual(Object.keys(strings).sort(), reference, lang);
    }
});

test('every key used by the page is translated', () => {
    const sources = ['app.js', ...readdirSync(new URL('ui/', webRoot)).map(name => `ui/${name}`)]
        .map(name => readFileSync(new URL(name, webRoot), 'utf8')).join('\n');
    const keys = new Set([...sources.matchAll(/\bt\('([a-zA-Z_.]+)'\)/g)].map(match => match[1]));
    for (const key of ['auditTime', 'auditPlayer', 'auditAction', 'auditTarget', 'auditResult', 'held', 'emergencyStopped', 'dwelling', 'stopped', 'running', 'colorType', 'colorSpeed']) {
        keys.add(key);
    }
    for (const action of ACTIONS) {
        keys.add(`action.${action}`);
    }
    for (const kind of ['station', 'depot', 'route', 'train', 'coordinate']) {
        keys.add(`kind.${kind}`);
    }
    for (const alert of ['stalled', 'long_hold', 'long_block']) {
        keys.add(`alert.${alert}`);
    }
    for (const [lang, strings] of languages) {
        const missing = [...keys].filter(key => !(key in strings));
        assert.deepEqual(missing, [], lang);
    }
});
