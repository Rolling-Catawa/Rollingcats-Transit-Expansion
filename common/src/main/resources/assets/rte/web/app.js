import {createCamera, zoomAt, panBy, viewportBox, requestBox, lodFor, screenToWorld, easeZoomFactor, paddedBox, pinchFactor, centerOn, MIN_BLOCKS_PER_PIXEL, MAX_BLOCKS_PER_PIXEL} from './map/camera.mjs';
import {createRenderer, displayName} from './map/renderer.mjs';
import {loadInfo, loadAreas, loadRails} from './map/data.mjs';
import {nearestRail, pointInArea, polylineLength} from './map/hit.mjs';
import {cssColor} from './map/style.mjs';
import {pickLanguage} from './map/i18n.mjs';
import {openTrainStream} from './map/stream.mjs';
import {createTrainState, applyMeta, applyPositions, interpolate, trainAt, createReplayState, replayAt, shouldSwapStream} from './map/trains.mjs';
import {levelFor, visibleTiles, tileKey} from './map/tiles.mjs';
import {parseHash, formatHash} from './map/urlstate.mjs';
import {decodeStatus, statusKey, badges} from './map/status.mjs';
import {pathLength} from './map/diagram.mjs';
import {fetchSession, login, logout, fetchDispatchState, search, fetchPlayers, fetchHistory, fetchSwitches} from './map/api.mjs';
import {element, button, labelled, detailRows, modal, toast, formatClock, select as selectField, toggle, slider, searchField, textField} from './ui/dom.mjs';
import {createDispatcher} from './ui/dispatch.mjs';
import {openDiagram} from './ui/diagram-view.mjs';
import {createTripPlanner, PREVIEW_COLOR} from './ui/trip.mjs';
import {createConsole} from './ui/console.mjs';
import {viewBox, lodForDistance} from './map/scene3d.mjs';
import {currentPreference, cycleTheme, onThemeChange} from './theme.mjs';

const RAIL_LOAD_DELAY_MS = 60;
const ZOOM_EASE_MS = 70;
const REQUEST_PADDING = 0.5;
const HIT_PIXELS = 6;
const CLICK_PIXELS = 4;
const AREA_REFRESH_MS = 10000;
const RAIL_REFRESH_MS = 10000;
const TILE_REFRESH_MS = 15000;
const TILE_MISSING_RETRY_MS = 30000;
const MAX_TILE_LOADS = 6;
const DISPATCH_REFRESH_MS = 3000;
const PLAYER_REFRESH_MS = 2000;
const SWITCH_REFRESH_MS = 5000;
const SWITCH_ARROW = 8;
const FOLLOW_REFRESH_MS = 1000;
const HASH_DELAY_MS = 400;
const SEARCH_DELAY_MS = 200;
const BLOCKED_COLOR = '#E53935';
const SECTION_LIMIT_COLOR = '#FB8C00';
const MEASURE_COLOR = '#80DEEA';
const PLAYER_COLOR = '#4FC3F7';
const SWITCH_COLOR = '#FFD54F';
const BADGE_COLOR = '#FFD54F';
const VIEW3D_DATA_DELAY_MS = 250;
const VIEW3D_MIN_DISTANCE = 150;
const VIEW3D_MAX_DISTANCE = 15000;
const VIEW3D_START_FACTOR = 1.1;

const mapCanvas = document.getElementById('map');
const overlayCanvas = document.getElementById('overlay');
const view3dCanvas = document.getElementById('view3d');
const panel = document.getElementById('panel');
const camera = createCamera({centerX: 0, centerZ: 0, blocksPerPixel: 1});
const view = {
    dimension: '', areas: null, rails: [], strings: {}, railTimer: 0, railRequest: 0, selection: null, trainState: createTrainState(), stream: null,
    trains: [], tiles: new Map(), tileLoads: 0, terrain: true, zoomTarget: null, lastFrame: 0, session: {loggedIn: false, canDispatch: false},
    dispatch: null, routeFilter: '', follow: null, followRefresh: 0, measure: null, replay: null, players: [], showPlayers: false, switches: [],
    hashTimer: 0, embed: false, colorMode: 'type', mode3d: null
};
let renderer;
let dispatcher;
let tripPlanner;
let dispatchConsole;

async function loadStrings() {
    const preferred = pickLanguage(navigator.language);
    for (const lang of [preferred, 'en_us']) {
        try {
            const response = await fetch(`i18n/${lang}.json`);
            if (response.ok) {
                return await response.json();
            }
        } catch (e) {
            continue;
        }
    }
    return {};
}

function t(key) {
    return view.strings[key] ?? key;
}

function resize() {
    const ratio = window.devicePixelRatio || 1;
    for (const canvas of [mapCanvas, overlayCanvas]) {
        canvas.width = Math.round(canvas.clientWidth * ratio);
        canvas.height = Math.round(canvas.clientHeight * ratio);
    }
}

function tileUrl(tile) {
    return `tiles/${encodeURIComponent(view.dimension)}/${tile.level}/${tile.x}/${tile.z}.png`;
}

async function loadTile(tile, entry) {
    view.tileLoads++;
    entry.loading = true;
    try {
        const response = await fetch(tileUrl(tile), {cache: 'no-cache'});
        entry.checkedAt = performance.now();
        if (response.status === 404) {
            entry.missing = true;
            return;
        }
        if (!response.ok) {
            return;
        }
        const etag = response.headers.get('ETag');
        if (etag && etag === entry.etag) {
            return;
        }
        entry.image = await createImageBitmap(await response.blob());
        entry.etag = etag;
        entry.missing = false;
    } catch (e) {
        entry.checkedAt = performance.now();
    } finally {
        entry.loading = false;
        view.tileLoads--;
    }
}

function tileEntry(tile) {
    const key = `${view.dimension}|${tileKey(tile)}`;
    let entry = view.tiles.get(key);
    if (!entry) {
        entry = {key, image: null, etag: null, missing: false, loading: false, checkedAt: 0};
        view.tiles.set(key, entry);
    }
    return entry;
}

