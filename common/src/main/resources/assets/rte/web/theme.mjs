const STORAGE_KEY = 'rte.theme';
const LIGHT_QUERY = '(prefers-color-scheme: light)';
const listeners = new Set();
const media = typeof window !== 'undefined' && window.matchMedia ? window.matchMedia(LIGHT_QUERY) : null;

const PALETTES = {
    dark: {
        mapBackground: [0.106, 0.114, 0.129],
        labelStroke: 'rgba(0, 0, 0, 0.75)',
        defaultRail: '#D0D0D0',
        selection: [1, 1, 1, 1],
        trainOutline: [1, 1, 1, 0.9],
        diagramGrid: 'rgba(255, 255, 255, 0.12)',
        diagramLabel: '#c8ccd4',
        diagramMuted: '#9aa0a8',
        diagramFallback: 0xffffff,
        view3d: {
            background: 0x1b1d21,
            ground: 0x24272c,
            gridMajor: 0x3a3e45,
            gridMinor: 0x2c2f35,
            pillar: 0x8d9096,
            station: 0xf4f4f4,
            connector: 0xb9bcc2,
            hemisphereGround: 0x3a3d44,
            labelBackground: 'rgba(20, 22, 26, 0.78)',
            labelText: '#ffffff'
        }
    },
    light: {
        mapBackground: [0.945, 0.957, 0.969],
        labelStroke: 'rgba(255, 255, 255, 0.85)',
        defaultRail: '#8A94A0',
        selection: [0.11, 0.14, 0.2, 1],
        trainOutline: [0.11, 0.14, 0.2, 0.9],
        diagramGrid: 'rgba(31, 41, 55, 0.14)',
        diagramLabel: '#2f3742',
        diagramMuted: '#6b7684',
        diagramFallback: 0x1f2328,
        view3d: {
            background: 0xeef1f5,
            ground: 0xdde2e8,
            gridMajor: 0xaeb7c2,
            gridMinor: 0xcdd4dc,
            pillar: 0x7b8490,
            station: 0x47515e,
            connector: 0x7b8490,
            hemisphereGround: 0xcbd2da,
            labelBackground: 'rgba(255, 255, 255, 0.86)',
            labelText: '#1f2328'
        }
    }
};

function systemTheme() {
    return media?.matches ? 'light' : 'dark';
}

const MODES = ['auto', 'light', 'dark'];

function readStored() {
    try {
        const value = localStorage.getItem(STORAGE_KEY);
        return value === 'light' || value === 'dark' ? value : 'auto';
    } catch (e) {
        return 'auto';
    }
}

let preference = readStored();

export function currentPreference() {
    return preference;
}

export function currentTheme() {
    return preference === 'auto' ? systemTheme() : preference;
}

export function themePalette() {
    return PALETTES[currentTheme()];
}

export function onThemeChange(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
}

function applyTheme() {
    const theme = currentTheme();
    const root = typeof document === 'undefined' ? null : document.documentElement;
    if (root) {
        root.dataset.theme = theme;
        root.dataset.themeMode = preference;
        root.style.colorScheme = theme;
    }
    for (const listener of listeners) {
        listener(theme);
    }
}

export function setTheme(mode) {
    preference = mode === 'light' || mode === 'dark' ? mode : 'auto';
    try {
        if (preference === 'auto') {
            localStorage.removeItem(STORAGE_KEY);
        } else {
            localStorage.setItem(STORAGE_KEY, preference);
        }
    } catch (e) {
    }
    applyTheme();
    return preference;
}

export function cycleTheme() {
    return setTheme(MODES[(MODES.indexOf(preference) + 1) % MODES.length]);
}

if (media) {
    if (typeof media.addEventListener === 'function') {
        media.addEventListener('change', () => {
            if (preference === 'auto') {
                applyTheme();
            }
        });
    } else if (typeof media.addListener === 'function') {
        media.addListener(() => {
            if (preference === 'auto') {
                applyTheme();
            }
        });
    }
}

applyTheme();
