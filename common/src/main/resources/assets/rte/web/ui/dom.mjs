import {button} from './components.mjs';

export {button, select, toggle, slider, numberInput, searchField, textField, confirmDialog} from './components.mjs';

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

export function labelled(text, control) {
    const node = control && control.el ? control.el : control;
    const label = element('label');
    const caption = element('span', text);
    label.append(caption, node);
    label.addEventListener('click', event => {
        if (event.target !== caption) {
            return;
        }
        if (control && typeof control.focus === 'function') {
            control.focus();
        } else if (node && typeof node.focus === 'function') {
            node.focus();
        }
    });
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

export function modal(title, onClose) {
    const backdrop = element('div', undefined, 'modal-backdrop');
    const box = element('div', undefined, 'modal');
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-modal', 'true');
    box.setAttribute('aria-label', title);
    const header = element('div', undefined, 'modal-header');
    header.append(element('h2', title), button('×', () => close(), 'icon'));
    const body = element('div', undefined, 'modal-body');
    box.append(header, body);
    backdrop.append(box);
    let closed = false;
    const onKeyDown = event => {
        if (event.key === 'Escape') {
            event.preventDefault();
            close();
        }
    };
    backdrop.addEventListener('click', event => {
        if (event.target === backdrop) {
            close();
        }
    });
    document.addEventListener('keydown', onKeyDown);
    document.body.append(backdrop);
    function close() {
        if (closed) {
            return;
        }
        closed = true;
        document.removeEventListener('keydown', onKeyDown);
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
        node.setAttribute('role', 'status');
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
