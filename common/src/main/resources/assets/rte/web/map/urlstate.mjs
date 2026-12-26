const NUMBER_KEYS = ['x', 'z', 'zoom'];

export function parseHash(hash) {
    const result = {};
    const text = (hash ?? '').replace(/^#/, '');
    if (!text) {
        return result;
    }
    for (const part of text.split('&')) {
        const index = part.indexOf('=');
        let key;
        let value;
        try {
            key = decodeURIComponent(index < 0 ? part : part.slice(0, index));
            value = index < 0 ? '' : decodeURIComponent(part.slice(index + 1));
        } catch (e) {
            continue;
        }
        if (NUMBER_KEYS.includes(key)) {
            const number = Number(value);
            if (value !== '' && Number.isFinite(number)) {
                result[key] = number;
            }
        } else if (key === 'embed') {
            result.embed = value !== '0';
        } else if (['dim', 'train', 'station', 'depot', 'route'].includes(key) && /^[\w:./-]{1,128}$/.test(value)) {
            result[key] = value;
        }
    }
    return result;
}

export function formatHash(state) {
    const parts = [];
    const push = (key, value) => parts.push(`${key}=${encodeURIComponent(value)}`);
    if (state.dim) {
        push('dim', state.dim);
    }
    if (Number.isFinite(state.x)) {
        push('x', Math.round(state.x));
    }
    if (Number.isFinite(state.z)) {
        push('z', Math.round(state.z));
    }
    if (Number.isFinite(state.zoom)) {
        push('zoom', Number(state.zoom.toPrecision(4)));
    }
    for (const key of ['train', 'station', 'depot', 'route']) {
        if (state[key]) {
            push(key, state[key]);
        }
    }
    if (state.embed) {
        push('embed', 1);
    }
    return parts.length ? `#${parts.join('&')}` : '';
}
