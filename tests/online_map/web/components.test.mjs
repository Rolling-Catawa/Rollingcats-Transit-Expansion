import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync, readdirSync} from 'node:fs';
import {installDom} from './support/dom.mjs';
import {numberInput, select} from '../../../common/src/main/resources/assets/rte/web/ui/components.mjs';
import {createConsole} from '../../../common/src/main/resources/assets/rte/web/ui/console.mjs';

const webRoot = new URL('../../../common/src/main/resources/assets/rte/web/', import.meta.url);
const menus = () => document.body.querySelectorAll('.ui-select-menu');

function consoleWithRoute() {
    const commands = [];
    const state = {now: 0, trains: [], depots: [], alerts: [], holds: [], stops: [], trainLimits: {}, skips: [], sectionLimits: {}, blocked: {}, yielding: [], routePriorities: {7: 1}};
    const dispatchConsole = createConsole({
        t: key => key,
        state: () => state,
        areas: () => ({depots: [], sidings: [], routes: [{id: '7', name: 'Line 7', color: 255, hidden: false}]}),
        run: (...command) => commands.push(command),
        locate() {},
        locateDepot() {}
    });
    return {dispatchConsole, commands, state};
}

test('the dispatch console opens when there are routes and changes a route priority', () => {
    const document = installDom();
    const {dispatchConsole, commands} = consoleWithRoute();
    dispatchConsole.open();
    assert.ok(document.body.textContent.includes('worldTime'));
    const control = document.body.querySelector('.ui-select');
    assert.equal(control.textContent, 'priority1');
    control.click();
    menus()[0].children[2].click();
    assert.deepEqual(commands, [['route_priority', '7', '2', 'Line 7']]);
    assert.equal(menus().length, 0);
});

test('a refresh of the console keeps an open menu usable and skips unchanged DOM', () => {
    const document = installDom();
    const {dispatchConsole, commands, state} = consoleWithRoute();
    dispatchConsole.open();
    const control = document.body.querySelector('.ui-select');
    control.click();
    dispatchConsole.render();
    assert.ok(control.isConnected);
    control.fire('keydown', {key: 'Escape'});
    assert.equal(menus().length, 0);
    dispatchConsole.render();
    assert.ok(control.isConnected);
    state.routePriorities[7] = 2;
    dispatchConsole.render();
    assert.ok(!control.isConnected);
    assert.deepEqual(commands, []);
});

test('an unchanged refresh keeps the world time input value', () => {
    installDom();
    const {dispatchConsole} = consoleWithRoute();
    dispatchConsole.open();
    const input = document.body.querySelector('.ui-number-input');
    input.value = '18.5';
    dispatchConsole.render();
    assert.ok(input.isConnected);
    assert.equal(input.value, '18.5');
});

test('a summary change while editing keeps the world time input', () => {
    installDom();
    const {dispatchConsole, state} = consoleWithRoute();
    dispatchConsole.open();
    const input = document.body.querySelector('.ui-number-input');
    input.focus();
    input.value = '18.5';
    state.trains = [{id: 'a', name: 'A', dest: '', next: '', speed: 12, status: 0, depot: '', color: 0xffffff}];
    dispatchConsole.render();
    assert.ok(input.isConnected);
    assert.equal(input.value, '18.5');
    assert.equal(document.activeElement, input);
    document.activeElement = document.body;
    dispatchConsole.render();
    assert.ok(input.isConnected);
    assert.equal(input.value, '18.5');
});

test('focus on a closed select does not freeze console refreshes', () => {
    installDom();
    const {dispatchConsole, state} = consoleWithRoute();
    dispatchConsole.open();
    const control = document.body.querySelector('.ui-select');
    control.focus();
    state.routePriorities[7] = 2;
    dispatchConsole.render();
    assert.ok(!control.isConnected);
});

test('train status filters and header sorting update the table', () => {
    installDom();
    const {dispatchConsole, state} = consoleWithRoute();
    state.trains = [
        {id: 'a', name: 'A', dest: '', next: '', speed: 10, status: 0, depot: '', color: 0xffffff},
        {id: 'b', name: 'B', dest: '', next: '', speed: 0, status: 0, depot: '', color: 0xffffff}
    ];
    const all = (node, predicate, out = []) => {
        for (const child of node.children) {
            if (predicate(child)) {
                out.push(child);
            }
            all(child, predicate, out);
        }
        return out;
    };
    const headers = () => all(document.body, node => node.tagName === 'TH');
    const rows = () => all(document.body, node => node.tagName === 'TR' && node.parentNode?.tagName === 'TBODY');
    dispatchConsole.open();
    const tabButtons = all(document.body, node => node.tagName === 'BUTTON' && node.parentNode?.classes.has('console-tabs'));
    tabButtons[1].click();
    headers()[3].click();
    assert.ok(rows()[0].textContent.startsWith('B'));
    headers()[3].click();
    assert.ok(rows()[0].textContent.startsWith('A'));
    const stopped = all(document.body, node => node.tagName === 'BUTTON' && node.textContent === 'stopped')[0];
    stopped.click();
    assert.equal(rows().length, 1);
    assert.ok(rows()[0].textContent.startsWith('B'));
});

test('closing the console closes its open menu', () => {
    const document = installDom();
    const {dispatchConsole} = consoleWithRoute();
    dispatchConsole.open();
    document.body.querySelector('.ui-select').click();
    dispatchConsole.close();
    assert.equal(menus().length, 0);
});

test('a menu closes when its control leaves the page', () => {
    const document = installDom();
    const control = select({options: ['a', 'b'], value: 'a'});
    const panel = document.createElement('div');
    panel.append(control.el);
    document.body.append(panel);
    control.el.click();
    assert.equal(menus().length, 1);
    panel.replaceChildren();
    assert.equal(menus().length, 0);
});

test('an empty or invalid number returns to the last valid value', () => {
    installDom();
    const field = numberInput(30, 10, 600);
    for (const text of ['', '   ', 'abc']) {
        field.input.value = text;
        field.input.fire('blur');
        assert.equal(field.value, '30');
    }
    field.input.value = '700';
    field.input.fire('blur');
    assert.equal(field.value, '600');
    field.input.value = '';
    field.input.fire('blur');
    assert.equal(field.value, '600');
});

test('the web interface uses its own controls instead of native ones', () => {
    const files = ['app.js', ...readdirSync(new URL('ui/', webRoot)).filter(name => name.endsWith('.mjs')).map(name => `ui/${name}`)];
    for (const file of files) {
        const source = readFileSync(new URL(file, webRoot), 'utf8');
        assert.doesNotMatch(source, /window\.confirm|element\('(select|option)'/, file);
    }
});

test('a refresh of the console keeps the world time that was entered', () => {
    const document = installDom();
    const {dispatchConsole, commands} = consoleWithRoute();
    dispatchConsole.open();
    const input = document.body.querySelector('.ui-number-input');
    input.focus();
    input.value = '7.5';
    dispatchConsole.render();
    const after = document.body.querySelector('.ui-number-input');
    assert.equal(after.value, '7.5');
    assert.equal(document.activeElement, after);
    after.parentNode.parentNode.children.at(-1).click();
    assert.equal(commands[0][0], 'set_time');
    assert.equal(Number(commands[0][2]), 7.5);
});
