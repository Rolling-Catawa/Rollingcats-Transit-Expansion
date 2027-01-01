const STORAGE_KEY = 'rte.theme';
const LIGHT_QUERY = '(prefers-color-scheme: light)';
export const UI_FONT_FAMILY = 'system-ui, "Segoe UI", "Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC", sans-serif';
const listeners = new Set();
const media = typeof window !== 'undefined' && window.matchMedia ? window.matchMedia(LIGHT_QUERY) : null;

const PALETTES = {
    dark: {
        mapBackground: [0.106, 0.114, 0.129],
        labelStroke: 'rgba(0, 0, 0, 0.75)',
        labelText: '#f2f3f5',
        defaultRail: '#D0D0D0',
        selection: [1, 1, 1, 1],
        trainOutline: [1, 1, 1, 0.9],
        railTypes: {PLATFORM: '#FFB000', SIDING: '#3FA7FF', TURN_BACK: '#B36BFF'},
        railSpeed: {low: '#2E7D32', mid: '#F9A825', high: '#EF6C00', max: '#C62828'},
        blocked: '#E53935',
        sectionLimit: '#FB8C00',
        measure: '#80DEEA',
        player: '#4FC3F7',
        switcher: '#FFD54F',
        badge: '#FFD54F',
        preview: '#00E5FF',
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
            labelText: '#ffffff',
            marker: 0xffd54f,
            selection: 0xffd54f
        }
    },
    light: {
        mapBackground: [0.945, 0.957, 0.969],
        labelStroke: 'rgba(255, 255, 255, 0.9)',
        labelText: '#1f2328',
        defaultRail: '#8A94A0',
        selection: [0.11, 0.14, 0.2, 1],
        trainOutline: [0.11, 0.14, 0.2, 0.9],
        railTypes: {PLATFORM: '#C77700', SIDING: '#1565C0', TURN_BACK: '#7B1FA2'},
        railSpeed: {low: '#2E7D32', mid: '#B26A00', high: '#C2410C', max: '#B71C1C'},
        blocked: '#C62828',
        sectionLimit: '#C2410C',
        measure: '#006978',
        player: '#01579B',
        switcher: '#8A5A00',
        badge: '#7A4F00',
        preview: '#007C91',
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
            labelText: '#1f2328',
            marker: 0xb45309,
            selection: 0x1d4ed8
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
