import {element, button, numberInput, formatDuration, formatClock, select as selectField, searchField} from './dom.mjs';
import {fetchAudit} from '../map/api.mjs';
import {decodeStatus, statusKey} from '../map/status.mjs';
import {displayName} from '../map/renderer.mjs';
import {cssColor} from '../map/style.mjs';

const TABS = ['overview', 'trains', 'alerts', 'orders', 'audit'];
const ALERT_LEVEL = {stalled: 'warn', long_hold: 'notice', long_block: 'danger'};
const COLUMNS = [
    ['name', 'colRoute'], ['dest', 'destination'], ['next', 'nextStation'], ['speed', 'trainSpeed'], ['status', 'status']
];

export function createConsole(ctx) {
    const t = ctx.t;
    const root = element('aside');
    root.id = 'console';
    root.hidden = true;
    const header = element('div', undefined, 'console-header');
    const title = element('h2', t('dispatchPanel'));
    const clock = element('span', '', 'console-clock');
    header.append(title, clock, button('×', close, 'icon'));
    const tabBar = element('div', undefined, 'console-tabs');
    const body = element('div', undefined, 'console-body');
    root.append(header, tabBar, body);
    document.body.append(root);

    const view = {tab: 'overview', filter: '', statusFilter: 'all', sort: 'name', ascending: true, audit: null, auditLoading: false, hour: null};
    const tabButtons = new Map();
    for (const tab of TABS) {
        const tabButton = button('', () => select(tab));
        tabButtons.set(tab, tabButton);
        tabBar.append(tabButton);
    }

    function open() {
        root.hidden = false;
        document.body.classList.add('console-open');
        render();
    }

    function close() {
        root.hidden = true;
        body.replaceChildren();
        document.body.classList.remove('console-open');
    }

    function toggle() {
        if (root.hidden) {
            open();
        } else {
            close();
        }
    }

    function select(tab) {
        view.tab = tab;
        if (tab === 'audit') {
            loadAudit();
        }
        render();
    }

    async function loadAudit() {
        if (view.auditLoading) {
            return;
        }
        view.auditLoading = true;
        try {
            const response = await fetchAudit(200);
            view.audit = response.ok ? response.data.entries ?? [] : [];
        } finally {
            view.auditLoading = false;
        }
        if (view.tab === 'audit') {
            render();
        }
    }

    function counts(state) {
        const all = state?.trains ?? [];
        const trains = all.filter(train => !decodeStatus(train.status).depot);
        const statuses = trains.map(train => decodeStatus(train.status));
        return {
            trains: trains.length,
            inDepot: all.length - trains.length,
            running: trains.filter(train => train.speed > 0).length,
            dwelling: statuses.filter(status => status.dwelling).length,
            held: statuses.filter(status => status.held).length,
            stopped: statuses.filter(status => status.stopped).length,
            custom: statuses.filter(status => status.custom).length,
            yielding: statuses.filter(status => status.yielding).length,
            alerts: state?.alerts?.length ?? 0,
            blocked: Object.keys(state?.blocked ?? {}).length,
            limited: Object.keys(state?.sectionLimits ?? {}).length,
            orders: (state?.holds?.length ?? 0) + (state?.stops?.length ?? 0) + Object.keys(state?.trainLimits ?? {}).length
                + (state?.skips?.length ?? 0) + Object.keys(state?.sectionLimits ?? {}).length + Object.keys(state?.blocked ?? {}).length
        };
    }

    function render() {
        if (root.hidden) {
            return;
        }
        const state = ctx.state();
        const summary = counts(state);
        clock.textContent = state?.now ? formatClock(state.now) : '';
        const labels = {
            overview: t('tabOverview'), trains: `${t('tabTrains')} ${summary.trains}`, alerts: `${t('alerts')} ${summary.alerts}`,
            orders: `${t('tabOrders')} ${summary.orders}`, audit: t('auditLog')
        };
        for (const [tab, tabButton] of tabButtons) {
            tabButton.textContent = labels[tab];
            tabButton.classList.toggle('active', tab === view.tab);
            tabButton.classList.toggle('alerting', tab === 'alerts' && summary.alerts > 0);
        }
        if (body.querySelector('.ui-select.is-open')) {
            return;
        }
        const focused = document.activeElement;
        const editingHour = Boolean(focused && view.hour?.el.contains?.(focused));
        const keepFilter = view.tab === 'trains' && Boolean(focused?.closest?.('.console-filter'));
        if (keepFilter) {
            renderTrainRows(state);
            return;
        }
        body.replaceChildren();
        if (!state) {
            body.append(element('p', t('loading'), 'muted'));
            return;
        }
        const renderers = {
            overview: () => renderOverview(state, summary),
            trains: () => renderTrains(state),
            alerts: () => renderAlerts(state),
            orders: () => renderOrders(state),
            audit: () => renderAudit()
        };
        renderers[view.tab]();
        if (editingHour && focused.isConnected) {
            focused.focus();
        }
    }

    function card(value, label, tone, onClick) {
        const node = element('div', undefined, `kpi ${tone ?? ''}`);
        node.append(element('strong', String(value)), element('span', label));
        if (onClick) {
            node.classList.add('clickable');
            node.addEventListener('click', onClick);
        }
        return node;
    }

    function renderOverview(state, summary) {
        const grid = element('div', undefined, 'kpi-grid');
        grid.append(
            card(summary.trains, t('kpiTrains'), '', () => select('trains')),
            card(summary.inDepot, t('kpiInDepot'), ''),
            card(summary.running, t('running'), 'ok'),
            card(summary.held + summary.stopped, t('kpiHeld'), summary.held + summary.stopped > 0 ? 'notice' : '', () => select('orders')),
            card(summary.yielding, t('yielding'), summary.yielding > 0 ? 'info' : ''),
            card(summary.alerts, t('alerts'), summary.alerts > 0 ? 'danger' : 'ok', () => select('alerts')),
            card(summary.blocked, t('blockedSection'), summary.blocked > 0 ? 'danger' : ''),
            card(summary.limited, t('sectionLimit'), summary.limited > 0 ? 'notice' : ''),
            card(summary.dwelling, t('dwelling'), '')
        );
        body.append(grid);

        body.append(element('h3', t('depots')));
        const areas = ctx.areas();
        for (const depotState of state.depots ?? []) {
            const depot = areas?.depots.find(item => item.id === depotState.id);
            const box = element('div', undefined, 'depot-card');
            const head = element('div', undefined, 'depot-head');
            const name = element('strong', depot ? displayName(depot.name) : depotState.id);
            const chip = element('span', t(`generation.${depotState.status}`), `chip ${depotState.status === 'SUCCESSFUL' ? 'ok' : 'danger'}`);
            head.append(name, chip);
            box.append(head);
            const trainsHere = (state.trains ?? []).filter(train => train.depot === depotState.id).length;
            box.append(element('div', `${t('trainCount')} ${trainsHere}${depotState.generatedAt > 0 ? ` · ${t('generatedAt')} ${new Date(depotState.generatedAt).toLocaleString()}` : ''}`, 'muted'));
            const sidingList = element('div', undefined, 'siding-chips');
            (depotState.sidings ?? []).forEach((siding, index) => {
                const label = areas?.sidings.find(item => item.id === siding.id)?.name || `${index + 1}`;
                const state = !siding.available ? ['sidingNoTrain', 'muted'] : siding.onRoute > 0 ? ['sidingOut', 'notice'] : ['sidingIdle', 'ok'];
                sidingList.append(element('span', `${t('siding')} ${label} · ${t(state[0]).replace('%s', siding.onRoute)}`, `chip ${state[1]}`));
            });
            box.append(sidingList);
            const actions = element('div', undefined, 'button-row');
            if (depot) {
                actions.append(button(t('locate'), () => ctx.locateDepot(depot)));
            }
            actions.append(
                button(t('action.depot_generate'), () => ctx.run('depot_generate', depotState.id, undefined, depot ? displayName(depot.name) : '')),
                button(t('action.depot_deploy'), () => ctx.run('depot_deploy', depotState.id, undefined, depot ? displayName(depot.name) : ''), 'danger'),
                button(t('action.depot_clear'), () => ctx.run('depot_clear', depotState.id, undefined, depot ? displayName(depot.name) : ''), 'danger')
            );
            box.append(actions);
            body.append(box);
        }

        body.append(element('h3', t('routePriority')));
        body.append(element('p', t('routePriorityHelp'), 'muted'));
        const priorityList = element('div', undefined, 'order-list');
        for (const route of (areas?.routes ?? []).filter(item => !item.hidden)) {
            const row = element('div', undefined, 'order-row');
            const name = element('span');
            const swatch = element('span', undefined, 'swatch');
            swatch.style.background = cssColor(route.color);
            name.append(swatch, document.createTextNode(` ${displayName(route.name)}`));
            const current = state.routePriorities?.[route.id] ?? 0;
            const prioritySelect = selectField({
                options: [0, 1, 2].map(level => ({value: String(level), label: t(`priority${level}`)})),
                value: String(current),
                ariaLabel: displayName(route.name),
                onChange: value => ctx.run('route_priority', route.id, value, displayName(route.name)),
            });
            row.append(name, prioritySelect.el);
            priorityList.append(row);
        }
        body.append(priorityList);

        body.append(element('h3', t('worldTime')));
        const timeRow = element('div', undefined, 'value-row');
        view.hour ??= numberInput(12, 0, 23.99, 0.5);
        const hour = view.hour;
        timeRow.append(hour.el, element('span', t('hour'), 'unit'), button(t('action.set_time'), () => ctx.run('set_time', undefined, hour.value, `${hour.value}:00`), 'danger'));
        body.append(timeRow);
    }

    function trainLabel(train) {
        const status = decodeStatus(train.status);
        return train.name ? displayName(train.name) : status.custom ? t('customTrip') : status.depot ? t('depotTrain') : train.id;
    }

    function sortedTrains(state) {
        const needle = view.filter.trim().toLowerCase();
        const trains = (state.trains ?? []).filter(train => {
            const status = decodeStatus(train.status);
            const matchesStatus = view.statusFilter === 'all'
                || view.statusFilter === 'running' && train.speed > 0
                || view.statusFilter === 'stopped' && train.speed <= 0
                || view.statusFilter === 'dispatched' && (status.held || status.stopped || status.limited || status.skip || status.custom || status.yielding)
                || view.statusFilter === 'depot' && status.depot;
            if (!matchesStatus) {
                return false;
            }
            if (!needle) {
                return true;
            }
            return [trainLabel(train), displayName(train.dest ?? ''), displayName(train.next ?? ''), train.id].some(text => text.toLowerCase().includes(needle));
        });
        const value = train => {
            switch (view.sort) {
                case 'speed':
                    return train.speed;
                case 'status':
                    return statusKey(decodeStatus(train.status), train.speed);
                case 'dest':
                    return displayName(train.dest ?? '');
                case 'next':
                    return displayName(train.next ?? '');
                default:
                    return trainLabel(train);
            }
        };
        trains.sort((a, b) => {
            const left = value(a);
            const right = value(b);
            const order = typeof left === 'number' ? left - right : String(left).localeCompare(String(right), 'zh');
            return view.ascending ? order : -order;
        });
        return trains;
    }

    let tableBody = null;
    let countLabel = null;

    function renderTrains(state) {
        const toolbar = element('div', undefined, 'console-toolbar');
        const filter = searchField({
            placeholder: t('filterTrains'),
            value: view.filter,
            className: 'console-filter',
            ariaLabel: t('filterTrains'),
            onInput: value => {
                view.filter = value;
                renderTrainRows(ctx.state());
            },
        });
        const chips = element('div', undefined, 'segmented');
        for (const [key, label] of [['all', 'filterAll'], ['running', 'running'], ['stopped', 'stopped'], ['dispatched', 'filterDispatched'], ['depot', 'inDepot']]) {
            const chip = button(t(label), () => {
                view.statusFilter = key;
                render();
            });
            chip.classList.toggle('active', view.statusFilter === key);
            chips.append(chip);
        }
        countLabel = element('span', '', 'muted');
        toolbar.append(filter.el, chips, countLabel);
        body.append(toolbar);
        const table = element('table', undefined, 'train-table');
        const head = element('tr');
        for (const [key, label] of COLUMNS) {
            const cell = element('th', `${t(label)}${view.sort === key ? (view.ascending ? ' ▲' : ' ▼') : ''}`);
            cell.addEventListener('click', () => {
                view.ascending = view.sort === key ? !view.ascending : true;
                view.sort = key;
                render();
            });
            head.append(cell);
        }
        head.append(element('th', ''));
        const thead = element('thead');
        thead.append(head);
        tableBody = element('tbody');
        table.append(thead, tableBody);
        body.append(table);
        renderTrainRows(state);
    }

    function renderTrainRows(state) {
        if (!tableBody || !state) {
            return;
        }
        const trains = sortedTrains(state);
        countLabel.textContent = t('trainsShown').replace('%s', trains.length);
        tableBody.replaceChildren();
        for (const train of trains) {
            const status = decodeStatus(train.status);
            const row = element('tr');
            const nameCell = element('td');
            const swatch = element('span', undefined, 'swatch');
            swatch.style.background = cssColor(train.color || 0xffffff);
            nameCell.append(swatch, element('span', trainLabel(train)));
            const key = statusKey(status, train.speed);
            const statusCell = element('td');
            statusCell.append(element('span', t(key), `chip ${key}`));
            if (Number.isFinite(train.limit)) {
                statusCell.append(element('span', `≤${train.limit}`, 'chip notice'));
            }
            if (status.skip) {
                statusCell.append(element('span', '»', 'chip info'));
            }
            const actions = element('td', undefined, 'row-actions');
            actions.append(status.held
                ? button('▶', event => {
                    event.stopPropagation();
                    ctx.run('release', train.id, undefined, trainLabel(train));
                }, 'mini')
                : button('⏸', event => {
                    event.stopPropagation();
                    ctx.run('hold', train.id, undefined, trainLabel(train));
                }, 'mini'));
            actions.append(status.stopped
                ? button('↺', event => {
                    event.stopPropagation();
                    ctx.run('resume', train.id, undefined, trainLabel(train));
                }, 'mini')
                : button('■', event => {
                    event.stopPropagation();
                    ctx.run('stop', train.id, undefined, trainLabel(train));
                }, 'mini danger'));
            row.append(nameCell, element('td', displayName(train.dest ?? '') || '-'), element('td', displayName(train.next ?? '') || '-'),
                element('td', `${train.speed}`, 'number'), statusCell, actions);
            row.addEventListener('click', () => ctx.locate({train: train.id}));
            tableBody.append(row);
        }
        if (trains.length === 0) {
            const row = element('tr');
            const cell = element('td', t('noResults'), 'muted');
            cell.colSpan = 6;
            row.append(cell);
            tableBody.append(row);
        }
    }

    function renderAlerts(state) {
        if (!state.alerts.length) {
            body.append(element('p', t('noAlerts'), 'empty-state'));
            return;
        }
        const names = new Map((state.trains ?? []).map(train => [train.id, train]));
        for (const alert of state.alerts) {
            const train = names.get(alert.target);
            const item = element('div', undefined, `alert-card ${ALERT_LEVEL[alert.kind] ?? 'warn'}`);
            const text = element('div');
            text.append(element('strong', t(`alert.${alert.kind}`)),
                element('div', alert.kind === 'long_block' ? alert.target : (train ? trainLabel(train) : displayName(alert.name || alert.target))),
                element('div', formatDuration(alert.duration), 'muted'));
            item.append(text, button(t('locate'), () => ctx.locate(alert.kind === 'long_block' ? {rail: alert.target} : {train: alert.target})));
            body.append(item);
        }
    }

    function renderOrders(state) {
        const names = new Map((state.trains ?? []).map(train => [train.id, train]));
        const label = id => names.has(id) ? trainLabel(names.get(id)) : id;
        const groups = [
            ['held', state.holds.map(hold => ({text: `${label(hold.vehicle)}${hold.until ? ` · ${t('until')} ${formatClock(hold.until)}` : ''}`, action: 'release', target: hold.vehicle, locate: {train: hold.vehicle}}))],
            ['emergencyStopped', state.stops.map(id => ({text: label(id), action: 'resume', target: id, locate: {train: id}}))],
            ['tempLimit', Object.entries(state.trainLimits).map(([id, kph]) => ({text: `${label(id)} ≤ ${kph} km/h`, action: 'clear_speed_limit', target: id, locate: {train: id}}))],
            ['skipPending', state.skips.map(id => ({text: label(id), action: 'cancel_skip', target: id, locate: {train: id}}))],
            ['sectionLimit', Object.entries(state.sectionLimits).map(([rail, kph]) => ({text: `≤ ${kph} km/h`, action: 'clear_section_limit', target: rail, locate: {rail}}))],
            ['blockedSection', Object.keys(state.blocked).map(rail => ({text: rail.slice(0, 24), action: 'unblock', target: rail, locate: {rail}}))],
            ['yielding', (state.yielding ?? []).map(item => ({text: `${label(item.vehicle)} ⇄ ${label(item.for)} · ${formatDuration(state.now - item.since)}`, locate: {train: item.vehicle}}))],
            ['customTrip', (state.trains ?? []).filter(train => decodeStatus(train.status).custom).map(train => ({text: `${trainLabel(train)} → ${displayName(train.dest ?? '')}`, action: 'return_depot', target: train.id, locate: {train: train.id}}))]
        ];
        let any = false;
        for (const [key, items] of groups) {
            if (!items.length) {
                continue;
            }
            any = true;
            body.append(element('h3', `${t(key)} (${items.length})`));
            const list = element('div', undefined, 'order-list');
            for (const item of items) {
                const row = element('div', undefined, 'order-row');
                const text = element('span', item.text);
                text.addEventListener('click', () => ctx.locate(item.locate));
                row.append(text);
                if (item.action) {
                    row.append(button(t(`action.${item.action}`), () => ctx.run(item.action, item.target, undefined, item.text), item.action === 'return_depot' ? 'danger' : ''));
                }
                list.append(row);
            }
            body.append(list);
        }
        if (!any) {
            body.append(element('p', t('noOrders'), 'empty-state'));
        }
    }

    function renderAudit() {
        const toolbar = element('div', undefined, 'console-toolbar');
        toolbar.append(button(t('refresh'), loadAudit));
        body.append(toolbar);
        if (!view.audit) {
            body.append(element('p', t('loading'), 'muted'));
            return;
        }
        if (!view.audit.length) {
            body.append(element('p', t('auditEmpty'), 'empty-state'));
            return;
        }
        const table = element('table', undefined, 'audit');
        const head = element('tr');
        for (const key of ['auditTime', 'auditPlayer', 'auditAction', 'auditResult']) {
            head.append(element('th', t(key)));
        }
        table.append(head);
        for (const entry of view.audit) {
            const row = element('tr');
            row.append(element('td', formatClock(entry.time)), element('td', entry.player),
                element('td', `${t(`action.${entry.action}`)}${entry.detail ? ' ' + entry.detail : ''}`),
                element('td', entry.success ? t('result.ok') : t(`result.${entry.result}`), entry.success ? '' : 'failed'));
            row.title = `${new Date(entry.time).toLocaleString()} · ${entry.target}`;
            table.append(row);
        }
        body.append(table);
    }

    return {open, close, toggle, render, isOpen: () => !root.hidden};
}
