const observers = new Set();

function changed() {
    for (const observer of [...observers]) {
        observer.notify();
    }
}

class FakeEvent {
    constructor(type, init = {}) {
        Object.assign(this, init);
        this.type = type;
        this.defaultPrevented = false;
        this.stopped = false;
    }

    preventDefault() {
        this.defaultPrevented = true;
    }

    stopPropagation() {
        this.stopped = true;
    }
}

class FakeTarget {
    constructor() {
        this.listeners = new Map();
    }

    addEventListener(type, listener) {
        if (!this.listeners.has(type)) {
            this.listeners.set(type, new Set());
        }
        this.listeners.get(type).add(listener);
    }

    removeEventListener(type, listener) {
        this.listeners.get(type)?.delete(listener);
    }

    emit(event) {
        for (const listener of [...this.listeners.get(event.type) ?? []]) {
            listener(event);
        }
    }
}

class FakeNode extends FakeTarget {
    constructor(tag) {
        super();
        this.tagName = tag.toUpperCase();
        this.parentNode = null;
        this.childNodes = [];
        this.attributes = new Map();
        this.classes = new Set();
        this.dataset = {};
        this.style = {setProperty() {}};
        this.hidden = false;
        this.value = '';
        this.ownText = '';
        const classes = this.classes;
        this.classList = {
            add: name => classes.add(name),
            remove: name => classes.delete(name),
            contains: name => classes.has(name),
            toggle(name, force = !classes.has(name)) {
                if (force) {
                    classes.add(name);
                } else {
                    classes.delete(name);
                }
                return force;
            }
        };
    }

    get className() {
        return [...this.classes].join(' ');
    }

    set className(value) {
        this.classes.clear();
        value.split(/\s+/).filter(Boolean).forEach(name => this.classes.add(name));
    }

    get children() {
        return this.childNodes.filter(node => node.tagName !== '#TEXT');
    }

    get textContent() {
        return this.ownText + this.childNodes.map(node => node.textContent).join('');
    }

    set textContent(value) {
        this.replaceChildren();
        this.ownText = String(value);
    }

    get isConnected() {
        return this === document.body || Boolean(this.parentNode?.isConnected);
    }

    append(...nodes) {
        for (const item of nodes) {
            const node = item instanceof FakeNode ? item : document.createTextNode(String(item));
            node.parentNode?.childNodes.splice(node.parentNode.childNodes.indexOf(node), 1);
            node.parentNode = this;
            this.childNodes.push(node);
        }
        changed();
    }

    replaceChildren(...nodes) {
        this.childNodes.forEach(node => {
            node.parentNode = null;
        });
        this.childNodes = [];
        this.ownText = '';
        this.append(...nodes);
    }

    remove() {
        if (this.parentNode) {
            this.parentNode.childNodes.splice(this.parentNode.childNodes.indexOf(this), 1);
            this.parentNode = null;
            changed();
        }
    }

    setAttribute(name, value) {
        this.attributes.set(name, value);
    }

    getAttribute(name) {
        return this.attributes.get(name) ?? null;
    }

    contains(node) {
        return node === this || Boolean(node?.parentNode && this.contains(node.parentNode));
    }

    matches(selector) {
        return selector.slice(1).split('.').every(name => this.classes.has(name));
    }

    closest(selector) {
        return this.matches(selector) ? this : this.parentNode?.closest(selector) ?? null;
    }

    querySelectorAll(selector) {
        return this.children.flatMap(node => [...node.matches(selector) ? [node] : [], ...node.querySelectorAll(selector)]);
    }

    querySelector(selector) {
        return this.querySelectorAll(selector)[0] ?? null;
    }

    getBoundingClientRect() {
        return {left: 0, top: 0, right: 100, bottom: 20, width: 100, height: 20};
    }

    scrollIntoView() {
    }

    focus() {
        document.activeElement = this;
    }

    click() {
        this.fire('click');
    }

    fire(type, init) {
        const event = new FakeEvent(type, {...init, target: this});
        for (let node = this; node && !event.stopped; node = node.parentNode) {
            node.emit(event);
        }
        return event;
    }
}

class FakeMutationObserver {
    constructor(callback) {
        this.callback = callback;
    }

    observe() {
        observers.add(this);
    }

    disconnect() {
        observers.delete(this);
    }

    notify() {
        this.callback([], this);
    }
}

export function installDom() {
    const document = new FakeTarget();
    document.createElement = tag => new FakeNode(tag);
    document.createTextNode = text => {
        const node = new FakeNode('#text');
        node.ownText = text;
        return node;
    };
    globalThis.document = document;
    document.body = new FakeNode('body');
    document.activeElement = document.body;
    globalThis.window = Object.assign(new FakeTarget(), {innerWidth: 1280, innerHeight: 720});
    globalThis.Node = FakeNode;
    globalThis.MutationObserver = FakeMutationObserver;
    return document;
}
