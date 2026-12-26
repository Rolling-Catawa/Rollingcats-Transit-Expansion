import test from 'node:test';
import assert from 'node:assert/strict';

const stored = new Map();
globalThis.localStorage = {
    getItem: key => stored.get(key) ?? null,
    setItem: (key, value) => stored.set(key, value),
    removeItem: key => stored.delete(key)
};
const {currentPreference, currentTheme, cycleTheme, onThemeChange, setTheme, themePalette} =
    await import('../../../common/src/main/resources/assets/rte/web/theme.mjs');

function keysOf(value, prefix = '') {
    return Object.entries(value).flatMap(([key, child]) =>
        child && typeof child === 'object' && !Array.isArray(child) ? keysOf(child, `${prefix}${key}.`) : [`${prefix}${key}`]);
}

test('the theme follows the system until one is chosen', () => {
    assert.equal(currentPreference(), 'auto');
    assert.equal(currentTheme(), 'dark');
    assert.equal(cycleTheme(), 'light');
    assert.equal(stored.get('rte.theme'), 'light');
    assert.equal(cycleTheme(), 'dark');
    assert.equal(cycleTheme(), 'auto');
    assert.equal(stored.has('rte.theme'), false);
});

test('listeners hear about a change until they unsubscribe', () => {
    const seen = [];
    const unsubscribe = onThemeChange(theme => seen.push(theme));
    setTheme('light');
    unsubscribe();
    setTheme('dark');
    assert.deepEqual(seen, ['light']);
});

test('both palettes define the same colours', () => {
    setTheme('light');
    const light = keysOf(themePalette());
    setTheme('dark');
    assert.deepEqual(light, keysOf(themePalette()));
});
