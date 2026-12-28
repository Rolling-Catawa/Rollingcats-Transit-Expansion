import {element, button, numberInput, toast, confirmDialog} from './dom.mjs';
import {sendDispatch} from '../map/api.mjs';
import {decodeStatus} from '../map/status.mjs';
import {displayName} from '../map/renderer.mjs';

export const DANGEROUS = new Set(['stop', 'return_depot', 'depot_deploy', 'depot_clear', 'block', 'set_time']);

export function createDispatcher(ctx) {
    const t = ctx.t;
    const actionName = action => t(`action.${action}`);

    async function run(action, target, value, label) {
        if (ctx.disabled?.()) {
            return false;
        }
        const body = {action, dimension: ctx.dimension()};
        if (target !== undefined) {
            body.target = target;
        }
        if (value !== undefined) {
            const number = Number(value);
            if (!Number.isFinite(number)) {
                toast(`${actionName(action)}：${t('result.bad_value')}`, true);
                return false;
            }
            body.value = number;
        }
        if (DANGEROUS.has(action)) {
            const confirmLabel = t('confirmVerb').replace('%s', actionName(action));
            if (!(await confirmDialog(t('confirmAction').replace('%s', `${actionName(action)} ${label ?? ''}`.trim()), {confirmLabel, cancelLabel: t('cancel')}))) {
                return false;
            }
            body.confirm = true;
        }
        try {
            const response = await sendDispatch(body);
            const result = response.data.result ?? response.data.error ?? String(response.status);
            if (response.ok && response.data.success) {
                toast(`${actionName(action)}：${t('result.ok')}`);
            } else if (response.status === 202) {
                toast(`${actionName(action)}：${t('result.pending')}`);
            } else {
                toast(`${actionName(action)}：${t(`result.${result}`)}`, true);
            }
            return response.ok;
        } catch (e) {
            toast(`${actionName(action)}：${t('result.error')}`, true);
            return false;
        } finally {
            ctx.onDone();
        }
    }

    function actionButton(action, target, label, value) {
        return button(actionName(action), () => run(action, target, value, label), DANGEROUS.has(action) ? 'danger' : '');
    }

    function valueRow(action, target, label, initial, min, max, unit) {
        const row = element('div', undefined, 'value-row');
        const input = numberInput(initial, min, max, 1, {decrease: t('decrease'), increase: t('increase')});
        row.append(input.el, element('span', unit, 'unit'), button(actionName(action), () => run(action, target, input.value, label), DANGEROUS.has(action) ? 'danger' : ''));
        return row;
    }

    function trainActions(train) {
        const status = decodeStatus(train.status);
        const box = element('div', undefined, 'actions');
        const label = train.name ? displayName(train.name) : train.id;
        box.append(element('h3', t('dispatchActions')));
        const grid = element('div', undefined, 'button-grid');
        grid.append(status.held ? actionButton('release', train.id, label) : actionButton('hold', train.id, label));
        grid.append(status.skip ? actionButton('cancel_skip', train.id, label) : actionButton('skip', train.id, label));
        grid.append(status.stopped ? actionButton('resume', train.id, label) : actionButton('stop', train.id, label));
        if (status.limited) {
            grid.append(actionButton('clear_speed_limit', train.id, label));
        }
        grid.append(actionButton('return_depot', train.id, label));
        box.append(grid);
        box.append(valueRow('speed_limit', train.id, label, train.limit ?? 40, 5, 400, 'km/h'));
        box.append(valueRow('delay', train.id, label, 60, 5, 3600, t('seconds')));
        return box;
    }

    function depotActions(depot) {
        const box = element('div', undefined, 'actions');
        box.append(element('h3', t('dispatchActions')));
        const grid = element('div', undefined, 'button-grid');
        grid.append(
            actionButton('depot_generate', depot.id, depot.name),
            button(actionName('depot_deploy'), () => run('depot_deploy', depot.id, undefined, depot.name), 'primary'),
            actionButton('depot_clear', depot.id, depot.name)
        );
        box.append(grid);
        return box;
    }

    function railActions(rail, state) {
        const box = element('div', undefined, 'actions');
        box.append(element('h3', t('dispatchActions')));
        const grid = element('div', undefined, 'button-grid');
        const blocked = state?.blocked && rail.id in state.blocked;
        const limited = state?.sectionLimits && rail.id in state.sectionLimits;
        grid.append(blocked ? actionButton('unblock', rail.id) : actionButton('block', rail.id));
        if (limited) {
            grid.append(actionButton('clear_section_limit', rail.id));
        }
        box.append(grid);
        box.append(valueRow('section_limit', rail.id, '', limited ? state.sectionLimits[rail.id] : Math.min(rail.speed || 40, 40), 5, 400, 'km/h'));
        return box;
    }

    return {run, trainActions, depotActions, railActions};
}