function updateTiles() {
    if (!view.terrain || !view.info?.features?.terrain || !view.dimension) {
        renderer.setTiles([]);
        return;
    }
    const maxLevel = view.info.maxLevel ?? 6;
    const tileSize = view.info.tileSize ?? 256;
    const level = levelFor(camera.blocksPerPixel, maxLevel);
    const tiles = visibleTiles(viewportBox(camera, mapCanvas.clientWidth, mapCanvas.clientHeight), level, tileSize);
    const now = performance.now();
    const drawn = new Map();
    for (const tile of tiles) {
        const entry = tileEntry(tile);
        const stale = now - entry.checkedAt > (entry.missing ? TILE_MISSING_RETRY_MS : TILE_REFRESH_MS);
        if (!entry.loading && stale && view.tileLoads < MAX_TILE_LOADS) {
            loadTile(tile, entry);
        }
        if (entry.image) {
            drawn.set(entry.key, {...tile, key: entry.key, image: entry.image});
        } else if (level < maxLevel) {
            const parent = visibleTiles([tile.minX, tile.minZ, tile.minX, tile.minZ], level + 1, tileSize)[0];
            const parentEntry = tileEntry(parent);
            if (parentEntry.image) {
                drawn.set(parentEntry.key, {...parent, key: parentEntry.key, image: parentEntry.image});
            } else if (!parentEntry.loading && now - parentEntry.checkedAt > TILE_MISSING_RETRY_MS && view.tileLoads < MAX_TILE_LOADS) {
                loadTile(parent, parentEntry);
            }
        }
    }
    renderer.setTiles([...drawn.values()].sort((a, b) => b.level - a.level));
}

function stepZoom(now) {
    const dt = view.lastFrame ? Math.min(100, now - view.lastFrame) : 16;
    view.lastFrame = now;
    const target = view.zoomTarget;
    if (!target) {
        return;
    }
    const factor = easeZoomFactor(camera.blocksPerPixel, target.blocksPerPixel, dt, ZOOM_EASE_MS);
    zoomAt(camera, target.sx, target.sy, factor, mapCanvas.clientWidth, mapCanvas.clientHeight);
    if (Math.abs(Math.log(camera.blocksPerPixel / target.blocksPerPixel)) < 0.002) {
        zoomAt(camera, target.sx, target.sy, camera.blocksPerPixel / target.blocksPerPixel, mapCanvas.clientWidth, mapCanvas.clientHeight);
        view.zoomTarget = null;
        scheduleRails();
    }
}

function stepReplay(now) {
    const replay = view.replay;
    if (!replay) {
        return;
    }
    const dt = replay.lastTick ? now - replay.lastTick : 0;
    replay.lastTick = now;
    if (replay.playing) {
        replay.time = Math.min(replay.state.end, replay.time + dt * replay.speed);
        if (replay.time >= replay.state.end) {
            replay.playing = false;
        }
    }
    updateReplayBar();
}

function visibleTrains(trains) {
    return view.routeFilter ? trains.filter(train => train.route === view.routeFilter) : trains;
}

function stepFollow(now) {
    if (!view.follow) {
        return;
    }
    const train = view.trains.find(item => item.id === view.follow);
    if (!train || train.cars.length === 0) {
        return;
    }
    centerOn(camera, train.cars[0].x, train.cars[0].z);
    if (now - view.followRefresh > FOLLOW_REFRESH_MS) {
        view.followRefresh = now;
        refreshRails();
        scheduleHash();
    }
}

function markers() {
    const result = [];
    for (const train of view.trains) {
        const text = badges(decodeStatus(train.status));
        if (text && train.cars.length > 0) {
            result.push({kind: 'label', x: train.cars[0].x, z: train.cars[0].z, text, color: BADGE_COLOR});
        }
    }
    if (view.showPlayers) {
        for (const player of view.players) {
            result.push({kind: 'dot', x: player.x, z: player.z, text: player.name, color: PLAYER_COLOR});
        }
    }
    for (const junction of view.switches) {
        const x = junction.x + 0.5;
        const z = junction.z + 0.5;
        const dx = junction.d[junction.s * 2] ?? 0;
        const dz = junction.d[junction.s * 2 + 1] ?? 0;
        result.push({kind: 'path', points: [[x, z], [x + dx * SWITCH_ARROW, z + dz * SWITCH_ARROW]], color: SWITCH_COLOR});
        result.push({kind: 'dot', x, z, text: '', color: SWITCH_COLOR});
    }
    result.push(...(tripPlanner?.markers() ?? []));
    if (view.measure && view.measure.points.length > 0) {
        result.push({kind: 'path', points: view.measure.points, color: MEASURE_COLOR});
        const last = view.measure.points[view.measure.points.length - 1];
        result.push({kind: 'label', x: last[0], z: last[1], text: `${pathLength(view.measure.points).toFixed(1)} m`, color: MEASURE_COLOR});
    }
    return result;
}

function frameLoop(now) {
    if (renderer) {
        if (!view.mode3d) {
            stepZoom(now);
        }
        stepReplay(now);
        promoteStream(performance.now());
        const trains = view.replay ? replayAt(view.replay.state, view.replay.time) : interpolate(view.trainState, performance.now());
        view.trains = visibleTrains(trains);
        if (view.mode3d) {
            step3d(now);
        } else {
            updateTiles();
            stepFollow(now);
            renderer.setTrains(view.trains);
            renderer.setMarkers(markers());
            renderer.draw(camera);
        }
    }
    requestAnimationFrame(frameLoop);
}

function step3d(now) {
    const api = view.mode3d.api;
    if (view.follow) {
        const train = view.trains.find(item => item.id === view.follow);
        if (train && train.cars.length > 0) {
            api.focus(train.cars[0].x, train.cars[0].z);
        }
    }
    api.setTrains(view.trains, view.selection?.kind === 'train' ? view.selection.id : null, now);
    api.render();
}

