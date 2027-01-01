function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== undefined && text !== null) {
        node.textContent = text;
    }
    return node;
}

function iconEl(className) {
    return el('span', className);
}

export function icon(name) {
    const node = el('span', `ui-icon icon-${name}`);
    node.setAttribute('aria-hidden', 'true');
    return node;
}

export function button(text, onClick, className) {
    const node = el('button', `ui-button${className ? ` ${className}` : ''}`, text);
    node.type = 'button';
    if (onClick) {
        node.addEventListener('click', onClick);
    }
    return node;
}

export function iconButton(name, label, onClick, className = '') {
    const node = button('', onClick, `ui-icon-button${className ? ` ${className}` : ''}`);
    node.append(icon(name));
    if (label) {
        node.setAttribute('aria-label', label);
        node.title = label;
    }
    return node;
}

export function select({options = [], value = '', onChange, className = '', ariaLabel} = {}) {
    const root = el('span', `ui-select${className ? ` ${className}` : ''}`);
    root.tabIndex = 0;
    root.setAttribute('role', 'combobox');
    root.setAttribute('aria-haspopup', 'listbox');
    root.setAttribute('aria-expanded', 'false');
    if (ariaLabel) {
        root.setAttribute('aria-label', ariaLabel);
    }
    const valueNode = el('span', 'ui-select-value');
    const arrow = iconEl('ui-select-arrow');
    arrow.setAttribute('aria-hidden', 'true');
    root.append(valueNode, arrow);

    const menu = el('ul', 'ui-select-menu');
    menu.setAttribute('role', 'listbox');
    menu.hidden = true;

    let currentOptions = normalize(options);
    let currentValue = value === undefined || value === null ? '' : String(value);
    let highlighted = -1;
    let opened = false;
    const removalObserver = new MutationObserver(() => {
        if (!root.isConnected) {
            closeMenu();
        }
    });

    function normalize(list) {
        return (list ?? []).map(item => {
            if (item !== null && typeof item === 'object') {
                const itemValue = item.value === undefined || item.value === null ? '' : String(item.value);
                return {value: itemValue, label: String(item.label ?? itemValue), disabled: Boolean(item.disabled)};
            }
            const text = String(item ?? '');
            return {value: text, label: text, disabled: false};
        });
    }

    function selectedIndex() {
        return currentOptions.findIndex(option => option.value === currentValue);
    }

    function renderLabel() {
        const selected = currentOptions.find(option => option.value === currentValue);
        valueNode.textContent = selected ? selected.label : '';
        root.classList.toggle('is-empty', !selected);
    }

    function renderMenu() {
        menu.replaceChildren();
        currentOptions.forEach((option, index) => {
            const item = el('li', 'ui-select-option', option.label);
            item.setAttribute('role', 'option');
            item.setAttribute('aria-selected', option.value === currentValue ? 'true' : 'false');
            item.dataset.value = option.value;
            item.classList.toggle('is-selected', option.value === currentValue);
            item.classList.toggle('is-highlighted', index === highlighted);
            item.classList.toggle('is-disabled', option.disabled);
            item.addEventListener('pointerdown', event => event.preventDefault());
            item.addEventListener('click', () => {
                if (!option.disabled) {
                    choose(index);
                }
            });
            item.addEventListener('pointerenter', () => {
                if (!option.disabled && highlighted !== index) {
                    highlighted = index;
                    updateHighlight();
                }
            });
            menu.append(item);
        });
    }

    function updateHighlight() {
        [...menu.children].forEach((node, index) => node.classList.toggle('is-highlighted', index === highlighted));
        menu.children[highlighted]?.scrollIntoView({block: 'nearest'});
    }

    function positionMenu() {
        const rect = root.getBoundingClientRect();
        menu.style.minWidth = `${Math.round(rect.width)}px`;
        const menuRect = menu.getBoundingClientRect();
        const opensUp = window.innerHeight - rect.bottom < menuRect.height + 8 && rect.top > menuRect.height + 8;
        const top = opensUp ? rect.top - menuRect.height - 4 : rect.bottom + 4;
        const left = Math.max(4, Math.min(rect.left, window.innerWidth - menuRect.width - 4));
        menu.style.top = `${Math.max(4, top)}px`;
        menu.style.left = `${left}px`;
    }

    function onDocumentPointerDown(event) {
        if (!root.contains(event.target) && !menu.contains(event.target)) {
            closeMenu();
        }
    }

    function onWindowScroll(event) {
        if (event.target instanceof Node && menu.contains(event.target)) {
            return;
        }
        closeMenu();
    }

    function openMenu() {
        if (opened || currentOptions.length === 0) {
            return;
        }
        opened = true;
        highlighted = Math.max(0, selectedIndex());
        renderMenu();
        document.body.append(menu);
        menu.hidden = false;
        root.classList.add('is-open');
        root.setAttribute('aria-expanded', 'true');
        positionMenu();
        window.addEventListener('pointerdown', onDocumentPointerDown, true);
        window.addEventListener('resize', closeMenu);
        window.addEventListener('scroll', onWindowScroll, true);
        removalObserver.observe(document.body, {childList: true, subtree: true});
    }

    function closeMenu() {
        if (!opened) {
            return;
        }
        opened = false;
        removalObserver.disconnect();
        menu.hidden = true;
        menu.remove();
        root.classList.remove('is-open');
        root.setAttribute('aria-expanded', 'false');
        window.removeEventListener('pointerdown', onDocumentPointerDown, true);
        window.removeEventListener('resize', closeMenu);
        window.removeEventListener('scroll', onWindowScroll, true);
    }

    function choose(index) {
        const option = currentOptions[index];
        if (!option || option.disabled) {
            return;
        }
        const changed = option.value !== currentValue;
        currentValue = option.value;
        renderLabel();
        closeMenu();
        root.focus();
        if (changed) {
            onChange?.(currentValue);
        }
    }

    function moveHighlight(delta) {
        if (currentOptions.length === 0) {
            return;
        }
        let next = highlighted < 0 ? Math.max(0, selectedIndex()) : highlighted;
        for (let step = 0; step < currentOptions.length; step++) {
            next = (next + delta + currentOptions.length) % currentOptions.length;
            if (!currentOptions[next].disabled) {
                highlighted = next;
                updateHighlight();
                return;
            }
        }
    }

    root.addEventListener('click', () => {
        if (opened) {
            closeMenu();
        } else {
            openMenu();
        }
    });
    root.addEventListener('keydown', event => {
        switch (event.key) {
            case 'ArrowDown':
            case 'ArrowUp':
                event.preventDefault();
                if (!opened) {
                    openMenu();
                } else {
                    moveHighlight(event.key === 'ArrowDown' ? 1 : -1);
                }
                break;
            case 'Enter':
            case ' ':
                event.preventDefault();
                if (opened && highlighted >= 0) {
                    choose(highlighted);
                } else {
                    openMenu();
                }
                break;
            case 'Home':
            case 'End':
                if (opened) {
                    event.preventDefault();
                    highlighted = event.key === 'Home' ? 0 : currentOptions.length - 1;
                    updateHighlight();
                }
                break;
            case 'Escape':
                if (opened) {
                    event.preventDefault();
                    event.stopPropagation();
                    closeMenu();
                }
                break;
            case 'Tab':
                closeMenu();
                break;
            default:
                break;
        }
    });

    renderLabel();

    return {
        el: root,
        get value() {
            return currentValue;
        },
        set value(next) {
            currentValue = next === undefined || next === null ? '' : String(next);
            renderLabel();
            if (opened) {
                highlighted = Math.max(0, selectedIndex());
                renderMenu();
            }
        },
        setOptions(nextOptions, nextValue) {
            currentOptions = normalize(nextOptions);
            if (nextValue !== undefined && nextValue !== null) {
                currentValue = String(nextValue);
            } else if (!currentOptions.some(option => option.value === currentValue)) {
                currentValue = currentOptions.length > 0 ? currentOptions[0].value : '';
            }
            renderLabel();
            if (opened) {
                highlighted = Math.max(0, selectedIndex());
                renderMenu();
                positionMenu();
            }
        },
        focus() {
            root.focus();
        },
        close() {
            closeMenu();
        },
    };
}

