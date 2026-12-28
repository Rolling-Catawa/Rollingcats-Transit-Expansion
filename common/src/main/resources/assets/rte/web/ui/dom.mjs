import {button, iconButton} from './components.mjs';

export {button, iconButton, select, toggle, slider, numberInput, searchField, textField, confirmDialog} from './components.mjs';
export {icon} from './components.mjs';

export function activate(node, handler) {
    node.setAttribute('role', 'button');
    node.tabIndex = 0;
    node.addEventListener('click', handler);
    node.addEventListener('keydown', event => {
        if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault();
            handler(event);
        }
    });
    return node;
}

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

export function modal(title, onClose, closeLabel = 'Close') {
    const previous = typeof document !== 'undefined' ? document.activeElement : null;
    const backdrop = element('div', undefined, 'modal-backdrop');
    const box = element('div', undefined, 'modal');
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-modal', 'true');
    box.setAttribute('aria-label', title);
    box.tabIndex = -1;
    const header = element('div', undefined, 'modal-header');
    header.append(element('h2', title), iconButton('close', closeLabel, () => close(), 'modal-close'));
    const body = element('div', undefined, 'modal-body');
    box.append(header, body);
    backdrop.append(box);
    let closed = false;
    const focusables = () => {
        try {
            return [...box.querySelectorAll('button:not([disabled]), input:not([disabled]), textarea:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])')];
        } catch (e) {
            return [];
        }
    };
    const onKeyDown = event => {
        if (event.key === 'Escape') {
            event.preventDefault();
            event.stopPropagation();
            close();
            return;
        }
        if (event.key === 'Tab') {
            const items = focusables();
            if (!items.length) {
                event.preventDefault();
                box.focus?.();
                return;
            }
            const first = items[0];
            const last = items[items.length - 1];
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last.focus?.();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first.focus?.();
            }
        }
    };
    backdrop.addEventListener('click', event => {
        if (event.target === backdrop) {
            close();
        }
    });
    document.addEventListener('keydown', onKeyDown);
    document.body.append(backdrop);
    box.focus?.();
    function close() {
        if (closed) {
            return;
        }
        closed = true;
        document.removeEventListener('keydown', onKeyDown);
        backdrop.remove();
        onClose?.();
        previous?.focus?.();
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

export function formatDateTime(time) {
    const date = new Date(time);
    const day = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
    return `${day} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
}