async function toggle3d() {
    if (view.mode3d) {
        leave3d();
        return;
    }
    let module;
    try {
        module = await import('./map/view3d.mjs');
    } catch (e) {
        toast(t('view3dUnavailable'), true);
        return;
    }
    const distance = Math.min(VIEW3D_MAX_DISTANCE, Math.max(VIEW3D_MIN_DISTANCE, camera.blocksPerPixel * mapCanvas.clientHeight * VIEW3D_START_FACTOR));
    view3dCanvas.style.display = 'block';
    mapCanvas.style.display = 'none';
    overlayCanvas.style.display = 'none';
    let api;
    try {
        api = module.createView3d(view3dCanvas, {
            onPickTrain: id => selectTrain(id),
            onPickStation: id => selectArea('station', id),
            onMove: () => schedule3dData()
        });
    } catch (e) {
        view3dCanvas.style.display = 'none';
        mapCanvas.style.display = '';
        overlayCanvas.style.display = '';
        toast(t('view3dUnavailable'), true);
        return;
    }
    view.mode3d = {api, timer: 0, streamBox: null};
    api.resize();
    api.setView(camera.centerX, camera.centerZ, distance);
    if (view.areas) {
        api.setAreas(view.areas);
    }
    view.view3dButton.textContent = t('view2d');
    view.view3dButton.classList.add('active');
    refresh3dData();
}

function leave3d() {
    const mode = view.mode3d;
    const target = mode.api.target();
    clearTimeout(mode.timer);
    mode.api.dispose();
    view.mode3d = null;
    view3dCanvas.style.display = 'none';
    mapCanvas.style.display = '';
    overlayCanvas.style.display = '';
    resize();
    camera.centerX = target.x;
    camera.centerZ = target.z;
    camera.blocksPerPixel = Math.min(MAX_BLOCKS_PER_PIXEL, Math.max(MIN_BLOCKS_PER_PIXEL, target.distance / VIEW3D_START_FACTOR / Math.max(1, mapCanvas.clientHeight)));
    view.zoomTarget = null;
    view.rails = [];
    view.view3dButton.textContent = t('view3d');
    view.view3dButton.classList.remove('active');
    scheduleRails();
}

function schedule3dData() {
    if (!view.mode3d) {
        return;
    }
    clearTimeout(view.mode3d.timer);
    view.mode3d.timer = setTimeout(refresh3dData, VIEW3D_DATA_DELAY_MS);
}

async function refresh3dData() {
    const mode = view.mode3d;
    if (!mode || !view.dimension) {
        return;
    }
    const {x, z, distance} = mode.api.target();
    const lod = lodForDistance(distance);
    const box = requestBox(viewBox(x, z, Math.max(600, distance * 2.2)), lod);
    mode.streamBox = box;
    refreshStream();
    const request = ++view.railRequest;
    try {
        const rails = await loadRails(view.dimension, box, lod);
        if (request === view.railRequest && view.mode3d === mode) {
            view.rails = rails;
            mode.api.setRails(rails, view.colorMode);
        }
    } catch (e) {
        setStatus(t('loadFailed'));
    }
}

function refreshStream() {
    if (!view.dimension || !view.info?.features?.trains) {
        return;
    }
    const box = view.mode3d?.streamBox ?? requestBox(paddedBox(viewportBox(camera, mapCanvas.clientWidth, mapCanvas.clientHeight), REQUEST_PADDING), 3);
    const key = `${view.dimension}|${box.join(',')}`;
    const current = view.pendingStream ?? view.stream;
    if (current && current.key === key) {
        return;
    }
    view.pendingStream?.stream.close();
    const pending = {key, state: createTrainState(), frames: 0, openedAt: performance.now(), stream: null};
    pending.stream = openTrainStream(view.dimension, box, {
        meta: meta => applyMeta(pending.state, meta),
        positions: frame => {
            applyPositions(pending.state, frame, performance.now());
            pending.frames++;
        }
    });
    if (!view.stream) {
        view.stream = {key, close: () => pending.stream.close()};
        view.trainState = pending.state;
        return;
    }
    view.pendingStream = pending;
}

function promoteStream(now) {
    const pending = view.pendingStream;
    if (!pending || !shouldSwapStream(pending, now)) {
        return;
    }
    view.stream?.close();
    view.stream = {key: pending.key, close: () => pending.stream.close()};
    view.trainState = pending.state;
    view.pendingStream = null;
}

function scheduleRails() {
    clearTimeout(view.railTimer);
    view.railTimer = setTimeout(refreshRails, RAIL_LOAD_DELAY_MS);
    scheduleHash();
}

async function refreshRails() {
    if (!view.dimension) {
        return;
    }
    if (view.mode3d) {
        await refresh3dData();
        return;
    }
    refreshStream();
    const request = ++view.railRequest;
    const lod = lodFor(camera);
    const box = requestBox(paddedBox(viewportBox(camera, mapCanvas.clientWidth, mapCanvas.clientHeight), REQUEST_PADDING), lod);
    try {
        const rails = await loadRails(view.dimension, box, lod);
        if (request === view.railRequest && rails !== view.rails) {
            view.rails = rails;
            renderer.setRails(rails);
        }
    } catch (e) {
        setStatus(t('loadFailed'));
    }
}

async function refreshAreas(fit) {
    try {
        const areas = await loadAreas(view.dimension);
        const signature = JSON.stringify(areas);
        if (!fit && signature === view.areasSignature) {
            return;
        }
        view.areasSignature = signature;
        view.areas = areas;
        renderer.setAreas(view.areas);
        view.mode3d?.api.setAreas(view.areas);
        if (fit) {
            fitToAreas();
        }
        buildFilterOptions();
        renderPanel();
    } catch (e) {
        setStatus(t('loadFailed'));
    }
}

function fitToAreas() {
    const areas = [...view.areas.stations, ...view.areas.depots];
    if (areas.length === 0) {
        return;
    }
    const minX = Math.min(...areas.map(area => area.minX));
    const minZ = Math.min(...areas.map(area => area.minZ));
    const maxX = Math.max(...areas.map(area => area.maxX));
    const maxZ = Math.max(...areas.map(area => area.maxZ));
    camera.centerX = (minX + maxX) / 2;
    camera.centerZ = (minZ + maxZ) / 2;
    const span = Math.max((maxX - minX) / mapCanvas.clientWidth, (maxZ - minZ) / mapCanvas.clientHeight) * 1.2;
    camera.blocksPerPixel = 1;
    zoomAt(camera, mapCanvas.clientWidth / 2, mapCanvas.clientHeight / 2, 1 / Math.max(span, 1 / 32), mapCanvas.clientWidth, mapCanvas.clientHeight);
}

function setStatus(text) {
    const status = panel.querySelector('.status');
    if (status) {
        status.textContent = text;
    }
}

