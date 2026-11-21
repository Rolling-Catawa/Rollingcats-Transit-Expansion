export function element(tag, text, className) {
    const node = document.createElement(tag);
    if (text !== undefined && text !== null) {
        node.textContent = text;
    }
    if (className) {
        node.className = className;
    }
    return node;
}

export function button(text, onClick, className) {
    const node = element('button', text, className);
    node.type = 'button';
    node.addEventListener('click', onClick);
    return node;
}

export function labelled(text, control) {
    const label = element('label');
    label.append(element('span', text), control);
    return label;
}

export function detailRows(title, rows) {
    const box = element('div', undefined, 'detail');
    box.append(element('h2', title));
    const table = element('dl');
    for (const [key, value] of rows) {
        table.append(element('dt', key), element('dd', String(value)));
    }
    box.append(table);
    return box;
}

export function numberInput(value, min, max, step = 1) {
    const input = element('input');
    input.type = 'number';
    input.min = String(min);
    input.max = String(max);
    input.step = String(step);
    input.value = String(value);
    return input;
}

export function modal(title, onClose) {
    const backdrop = element('div', undefined, 'modal-backdrop');
    const box = element('div', undefined, 'modal');
    const header = element('div', undefined, 'modal-header');
    header.append(element('h2', title), button('×', () => close(), 'icon'));
    const body = element('div', undefined, 'modal-body');
    box.append(header, body);
    backdrop.append(box);
    backdrop.addEventListener('click', event => {
        if (event.target === backdrop) {
            close();
        }
    });
    document.body.append(backdrop);
    function close() {
        backdrop.remove();
        onClose?.();
    }
    return {body, close};
}

let toastTimer = 0;

export function toast(text, error = false) {
    let node = document.getElementById('toast');
    if (!node) {
        node = element('div');
        node.id = 'toast';
        document.body.append(node);
    }
    node.textContent = text;
    node.classList.toggle('error', error);
    node.classList.add('visible');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => node.classList.remove('visible'), 3500);
}

export function formatDuration(milliseconds) {
    const seconds = Math.max(0, Math.round(milliseconds / 1000));
    const minutes = Math.floor(seconds / 60);
    const hours = Math.floor(minutes / 60);
    if (hours > 0) {
        return `${hours}:${String(minutes % 60).padStart(2, '0')}:${String(seconds % 60).padStart(2, '0')}`;
    }
    return `${minutes}:${String(seconds % 60).padStart(2, '0')}`;
}

export function formatClock(time) {
    const date = new Date(time);
    return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}:${String(date.getSeconds()).padStart(2, '0')}`;
}