export function toggle(checked, onChange, ariaLabel) {
    const node = el('button', 'ui-toggle');
    node.type = 'button';
    node.setAttribute('role', 'switch');
    node.setAttribute('aria-checked', checked ? 'true' : 'false');
    if (ariaLabel) {
        node.setAttribute('aria-label', ariaLabel);
    }
    let value = Boolean(checked);
    const sync = () => node.setAttribute('aria-checked', value ? 'true' : 'false');
    node.addEventListener('click', () => {
        value = !value;
        sync();
        onChange?.(value);
    });
    return node;
}

export function slider({min = 0, max = 1, step = 1, value = 0, onInput, className = '', ariaLabel} = {}) {
    const root = el('div', `ui-slider${className ? ` ${className}` : ''}`);
    root.tabIndex = 0;
    root.setAttribute('role', 'slider');
    root.setAttribute('aria-valuemin', String(min));
    root.setAttribute('aria-valuemax', String(max));
    if (ariaLabel) {
        root.setAttribute('aria-label', ariaLabel);
    }
    const track = el('div', 'ui-slider-track');
    const fill = el('div', 'ui-slider-fill');
    const thumb = el('div', 'ui-slider-thumb');
    track.append(fill, thumb);
    root.append(track);

    let current = clampNumber(Number(value));
    let dragging = false;

    function clampNumber(input) {
        if (!Number.isFinite(input)) {
            return min;
        }
        const snapped = Math.round((input - min) / step) * step + min;
        return Math.min(max, Math.max(min, Number(snapped.toFixed(6))));
    }

    function ratio() {
        return max === min ? 0 : (current - min) / (max - min);
    }

    function render() {
        root.style.setProperty('--ui-slider-ratio', String(ratio()));
        root.setAttribute('aria-valuenow', String(current));
    }

    function set(next, emit) {
        const clamped = clampNumber(next);
        if (clamped !== current) {
            current = clamped;
            render();
            if (emit) {
                onInput?.(String(current));
            }
        } else {
            render();
        }
    }

    function fromPointer(event) {
        const rect = track.getBoundingClientRect();
        const fraction = rect.width > 0 ? Math.min(1, Math.max(0, (event.clientX - rect.left) / rect.width)) : 0;
        set(min + fraction * (max - min), true);
    }

    root.addEventListener('pointerdown', event => {
        if (event.button !== undefined && event.button !== 0) {
            return;
        }
        event.preventDefault();
        root.focus();
        dragging = true;
        root.setPointerCapture?.(event.pointerId);
        fromPointer(event);
    });
    root.addEventListener('pointermove', event => {
        if (dragging) {
            fromPointer(event);
        }
    });
    const stop = event => {
        if (!dragging) {
            return;
        }
        dragging = false;
        root.releasePointerCapture?.(event.pointerId);
    };
    root.addEventListener('pointerup', stop);
    root.addEventListener('pointercancel', stop);
    root.addEventListener('keydown', event => {
        const page = (max - min) / 10 || step;
        let next = current;
        switch (event.key) {
            case 'ArrowRight':
            case 'ArrowUp':
                next += step;
                break;
            case 'ArrowLeft':
            case 'ArrowDown':
                next -= step;
                break;
            case 'PageUp':
                next += page;
                break;
            case 'PageDown':
                next -= page;
                break;
            case 'Home':
                next = min;
                break;
            case 'End':
                next = max;
                break;
            default:
                return;
        }
        event.preventDefault();
        set(next, true);
    });

    render();

    return {
        el: root,
        get value() {
            return String(current);
        },
        set value(next) {
            set(Number(next), false);
        },
        focus() {
            root.focus();
        },
    };
}