function scheduleHash() {
    clearTimeout(view.hashTimer);
    view.hashTimer = setTimeout(() => {
        const state = {dim: view.dimension, x: camera.centerX, z: camera.centerZ, zoom: camera.blocksPerPixel, embed: view.embed};
        if (view.selection?.kind === 'train') {
            state.train = view.selection.id;
        } else if (view.selection?.kind === 'station') {
            state.station = view.selection.id;
        } else if (view.selection?.kind === 'depot') {
            state.depot = view.selection.id;
        }
        if (view.routeId) {
            state.route = view.routeId;
        }
        history.replaceState(null, '', formatHash(state) || location.pathname);
    }, HASH_DELAY_MS);
}

let unsubscribeThemeToggle = () => {};

function themeToggleButton() {
    unsubscribeThemeToggle();
    const icons = {auto: '\u25D0\uFE0E', light: '\u2600\uFE0E', dark: '\u263E\uFE0E'};
    const labels = {auto: 'themeAuto', light: 'themeLight', dark: 'themeDark'};
    const next = {auto: 'light', light: 'dark', dark: 'auto'};
    const node = button('', cycleTheme, 'icon theme-toggle');
    const sync = () => {
        const mode = currentPreference();
        node.textContent = icons[mode];
        const label = t('themeToggleTitle')
            .replace('%s', t(labels[mode]))
            .replace('%s', t(labels[next[mode]]));
        node.title = label;
        node.setAttribute('aria-label', label);
    };
    unsubscribeThemeToggle = onThemeChange(sync);
    sync();
    return node;
}

function buildControls() {
    panel.replaceChildren();
    const header = element('div', undefined, 'panel-header');
    const headerActions = element('div', undefined, 'panel-actions');
    headerActions.append(themeToggleButton(), button('☰', () => panel.classList.toggle('collapsed'), 'icon collapse'));
    header.append(element('h1', t('title')), headerActions);
    panel.append(header);
    view.account = element('div', undefined, 'account');
    panel.append(view.account);
    panel.append(element('div', '', 'status'));

    const searchBox = element('div', undefined, 'search');
    const results = element('ul', undefined, 'search-results');
    let searchTimer = 0;
    const searchInput = searchField({
        placeholder: t('searchPlaceholder'),
        ariaLabel: t('searchPlaceholder'),
        onInput: value => {
            clearTimeout(searchTimer);
            searchTimer = setTimeout(() => runSearch(value, results), SEARCH_DELAY_MS);
        },
        onKeydown: event => {
            if (event.key === 'Enter') {
                results.firstElementChild?.click();
            }
        },
    });
    searchBox.append(searchInput.el, results);
    panel.append(searchBox);

    const controls = element('div', undefined, 'controls');
    const dimensionSelect = selectField({
        options: (view.info.dimensions ?? []).map(dimension => ({value: dimension, label: dimension})),
        value: view.dimension,
        ariaLabel: t('dimension'),
        onChange: value => switchDimension(value, true),
    });
    controls.append(labelled(t('dimension'), dimensionSelect));

    const colorSelect = selectField({
        options: [['type', 'colorType'], ['route', 'colorRoute'], ['speed', 'colorSpeed']].map(([value, key]) => ({value, label: t(key)})),
        value: view.colorMode,
        ariaLabel: t('colorMode'),
        onChange: value => {
            view.colorMode = value;
            renderer.setColorMode(view.colorMode);
            view.mode3d?.api.setRails(view.rails, view.colorMode);
        },
    });
    controls.append(labelled(t('colorMode'), colorSelect));

    view.filterSelect = selectField({
        options: [],
        value: view.routeFilter,
        ariaLabel: t('trainFilter'),
        onChange: value => {
            view.routeFilter = value;
        },
    });
    controls.append(labelled(t('trainFilter'), view.filterSelect));

    if (view.info.features?.terrain) {
        controls.append(labelled(t('terrain'), toggle(view.terrain, value => {
            view.terrain = value;
        }, t('terrain'))));
    }
    if (view.info.features?.players) {
        controls.append(labelled(t('showPlayers'), toggle(view.showPlayers, value => {
            view.showPlayers = value;
            refreshPlayers();
        }, t('showPlayers'))));
    }
    panel.append(controls);

    const tools = element('div', undefined, 'toolbar');
    tools.append(button(t('share'), openShare), button(t('exportImage'), exportImage));
    view.measureButton = button(t('measure'), toggleMeasure);
    view.replayButton = button(t('replay'), toggleReplay);
    view.diagramButton = button(t('diagram'), () => {
        const route = view.areas?.routes.find(item => item.id === view.routeId);
        if (route) {
            openDiagram({t, dimension: view.dimension, route, areas: view.areas, displayName});
        } else {
            toast(t('diagramSelectRoute'), true);
        }
    });
    view.view3dButton = button(view.mode3d ? t('view2d') : t('view3d'), toggle3d);
    view.view3dButton.classList.toggle('active', Boolean(view.mode3d));
    tools.append(view.measureButton, view.replayButton, view.diagramButton, view.view3dButton);
    panel.append(tools);
    view.content = element('div');
    panel.append(view.content);
    renderAccount();
    buildFilterOptions();
}

function buildFilterOptions() {
    if (!view.filterSelect) {
        return;
    }
    const options = [{value: '', label: t('allRoutes')}];
    for (const route of view.areas?.routes.filter(item => !item.hidden) ?? []) {
        options.push({value: route.id, label: displayName(route.name)});
    }
    view.filterSelect.setOptions(options, view.routeFilter);
}

function renderAccount() {
    if (!view.account) {
        return;
    }
    view.account.replaceChildren();
    if (view.session.loggedIn) {
        const role = view.session.canDispatch ? t('roleDispatcher') : t('roleViewer');
        view.account.append(element('span', `${view.session.name} · ${role}`));
        if (view.session.canDispatch) {
            view.account.append(button(t('dispatchPanel'), () => dispatchConsole?.toggle(), 'console-button'));
        }
        view.account.append(button(t('logout'), doLogout, 'link'));
    } else {
        view.account.append(element('span', t('notLoggedIn'), 'muted'), button(t('login'), openLogin, 'link'));
    }
}

