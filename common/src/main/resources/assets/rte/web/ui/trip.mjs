import {element, button, labelled, toast} from './dom.mjs';
import {sendDispatch} from '../map/api.mjs';
import {displayName} from '../map/renderer.mjs';
import {nearestRail} from '../map/hit.mjs';

export const PREVIEW_COLOR = '#00E5FF';

export function createTripPlanner(ctx) {
    const t = ctx.t;
    let trip = null;

    function stationLabel(platform) {
        const station = ctx.areas()?.stations.find(item => item.id === platform.areaId);
        const stationName = station ? displayName(station.name) : '';
        return `${stationName}${platform.name ? ' · ' + platform.name : ''}`.trim() || platform.id;
    }

    function sidingStatus(id) {
        for (const depot of ctx.dispatch()?.depots ?? []) {
            const status = depot.sidings?.find(siding => siding.id === id);
            if (status) {
                return status;
            }
        }
        return null;
    }

    function idleSiding(depot) {
        const sidings = ctx.areas().sidings.filter(siding => siding.areaId === depot.id);
        const idle = sidings.find(siding => {
            const status = sidingStatus(siding.id);
            return status && status.available && status.onRoute === 0;
        });
        return (idle ?? sidings[0])?.id ?? '';
    }

    function start(depot) {
        const sidingId = idleSiding(depot);
        const status = sidingStatus(sidingId);
        const busy = status && status.onRoute > 0;
        trip = {depotId: depot.id, sidingId, stops: [], label: '', picking: true, preview: null, mode: busy ? 'platform' : 'siding'};
        ctx.changed();
    }

    function cancel() {
        trip = null;
        ctx.changed();
    }

    function active() {
        return trip;
    }

    function picking() {
        return Boolean(trip?.picking);
    }

    function pick(x, z, tolerance) {
        if (!trip?.picking) {
            return false;
        }
        const platforms = ctx.areas()?.platforms ?? [];
        const hit = nearestRail(platforms.map(platform => ({id: platform.id, p: platform.points})), x, z, tolerance);
        if (!hit) {
            toast(t('pickMiss'), true);
            return true;
        }
        if (trip.stops[trip.stops.length - 1] !== hit.id) {
            trip.stops.push(hit.id);
            trip.preview = null;
            ctx.changed();
        }
        return true;
    }

    function markers() {
        if (!trip) {
            return [];
        }
        const platforms = new Map((ctx.areas()?.platforms ?? []).map(platform => [platform.id, platform]));
        return trip.stops.map((id, index) => {
            const platform = platforms.get(id);
            if (!platform) {
                return null;
            }
            const points = platform.points;
            const middle = Math.floor(points.length / 6) * 3;
            return {kind: 'dot', x: points[middle], z: points[middle + 2], text: `${index + 1}`, color: PREVIEW_COLOR};
        }).filter(Boolean);
    }

    function previewRails() {
        return trip?.preview?.rails ?? [];
    }

    function body() {
        return {action: '', dimension: ctx.dimension(), target: trip.sidingId, stops: trip.stops, label: trip.label, mode: trip.mode};
    }

    function legText(leg) {
        if (!Number.isInteger(leg) || leg < 0) {
            return '';
        }
        if (leg === 0) {
            return trip.mode === 'platform' ? `（${t('legFirstStop')}）` : `（${t('legFromSiding')}）`;
        }
        if (leg >= trip.stops.length) {
            return trip.mode === 'platform' ? `（${t('legAfterLast')}）` : `（${t('legToSiding')}）`;
        }
        return `（${t('legBetween').replace('%1', leg).replace('%2', leg + 1)}）`;
    }

    async function preview() {
        if (trip.stops.length < (trip.mode === 'platform' ? 2 : 1)) {
            toast(t(trip.mode === 'platform' ? 'tripNeedTwoStops' : 'tripNoStops'), true);
            return;
        }
        const response = await sendDispatch({...body(), action: 'plan_trip'});
        if (response.ok && response.data.success) {
            trip.preview = {rails: response.data.data.rails, length: response.data.data.length};
            toast(`${t('tripLength')} ${trip.preview.length} m`);
        } else {
            trip.preview = null;
            const result = response.data.result ?? response.data.error ?? 'error';
            toast(`${t('action.plan_trip')}：${t(`result.${result}`)}${legText(response.data.data?.leg)}`, true);
        }
        ctx.changed();
    }

    async function launch() {
        if (trip.stops.length < (trip.mode === 'platform' ? 2 : 1)) {
            toast(t(trip.mode === 'platform' ? 'tripNeedTwoStops' : 'tripNoStops'), true);
            return;
        }
        if (!window.confirm(t('confirmAction').replace('%s', `${t('action.custom_trip')} · ${trip.stops.length} ${t('tripStopsUnit')}`))) {
            return;
        }
        const response = await sendDispatch({...body(), action: 'custom_trip', confirm: true});
        if (response.ok && response.data.success) {
            toast(`${t('action.custom_trip')}：${t('result.ok')}`);
            const vehicle = response.data.data?.vehicle;
            trip = null;
            ctx.changed();
            if (vehicle) {
                ctx.launched(vehicle);
            }
        } else {
            const result = response.data.result ?? response.data.error ?? 'error';
            toast(`${t('action.custom_trip')}：${t(`result.${result}`)}${legText(response.data.data?.leg)}`, true);
        }
    }

    function panel(depot) {
        const box = element('div', undefined, 'actions trip');
        box.append(element('h3', t('tripPlanner')));
        if (!trip || trip.depotId !== depot.id) {
            box.append(element('p', t('tripHelp'), 'muted'), button(t('tripStart'), () => start(depot)));
            return box;
        }
        const modeSelect = element('select');
        for (const [value, key] of [['siding', 'modeSiding'], ['platform', 'modePlatform']]) {
            const option = element('option', t(key));
            option.value = value;
            option.selected = trip.mode === value;
            modeSelect.append(option);
        }
        modeSelect.addEventListener('change', () => {
            trip.mode = modeSelect.value;
            trip.preview = null;
            ctx.changed();
        });
        const sidingSelect = element('select');
        for (const siding of ctx.areas().sidings.filter(item => item.areaId === depot.id)) {
            const status = sidingStatus(siding.id);
            const state = !status ? '' : !status.available ? ` · ${t('sidingNoTrain')}` : status.onRoute > 0 ? ` · ${t('sidingOut').replace('%s', status.onRoute)}` : ` · ${t('sidingIdle')}`;
            const option = element('option', `${siding.name ? `${t('siding')} ${siding.name}` : siding.id}${state}`);
            option.value = siding.id;
            option.selected = siding.id === trip.sidingId;
            sidingSelect.append(option);
        }
        sidingSelect.addEventListener('change', () => {
            trip.sidingId = sidingSelect.value;
            trip.preview = null;
            ctx.changed();
        });
        const controls = element('div', undefined, 'controls');
        controls.append(labelled(t('tripMode'), modeSelect));
        controls.append(labelled(trip.mode === 'platform' ? t('tripTrainType') : t('siding'), sidingSelect));
        const labelInput = element('input');
        labelInput.placeholder = t('optional');
        labelInput.maxLength = 40;
        labelInput.value = trip.label;
        labelInput.addEventListener('input', () => {
            trip.label = labelInput.value;
        });
        controls.append(labelled(t('tripLabel'), labelInput));
        box.append(controls);

        const platforms = new Map((ctx.areas()?.platforms ?? []).map(platform => [platform.id, platform]));
        const list = element('ol', undefined, 'trip-stops');
        trip.stops.forEach((id, index) => {
            const item = element('li');
            const platform = platforms.get(id);
            item.append(element('span', platform ? stationLabel(platform) : id), button('×', () => {
                trip.stops.splice(index, 1);
                trip.preview = null;
                ctx.changed();
            }, 'icon'));
            list.append(item);
        });
        box.append(element('div', `${t('tripStops')}（${t(trip.mode === 'platform' ? 'tripPlatformNote' : 'tripReturn')}）`, 'muted'));
        const selected = sidingStatus(trip.sidingId);
        if (trip.mode === 'siding' && selected && selected.onRoute > 0) {
            box.append(element('p', t('tripSidingBusyHint'), 'warning-text'));
        }
        if (trip.stops.length === 0) {
            box.append(element('p', t('pickHelp'), 'muted'));
        }
        box.append(list);
        if (trip.preview) {
            box.append(element('p', `${t('tripLength')} ${trip.preview.length} m`, 'muted'));
        }
        const grid = element('div', undefined, 'button-grid');
        const pickButton = button(trip.picking ? t('stopPicking') : t('pickStops'), () => {
            trip.picking = !trip.picking;
            ctx.changed();
        });
        pickButton.classList.toggle('active', trip.picking);
        grid.append(pickButton, button(t('action.plan_trip'), preview), button(t('action.custom_trip'), launch, 'danger'), button(t('cancel'), cancel));
        box.append(grid);
        return box;
    }

    return {panel, pick, markers, previewRails, picking, active, cancel, stopPicking: () => {
        if (trip) {
            trip.picking = false;
            ctx.changed();
        }
    }};
}
