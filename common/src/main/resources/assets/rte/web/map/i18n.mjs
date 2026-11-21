export function pickLanguage(language) {
    const value = (language ?? '').toLowerCase();
    if (!value.startsWith('zh')) {
        return 'en_us';
    }
    if (value.includes('-hk') || value.includes('-mo')) {
        return 'zh_hk';
    }
    if (value.includes('-tw') || value.includes('-hant')) {
        return 'zh_tw';
    }
    return 'zh_cn';
}