function openLogin() {
    const dialog = modal(t('login'));
    dialog.body.append(element('p', t('loginHelp')));
    const input = textField({placeholder: 'XXXX-XXXX', maxLength: 12, autocomplete: 'one-time-code', ariaLabel: t('login')});
    const message = element('p', '', 'error-text');
    const submit = async () => {
        const response = await login(input.value);
        if (response.ok) {
            dialog.close();
            if (view.gate) {
                location.reload();
                return;
            }
            await applySession(response.data);
            toast(t('loginSuccess'));
        } else {
            message.textContent = t(`result.${response.data.error ?? 'error'}`);
        }
    };
    input.input.addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            submit();
        }
    });
    dialog.body.append(input.el, button(t('login'), submit), message);
    input.focus();
}

async function doLogout() {
    await logout();
    await applySession({loggedIn: false, canDispatch: false});
}

async function applySession(session) {
    view.session = session;
    renderAccount();
    view.dispatch = null;
    view.dispatchOverrides = new Map();
    tripPlanner?.cancel();
    applyOverrides();
    if (!session.canDispatch) {
        dispatchConsole?.close();
    }
    if (session.canDispatch) {
        await refreshDispatch();
    }
    renderPanel();
}

async function refreshDispatch() {
    if (!view.session.canDispatch || !view.dimension) {
        return;
    }
    try {
        const response = await fetchDispatchState(view.dimension);
        if (!response.ok) {
            if (response.status === 401 || response.status === 403) {
                const session = await fetchSession();
                await applySession(session.data);
            }
            return;
        }
        const previous = view.dispatch;
        view.dispatch = response.data;
        const overrides = new Map();
        for (const rail of Object.keys(view.dispatch.sectionLimits)) {
            overrides.set(rail, SECTION_LIMIT_COLOR);
        }
        for (const rail of Object.keys(view.dispatch.blocked)) {
            overrides.set(rail, BLOCKED_COLOR);
        }
        view.dispatchOverrides = overrides;
        applyOverrides();
        dispatchConsole?.render();
        if (!previous || previous.version !== view.dispatch.version || previous.alerts.length !== view.dispatch.alerts.length
            || JSON.stringify(previous.alerts) !== JSON.stringify(view.dispatch.alerts)) {
            renderPanel();
        }
    } catch (e) {
        setStatus(t('loadFailed'));
    }
}

function applyOverrides() {
    const merged = new Map(view.dispatchOverrides ?? []);
    for (const rail of tripPlanner?.previewRails() ?? []) {
        merged.set(rail, PREVIEW_COLOR);
    }
    renderer?.setRailOverrides(merged);
}

async function refreshSwitches() {
    if (!view.dimension) {
        view.switches = [];
        return;
    }
    try {
        const response = await fetchSwitches(view.dimension);
        view.switches = response.ok && Array.isArray(response.data) ? response.data : [];
    } catch (e) {
        view.switches = [];
    }
}

function switchAt(x, z, radius) {
    let best = null;
    let bestDistance = radius;
    for (const junction of view.switches) {
        const distance = Math.hypot(junction.x + 0.5 - x, junction.z + 0.5 - z);
        if (distance <= bestDistance) {
            best = junction;
            bestDistance = distance;
        }
    }
    return best;
}

async function refreshPlayers() {
    if (!view.showPlayers || !view.dimension) {
        view.players = [];
        return;
    }
    try {
        const response = await fetchPlayers(view.dimension);
        view.players = response.ok ? response.data.players ?? [] : [];
    } catch (e) {
        view.players = [];
    }
}

async function runSearch(query, results) {
    results.replaceChildren();
    if (!query.trim()) {
        return;
    }
    const response = await search(view.dimension, query.trim());
    if (!response.ok) {
        return;
    }
    for (const hit of response.data.results ?? []) {
        const item = element('li');
        const swatch = element('span', undefined, 'swatch');
        swatch.style.background = cssColor(hit.color ?? 0);
        item.append(swatch, element('span', hit.kind === 'coordinate' ? hit.name : displayName(hit.name)), element('span', t(`kind.${hit.kind}`), 'muted'));
        item.addEventListener('click', () => {
            results.replaceChildren();
            if (hit.kind === 'route') {
                view.routeId = hit.id;
                renderer.setRoute(hit.id);
                renderPanel();
                scheduleHash();
                return;
            }
            if (Number.isFinite(hit.x)) {
                flyTo(hit.x, hit.z);
            }
            if (hit.kind === 'train') {
                selectTrain(hit.id);
            } else if (hit.kind === 'station' || hit.kind === 'depot') {
                selectArea(hit.kind, hit.id);
            }
        });
        results.append(item);
    }
    if (results.children.length === 0) {
        results.append(element('li', t('noResults'), 'muted'));
    }
}

function flyTo(x, z, blocksPerPixel) {
    view.follow = null;
    if (view.mode3d) {
        view.mode3d.api.focus(x, z);
        schedule3dData();
        return;
    }
    centerOn(camera, x, z);
    if (blocksPerPixel) {
        camera.blocksPerPixel = blocksPerPixel;
    } else if (camera.blocksPerPixel > 1) {
        camera.blocksPerPixel = 0.5;
    }
    view.zoomTarget = null;
    scheduleRails();
}

function renderPanel() {
    if (!view.content) {
        return;
    }
    view.content.replaceChildren();
    const detail = buildDetail();
    if (detail) {
        view.content.append(detail);
    }
    if (view.areas) {
        view.content.append(element('h2', t('routes')));
        const list = element('ul', undefined, 'routes');
        for (const route of view.areas.routes.filter(item => !item.hidden)) {
            const item = element('li');
            const swatch = element('span', undefined, 'swatch');
            swatch.style.background = cssColor(route.color);
            item.append(swatch, element('span', displayName(route.name)));
            item.classList.toggle('active', route.id === view.routeId);
            item.addEventListener('click', () => {
                view.routeId = view.routeId === route.id ? null : route.id;
                renderer.setRoute(view.routeId);
                renderPanel();
                scheduleHash();
            });
            list.append(item);
        }
        view.content.append(list);
    }
}

