const AREA_RESOURCES = ['stations', 'platforms', 'depots', 'sidings', 'routes'];
const railCache = new Map();

export async function loadInfo() {
    const response = await fetch('api/info');
    if (!response.ok) {
        throw new Error(`info ${response.status}`);
    }
    return response.json();
}

export async function loadAreas(dimension) {
    const encoded = encodeURIComponent(dimension);
    const results = await Promise.all(AREA_RESOURCES.map(async resource => {
        const response = await fetch(`api/${encoded}/${resource}`);
        if (!response.ok) {
            throw new Error(`${resource} ${response.status}`);
        }
        return (await response.json())[resource];
    }));
    return Object.fromEntries(AREA_RESOURCES.map((resource, index) => [resource, results[index]]));
}

export async function loadRails(dimension, box, lod) {
    const key = `${dimension}|${box.join(',')}|${lod}`;
    const cached = railCache.get(key);
    const headers = cached ? {'If-None-Match': cached.etag} : {};
    const response = await fetch(`api/${encodeURIComponent(dimension)}/rails?bbox=${box.join(',')}&lod=${lod}`, {headers, cache: 'no-store'});
    if (response.status === 304 && cached) {
        return cached.rails;
    }
    if (!response.ok) {
        throw new Error(`rails ${response.status}`);
    }
    const rails = (await response.json()).rails;
    railCache.clear();
    railCache.set(key, {etag: response.headers.get('ETag'), rails});
    return rails;
}
