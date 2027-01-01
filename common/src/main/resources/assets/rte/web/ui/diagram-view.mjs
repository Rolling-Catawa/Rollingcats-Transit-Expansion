import {element, modal, formatClock} from './dom.mjs';
import {fetchHistory} from '../map/api.mjs';
import {routeStops, buildSeries, timeTickCount, truncateLabel} from '../map/diagram.mjs';
import {cssColor} from '../map/style.mjs';
import {displayName} from '../map/renderer.mjs';
import {onThemeChange, themePalette, UI_FONT_FAMILY} from '../theme.mjs';

const REFRESH_MS = 5000;
const PADDING = {right: 24, top: 16, bottom: 32};

export function openDiagram({t, dimension, route, areas, displayName: labelName}) {
    let timer = 0;
    let last = null;
    let unsubscribe = () => {};
    const dialog = modal(`${t('diagram')} · ${displayName(route.name)}`, () => {
        clearInterval(timer);
        unsubscribe();
    }, t('close'));
    const stops = routeStops(route, areas.platforms);
    if (stops.length < 2) {
        dialog.body.append(element('p', t('diagramNoStops'), 'muted'));
        return;
    }
    const stations = new Map(areas.stations.map(station => [station.id, station]));
    const legend = element('div', undefined, 'diagram-legend');
    const canvas = element('canvas', undefined, 'diagram');
    const note = element('p', t('diagramNote'), 'muted');
    dialog.body.append(legend, canvas, note);

    function renderLegend(series) {
        legend.replaceChildren();
        if (!series.length) {
            return;
        }
        legend.append(element('span', t('diagramLegend'), 'diagram-legend-title'));
        const fallback = themePalette().diagramFallback;
        for (const line of series) {
            const item = element('span', undefined, 'diagram-legend-item');
            const swatch = element('span', undefined, 'diagram-legend-swatch');
            swatch.style.background = cssColor(line.color || fallback);
            item.append(swatch, displayName(line.name || '') || line.id);
            legend.append(item);
        }
    }

    async function refresh() {
        const response = await fetchHistory(dimension, {route: route.id});
        if (!response.ok || !canvas.isConnected) {
            return;
        }
        last = {series: buildSeries(response.data, route.id, stops), history: response.data};
        renderLegend(last.series);
        draw(last.series, last.history);
    }

    unsubscribe = onThemeChange(() => {
        if (last) {
            renderLegend(last.series);
            draw(last.series, last.history);
        }
    });

    function draw(series, history) {
        const ratio = window.devicePixelRatio || 1;
        const width = canvas.clientWidth || 760;
        const height = canvas.clientHeight || 420;
        canvas.width = Math.round(width * ratio);
        canvas.height = Math.round(height * ratio);
        const context = canvas.getContext('2d');
        const palette = themePalette();
        context.setTransform(ratio, 0, 0, ratio, 0, 0);
        context.clearRect(0, 0, width, height);
        const times = (history.frames ?? []).map(frame => frame.t);
        const end = times.length ? Math.max(...times) : Date.now();
        const start = Math.min(times.length ? Math.min(...times) : end, end - 60_000);
        const total = stops[stops.length - 1].distance || 1;
        context.font = `12px ${UI_FONT_FAMILY}`;
        const maxLabelWidth = Math.max(40, Math.min(width * 0.34, 180));
        const labels = stops.map(stop => {
            const station = stations.get(stop.areaId);
            const raw = station ? labelName(station.name) : labelName(stop.name);
            return truncateLabel(context, raw, maxLabelWidth);
        });
        const widest = labels.reduce((max, label) => Math.max(max, context.measureText(label).width), 0);
        const left = Math.min(width * 0.42, Math.max(60, widest + 16));
        const plotWidth = Math.max(1, width - left - PADDING.right);
        const plotHeight = Math.max(1, height - PADDING.top - PADDING.bottom);
        const sx = time => left + (time - start) / Math.max(1, end - start) * plotWidth;
        const sy = distance => PADDING.top + distance / total * plotHeight;
        context.textBaseline = 'middle';
        context.lineWidth = 1;
        let lastLabelY = null;
        stops.forEach((stop, index) => {
            const y = sy(stop.distance);
            context.strokeStyle = palette.diagramGrid;
            context.beginPath();
            context.moveTo(left, y);
            context.lineTo(width - PADDING.right, y);
            context.stroke();
            if (lastLabelY !== null && Math.abs(y - lastLabelY) < 12) {
                return;
            }
            lastLabelY = y;
            context.fillStyle = palette.diagramLabel;
            context.textAlign = 'right';
            context.fillText(labels[index], left - 8, y);
        });
        context.textAlign = 'center';
        context.textBaseline = 'top';
        const ticks = timeTickCount(plotWidth);
        for (let i = 0; i <= ticks; i++) {
            const time = start + (end - start) * i / ticks;
            context.fillStyle = palette.diagramMuted;
            context.fillText(formatClock(time), sx(time), height - PADDING.bottom + 8);
        }
        context.lineWidth = 2;
        for (const line of series) {
            context.strokeStyle = cssColor(line.color || palette.diagramFallback);
            context.beginPath();
            let previous = null;
            for (const [time, distance] of line.points) {
                const x = sx(time);
                const y = sy(distance);
                if (previous && (Math.abs(distance - previous[1]) > total / 2 || time - previous[0] > 10_000)) {
                    context.moveTo(x, y);
                } else if (previous) {
                    context.lineTo(x, y);
                } else {
                    context.moveTo(x, y);
                }
                previous = [time, distance];
            }
            context.stroke();
        }
        if (series.length === 0) {
            context.fillStyle = palette.diagramMuted;
            context.textBaseline = 'middle';
            context.fillText(t('diagramEmpty'), left + plotWidth / 2, PADDING.top + plotHeight / 2);
        }
    }

    refresh();
    timer = setInterval(refresh, REFRESH_MS);
}