function buildDetail() {
    const selection = view.selection;
    if (!selection) {
        return null;
    }
    if (selection.kind === 'train') {
        const train = view.trains.find(item => item.id === selection.id) ?? selection.last;
        if (!train) {
            return detailRows(t('train'), [[t('status'), t('outOfView')]]);
        }
        selection.last = train;
        const status = decodeStatus(train.status);
        const rows = [
            [t('destination'), train.dest ? displayName(train.dest) : t('noRoute')],
            [t('nextStation'), train.next ? displayName(train.next) : '-'],
            [t('trainSpeed'), `${train.speed.toFixed(1)} km/h`],
            [t('status'), t(statusKey(status, train.speed))],
            [t('carCount'), train.cars.length]
        ];
        if (Number.isFinite(train.limit)) {
            rows.push([t('tempLimit'), `${train.limit} km/h`]);
        }
        if (status.skip) {
            rows.push([t('skipPending'), t('yes')]);
        }
        if (status.custom) {
            rows.push([t('customTrip'), t('yes')]);
        }
        const yieldInfo = view.dispatch?.yielding?.find(item => item.vehicle === train.id);
        if (yieldInfo) {
            const other = view.dispatch.trains?.find(item => item.id === yieldInfo.for);
            rows.push([t('yielding'), `${t('waitingFor')} ${other?.name ? displayName(other.name) : yieldInfo.for}`]);
        }
        const box = detailRows(train.name ? displayName(train.name) : status.custom ? t('customTrip') : t('train'), rows);
        box.append(button(view.follow === train.id ? t('unfollow') : t('follow'), () => {
            view.follow = view.follow === train.id ? null : train.id;
            renderPanel();
        }));
        if (view.session.canDispatch && !view.replay) {
            box.append(dispatcher.trainActions(train));
        }
        return box;
    }
    if (selection.kind === 'rail') {
        const data = view.rails.find(item => item.id === selection.id) ?? selection.last;
        if (!data) {
            return null;
        }
        selection.last = data;
        const rows = [
            [t('type'), data.type],
            [t('speed'), `${data.speed} km/h`],
            [t('oneWay'), data.oneWay ? t('yes') : t('no')],
            [t('length'), `${polylineLength(data.p).toFixed(1)} m`]
        ];
        if (view.dispatch?.sectionLimits?.[data.id]) {
            rows.push([t('sectionLimit'), `${view.dispatch.sectionLimits[data.id]} km/h`]);
        }
        if (view.dispatch?.blocked && data.id in view.dispatch.blocked) {
            rows.push([t('blockedSection'), t('yes')]);
        }
        const box = detailRows(t('rail'), rows);
        if (view.session.canDispatch) {
            box.append(dispatcher.railActions(data, view.dispatch));
        }
        return box;
    }
    const list = selection.kind === 'station' ? view.areas?.stations : view.areas?.depots;
    const area = list?.find(item => item.id === selection.id);
    if (!area) {
        return null;
    }
    if (selection.kind === 'station') {
        const routes = view.areas.routes.filter(route => !route.hidden && route.platformIds.some(id => view.areas.platforms.some(platform => platform.id === id && platform.areaId === area.id)));
        return detailRows(displayName(area.name), [
            [t('kind'), t('station')],
            [t('routesHere'), routes.map(route => displayName(route.name)).join('、') || '-'],
            [t('bounds'), `${area.minX}, ${area.minZ} → ${area.maxX}, ${area.maxZ}`]
        ]);
    }
    const trainCount = view.dispatch?.trains?.filter(train => train.depot === area.id).length;
    const generation = view.dispatch?.depots?.find(depot => depot.id === area.id);
    const box = detailRows(displayName(area.name), [
        [t('kind'), t('depot')],
        [t('sidingCount'), view.areas.sidings.filter(siding => siding.areaId === area.id).length],
        ...(trainCount === undefined ? [] : [[t('trainCount'), trainCount]]),
        ...(generation ? [[t('generation'), `${t(`generation.${generation.status}`)}${generation.generatedAt > 0 ? ' · ' + new Date(generation.generatedAt).toLocaleString() : ''}`]] : []),
        [t('bounds'), `${area.minX}, ${area.minZ} → ${area.maxX}, ${area.maxZ}`]
    ]);
    if (view.session.canDispatch) {
        box.append(dispatcher.depotActions({id: area.id, name: displayName(area.name)}));
        box.append(tripPlanner.panel(area));
    }
    return box;
}

function selectTrain(id) {
    view.selection = {kind: 'train', id};
    renderer.setSelection({id});
    renderPanel();
    scheduleHash();
}

function selectArea(kind, id) {
    view.selection = {kind, id};
    renderer.setSelection({id});
    renderPanel();
    scheduleHash();
}

function locate(target) {
    if (target.train) {
        const row = view.dispatch?.trains?.find(train => train.id === target.train);
        if (row && Number.isFinite(row.x)) {
            flyTo(row.x, row.z);
        }
        selectTrain(target.train);
    } else if (target.rail) {
        const rail = view.rails.find(item => item.id === target.rail);
        if (rail) {
            flyTo(rail.p[0], rail.p[2]);
        }
        view.selection = {kind: 'rail', id: target.rail};
        renderer.setSelection({id: target.rail});
        renderPanel();
    }
}

function select(sx, sy) {
    const [x, z] = screenToWorld(camera, sx, sy, mapCanvas.clientWidth, mapCanvas.clientHeight);
    if (tripPlanner?.picking() && tripPlanner.pick(x, z, HIT_PIXELS * 2 * camera.blocksPerPixel)) {
        return;
    }
    if (view.measure) {
        view.measure.points.push([x, z]);
        setStatus(`${t('measure')}: ${pathLength(view.measure.points).toFixed(1)} m`);
        return;
    }
    if (view.session.canDispatch && dispatcher) {
        const junction = switchAt(x, z, HIT_PIXELS * camera.blocksPerPixel);
        if (junction) {
            dispatcher.run('throw_switch', `${junction.x},${junction.y},${junction.z}`).then(() => refreshSwitches());
            return;
        }
    }
    const train = trainAt(view.trains, x, z, HIT_PIXELS * camera.blocksPerPixel);
    if (train) {
        selectTrain(train.id);
        return;
    }
    const rail = nearestRail(view.rails, x, z, HIT_PIXELS * camera.blocksPerPixel);
    if (rail) {
        view.selection = {kind: 'rail', id: rail.id};
        renderer.setSelection({id: rail.id});
        renderPanel();
        return;
    }
    const station = view.areas?.stations.find(area => pointInArea(area, x, z));
    const depot = station ? null : view.areas?.depots.find(area => pointInArea(area, x, z));
    if (station) {
        selectArea('station', station.id);
    } else if (depot) {
        selectArea('depot', depot.id);
    } else {
        view.selection = null;
        renderer.setSelection(null);
        renderPanel();
        scheduleHash();
    }
}