export function numberInput(value, min, max, step = 1, labels = {}) {
    const root = el('span', 'ui-number');
    const input = el('input', 'ui-number-input');
    input.type = 'text';
    input.inputMode = Number.isInteger(step) ? 'numeric' : 'decimal';
    input.value = String(value);
    input.autocomplete = 'off';
    const dec = el('button', 'ui-number-step', '−');
    dec.type = 'button';
    dec.setAttribute('aria-label', labels.decrease ?? 'Decrease');
    dec.title = labels.decrease ?? 'Decrease';
    const inc = el('button', 'ui-number-step', '+');
    inc.type = 'button';
    inc.setAttribute('aria-label', labels.increase ?? 'Increase');
    inc.title = labels.increase ?? 'Increase';
    const steps = el('span', 'ui-number-steps');
    steps.append(dec, inc);
    root.append(input, steps);

    let lastValid = Number(value);
    if (!Number.isFinite(lastValid)) {
        lastValid = min;
    }

    function parse() {
        const text = input.value.trim().replace(',', '.');
        const parsed = Number(text);
        return text && Number.isFinite(parsed) ? parsed : null;
    }

    function clampNumber(next) {
        return Math.min(max, Math.max(min, next));
    }

    function normalize() {
        const parsed = parse();
        if (parsed === null) {
            input.value = String(lastValid);
            return lastValid;
        }
        const clamped = clampNumber(parsed);
        lastValid = clamped;
        input.value = String(Number(clamped.toFixed(6)));
        return clamped;
    }

    function nudge(direction) {
        const parsed = parse();
        const base = parsed === null ? lastValid : clampNumber(parsed);
        const next = clampNumber(base + direction * step);
        lastValid = next;
        input.value = String(Number(next.toFixed(6)));
        input.focus();
    }

    dec.addEventListener('click', () => nudge(-1));
    inc.addEventListener('click', () => nudge(1));
    input.addEventListener('blur', normalize);
    input.addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            normalize();
        } else if (event.key === 'ArrowUp') {
            event.preventDefault();
            nudge(1);
        } else if (event.key === 'ArrowDown') {
            event.preventDefault();
            nudge(-1);
        }
    });

    return {
        el: root,
        input,
        get value() {
            return input.value;
        },
        set value(next) {
            input.value = String(next);
            const parsed = Number(next);
            if (Number.isFinite(parsed)) {
                lastValid = clampNumber(parsed);
            }
        },
        focus() {
            input.focus();
        },
    };
}