function toggleMeasure() {
    view.measure = view.measure ? null : {points: []};
    view.measureButton.classList.toggle('active', Boolean(view.measure));
    setStatus(view.measure ? t('measureHelp') : '');
}

async function toggleReplay() {
    if (view.replay) {
        stopReplay();
        return;
    }
    const box = requestBox(paddedBox(viewportBox(camera, mapCanvas.clientWidth, mapCanvas.clientHeight), REQUEST_PADDING), 3);
    const response = await fetchHistory(view.dimension, {box});
    if (!response.ok || (response.data.frames ?? []).length < 2) {
        toast(t('replayEmpty'), true);
        return;
    }
    const state = createReplayState(response.data);
    view.replay = {state, time: state.start, playing: true, speed: 8, lastTick: 0};
    view.replayButton.classList.add('active');
    showReplayBar();
    renderPanel();
}

function stopReplay() {
    view.replay = null;
    view.replayButton?.classList.remove('active');
    document.getElementById('replay')?.remove();
    renderPanel();
}

function showReplayBar() {
    document.getElementById('replay')?.remove();
    const bar = element('div');
    bar.id = 'replay';
    const play = button('⏸', () => {
        const replay = view.replay;
        if (replay.time >= replay.state.end) {
            replay.time = replay.state.start;
        }
        replay.playing = !replay.playing;
    }, 'icon');
    const sliderControl = slider({
        min: 0,
        max: 1000,
        step: 1,
        value: 0,
        ariaLabel: t('replay'),
        onInput: value => {
            const replay = view.replay;
            if (replay) {
                replay.time = replay.state.start + (replay.state.end - replay.state.start) * Number(value) / 1000;
            }
        },
    });
    const speed = selectField({
        options: [1, 4, 8, 16, 32].map(value => ({value: String(value), label: `×${value}`})),
        value: String(view.replay.speed),
        ariaLabel: t('replay'),
        onChange: value => {
            view.replay.speed = Number(value);
        },
    });
    const clock = element('span', '', 'clock');
    bar.append(element('strong', t('replay')), play, sliderControl.el, clock, speed.el, button(t('exitReplay'), stopReplay));
    document.body.append(bar);
    view.replayBar = {play, slider: sliderControl, clock};
}

function updateReplayBar() {
    const replay = view.replay;
    const bar = view.replayBar;
    if (!replay || !bar) {
        return;
    }
    bar.play.textContent = replay.playing ? '⏸' : '▶';
    const span = Math.max(1, replay.state.end - replay.state.start);
    if (document.activeElement !== bar.slider.el) {
        bar.slider.value = String(Math.round((replay.time - replay.state.start) / span * 1000));
    }
    bar.clock.textContent = formatClock(replay.time);
}

function openShare() {
    scheduleHash();
    clearTimeout(view.hashTimer);
    const state = {dim: view.dimension, x: camera.centerX, z: camera.centerZ, zoom: camera.blocksPerPixel};
    if (view.selection?.kind === 'train') {
        state.train = view.selection.id;
    }
    const base = `${location.origin}${location.pathname}`;
    const link = base + formatHash(state);
    const embed = base + formatHash({...state, embed: true});
    const dialog = modal(t('share'));
    const field = (label, value) => {
        const input = textField({value, readOnly: true, ariaLabel: label});
        const copy = button(t('copy'), async () => {
            try {
                await navigator.clipboard.writeText(value);
                toast(t('copied'));
            } catch (e) {
                input.select();
            }
        });
        const row = element('div', undefined, 'share-row');
        row.append(element('span', label), input.el, copy);
        dialog.body.append(row);
    };
    field(t('shareLink'), link);
    field(t('embedCode'), `<iframe src="${embed}" width="800" height="500" style="border:0"></iframe>`);
}

function exportImage() {
    const canvas = renderer.exportImage(camera);
    canvas.toBlob(blob => {
        if (!blob) {
            toast(t('exportFailed'), true);
            return;
        }
        const link = element('a');
        link.href = URL.createObjectURL(blob);
        link.download = `rte-map-${Math.round(camera.centerX)}_${Math.round(camera.centerZ)}.png`;
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 5000);
    }, 'image/png');
}

async function switchDimension(dimension, fit) {
    view.dimension = dimension;
    view.selection = null;
    view.routeId = null;
    view.routeFilter = '';
    view.follow = null;
    view.rails = [];
    view.dispatch = null;
    view.dispatchOverrides = new Map();
    view.players = [];
    tripPlanner?.cancel();
    if (view.replay) {
        stopReplay();
    }
    renderer.setRails([]);
    renderer.setSelection(null);
    renderer.setRoute(null);
    renderer.setRailOverrides(new Map());
    view.stream?.close();
    view.stream = null;
    view.pendingStream?.stream.close();
    view.pendingStream = null;
    view.trainState = createTrainState();
    view.mode3d?.api.reset();
    await refreshAreas(fit);
    refreshDispatch();
    scheduleRails();
}

function bindInput() {
    const pointers = new Map();
    let drag = null;
    let pinch = null;
    mapCanvas.addEventListener('pointerdown', event => {
        mapCanvas.setPointerCapture?.(event.pointerId);
        pointers.set(event.pointerId, {x: event.offsetX, y: event.offsetY});
        if (pointers.size === 1) {
            drag = {x: event.clientX, y: event.clientY, startX: event.clientX, startY: event.clientY};
        } else if (pointers.size === 2) {
            drag = null;
            pinch = pinchState(pointers);
        }
    });
    mapCanvas.addEventListener('pointermove', event => {
        if (!pointers.has(event.pointerId)) {
            return;
        }
        pointers.set(event.pointerId, {x: event.offsetX, y: event.offsetY});
        if (pinch && pointers.size === 2) {
            const next = pinchState(pointers);
            view.zoomTarget = null;
            zoomAt(camera, next.x, next.y, pinchFactor(pinch.distance, next.distance), mapCanvas.clientWidth, mapCanvas.clientHeight);
            panBy(camera, next.x - pinch.x, next.y - pinch.y);
            pinch = next;
            view.follow = null;
            scheduleRails();
            return;
        }
        if (!drag) {
            return;
        }
        if (Math.hypot(event.clientX - drag.startX, event.clientY - drag.startY) >= CLICK_PIXELS) {
            view.follow = null;
        }
        panBy(camera, event.clientX - drag.x, event.clientY - drag.y);
        drag.x = event.clientX;
        drag.y = event.clientY;
        scheduleRails();
    });
    const release = event => {
        if (drag && pointers.size === 1 && event.type === 'pointerup' && Math.hypot(event.clientX - drag.startX, event.clientY - drag.startY) < CLICK_PIXELS) {
            select(event.offsetX, event.offsetY);
        }
        pointers.delete(event.pointerId);
        if (pointers.size < 2) {
            pinch = null;
        }
        drag = null;
    };
    mapCanvas.addEventListener('pointerup', release);
    mapCanvas.addEventListener('pointercancel', release);
    mapCanvas.addEventListener('wheel', event => {
        event.preventDefault();
        const base = view.zoomTarget ? view.zoomTarget.blocksPerPixel : camera.blocksPerPixel;
        const blocksPerPixel = Math.min(MAX_BLOCKS_PER_PIXEL, Math.max(MIN_BLOCKS_PER_PIXEL, base * Math.exp(event.deltaY * 0.0015)));
        const anchor = view.follow ? {sx: mapCanvas.clientWidth / 2, sy: mapCanvas.clientHeight / 2} : {sx: event.offsetX, sy: event.offsetY};
        view.zoomTarget = {blocksPerPixel, ...anchor};
        scheduleRails();
    }, {passive: false});
    window.addEventListener('keydown', event => {
        if (event.key === 'Escape') {
            if (view.measure) {
                toggleMeasure();
            }
            tripPlanner?.stopPicking();
            document.querySelector('.modal-backdrop')?.remove();
        }
    });
    window.addEventListener('resize', () => {
        resize();
        view.mode3d?.api.resize();
        scheduleRails();
    });
}

function pinchState(pointers) {
    const [a, b] = [...pointers.values()];
    return {x: (a.x + b.x) / 2, y: (a.y + b.y) / 2, distance: Math.hypot(a.x - b.x, a.y - b.y)};
}

function applyInitialHash(hash) {
    if (Number.isFinite(hash.x) && Number.isFinite(hash.z)) {
        camera.centerX = hash.x;
        camera.centerZ = hash.z;
        if (Number.isFinite(hash.zoom)) {
            camera.blocksPerPixel = Math.min(MAX_BLOCKS_PER_PIXEL, Math.max(MIN_BLOCKS_PER_PIXEL, hash.zoom));
        }
    }
    if (hash.route) {
        view.routeId = hash.route;
        renderer.setRoute(hash.route);
    }
    if (hash.train) {
        selectTrain(hash.train);
        view.follow = hash.embed ? hash.train : null;
    } else if (hash.station) {
        selectArea('station', hash.station);
    } else if (hash.depot) {
        selectArea('depot', hash.depot);
    }
}

async function start() {
    view.strings = await loadStrings();
    document.title = t('title');
    const hash = parseHash(location.hash);
    view.embed = Boolean(hash.embed);
    document.body.classList.toggle('embed', view.embed);
    try {
        renderer = createRenderer(mapCanvas, overlayCanvas);
    } catch (e) {
        panel.replaceChildren(element('h1', t('title')), element('p', t('webglUnavailable')));
        return;
    }
    onThemeChange(() => {
        renderer.setColorMode(view.colorMode);
        view.mode3d?.api.setTheme();
    });
    dispatcher = createDispatcher({t, dimension: () => view.dimension, onDone: () => refreshDispatch()});
    dispatchConsole = createConsole({
        t, state: () => view.dispatch, areas: () => view.areas, locate,
        run: (action, target, value, label) => dispatcher.run(action, target, value, label),
        locateDepot: depot => {
            flyTo((depot.minX + depot.maxX) / 2, (depot.minZ + depot.maxZ) / 2);
            selectArea('depot', depot.id);
        }
    });
    tripPlanner = createTripPlanner({
        t, areas: () => view.areas, dimension: () => view.dimension, dispatch: () => view.dispatch,
        changed: () => {
            applyOverrides();
            renderPanel();
        },
        launched: vehicle => {
            selectTrain(vehicle);
            refreshDispatch();
        }
    });
    try {
        view.info = await loadInfo();
    } catch (e) {
        panel.replaceChildren(element('h1', t('title')), element('p', t('loadFailed')));
        return;
    }
    try {
        view.session = (await fetchSession()).data;
    } catch (e) {
        view.session = {loggedIn: false, canDispatch: false};
    }
    if (view.info.dimensions.length === 0) {
        panel.replaceChildren(element('h1', t('title')), element('p', t('noData')));
        return;
    }
    if (view.info.requireLogin && !view.session.loggedIn) {
        buildLoginGate();
        return;
    }
    view.dimension = view.info.dimensions.includes(hash.dim) ? hash.dim
        : view.info.dimensions.includes('minecraft:overworld') ? 'minecraft:overworld' : view.info.dimensions[0];
    buildControls();
    resize();
    bindInput();
    requestAnimationFrame(frameLoop);
    const hasPosition = Number.isFinite(hash.x) && Number.isFinite(hash.z);
    await refreshAreas(!hasPosition);
    applyInitialHash(hash);
    refreshDispatch();
    scheduleRails();
    setInterval(() => refreshAreas(false), AREA_REFRESH_MS);
    setInterval(refreshRails, RAIL_REFRESH_MS);
    setInterval(refreshDispatch, DISPATCH_REFRESH_MS);
    setInterval(refreshPlayers, PLAYER_REFRESH_MS);
    setInterval(refreshSwitches, SWITCH_REFRESH_MS);
    refreshSwitches();
    setInterval(() => {
        if (view.selection?.kind === 'train' && !document.querySelector('#panel input:focus') && !panel.matches(':hover')) {
            renderPanel();
        }
    }, 1000);
}

function buildLoginGate() {
    const header = element('div', undefined, 'panel-header');
    header.append(element('h1', t('title')), themeToggleButton());
    panel.replaceChildren(header, element('p', t('loginRequired')), button(t('login'), openLogin));
    view.gate = true;
}

start();