export function searchField({placeholder = '', value = '', className = '', onInput, onKeydown, ariaLabel, clearLabel = 'Clear'} = {}) {
    const root = el('span', `ui-search${className ? ` ${className}` : ''}`);
    const iconNode = iconEl('ui-search-icon');
    iconNode.setAttribute('aria-hidden', 'true');
    const input = el('input', 'ui-search-input');
    input.type = 'text';
    input.setAttribute('role', 'searchbox');
    input.placeholder = placeholder;
    input.value = value;
    input.autocomplete = 'off';
    if (ariaLabel) {
        input.setAttribute('aria-label', ariaLabel);
    }
    const clear = el('button', 'ui-search-clear');
    clear.type = 'button';
    clear.setAttribute('aria-label', clearLabel);
    clear.title = clearLabel;
    clear.append(icon('close'));
    root.append(iconNode, input, clear);

    const sync = () => {
        clear.hidden = input.value.length === 0;
    };
    clear.addEventListener('click', () => {
        input.value = '';
        sync();
        input.focus();
        onInput?.('');
    });
    input.addEventListener('input', () => {
        sync();
        onInput?.(input.value);
    });
    if (onKeydown) {
        input.addEventListener('keydown', onKeydown);
    }
    sync();

    return {
        el: root,
        input,
        get value() {
            return input.value;
        },
        set value(next) {
            input.value = next;
            sync();
        },
        focus() {
            input.focus();
        },
    };
}

export function textField({placeholder = '', value = '', maxLength, readOnly = false, autocomplete, className = '', onInput, onKeydown, ariaLabel} = {}) {
    const root = el('span', `ui-field${readOnly ? ' is-readonly' : ''}${className ? ` ${className}` : ''}`);
    const input = el('input', 'ui-field-input');
    input.type = 'text';
    input.placeholder = placeholder;
    input.value = value;
    if (maxLength !== undefined) {
        input.maxLength = maxLength;
    }
    if (readOnly) {
        input.readOnly = true;
    }
    if (autocomplete) {
        input.autocomplete = autocomplete;
    }
    if (ariaLabel) {
        input.setAttribute('aria-label', ariaLabel);
    }
    if (onInput) {
        input.addEventListener('input', () => onInput(input.value));
    }
    if (onKeydown) {
        input.addEventListener('keydown', onKeydown);
    }
    root.append(input);

    return {
        el: root,
        input,
        get value() {
            return input.value;
        },
        set value(next) {
            input.value = next;
        },
        focus() {
            input.focus();
        },
        select() {
            input.focus();
            input.select();
        },
    };
}

export function confirmDialog(message, {confirmLabel = 'OK', cancelLabel = 'Cancel'} = {}) {
    return new Promise(resolve => {
        const previous = typeof document !== 'undefined' ? document.activeElement : null;
        const backdrop = el('div', 'ui-confirm-backdrop');
        const box = el('div', 'ui-confirm');
        box.setAttribute('role', 'alertdialog');
        box.setAttribute('aria-modal', 'true');
        const text = el('p', 'ui-confirm-message', message);
        const actions = el('div', 'ui-confirm-actions');
        const cancel = button(cancelLabel, () => finish(false), 'ui-confirm-cancel');
        const confirm = button(confirmLabel, () => finish(true), 'ui-confirm-ok danger');
        actions.append(cancel, confirm);
        box.append(text, actions);
        backdrop.append(box);
        document.body.append(backdrop);

        function onKeyDown(event) {
            if (event.key === 'Escape') {
                event.preventDefault();
                event.stopPropagation();
                finish(false);
            }
        }

        backdrop.addEventListener('pointerdown', event => {
            if (event.target === backdrop) {
                finish(false);
            }
        });
        document.addEventListener('keydown', onKeyDown, true);

        function finish(result) {
            document.removeEventListener('keydown', onKeyDown, true);
            backdrop.remove();
            previous?.focus?.();
            resolve(result);
        }

        cancel.focus();
    });
}
