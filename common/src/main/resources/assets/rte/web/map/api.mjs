const POST_HEADERS = {'Content-Type': 'application/json', 'X-RTE-Request': '1'};

async function readJson(response) {
    try {
        return await response.json();
    } catch (e) {
        return {};
    }
}

export async function getJson(url) {
    const response = await fetch(url, {cache: 'no-store', credentials: 'same-origin'});
    return {status: response.status, ok: response.ok, data: await readJson(response)};
}

export async function postJson(url, body) {
    const response = await fetch(url, {method: 'POST', headers: POST_HEADERS, body: JSON.stringify(body), credentials: 'same-origin'});
    return {status: response.status, ok: response.ok, data: await readJson(response)};
}

const dimensionPath = dimension => `api/${encodeURIComponent(dimension)}`;

export const fetchSession = () => getJson('api/session');
export const login = code => postJson('api/login', {code});
export const logout = () => postJson('api/logout', {});
export const sendDispatch = command => postJson('api/dispatch', command);
export const fetchDispatchState = dimension => getJson(`${dimensionPath(dimension)}/dispatch`);
export const fetchAudit = limit => getJson(`api/audit?limit=${limit}`);
export const search = (dimension, query) => getJson(`${dimensionPath(dimension)}/search?q=${encodeURIComponent(query)}`);
export const fetchPlayers = dimension => getJson(`${dimensionPath(dimension)}/players`);
export const fetchSwitches = dimension => getJson(`${dimensionPath(dimension)}/switches`);

export function fetchHistory(dimension, {box, route, since} = {}) {
    const params = [];
    if (box) {
        params.push(`bbox=${box.join(',')}`);
    }
    if (route) {
        params.push(`route=${encodeURIComponent(route)}`);
    }
    if (since) {
        params.push(`since=${since}`);
    }
    return getJson(`${dimensionPath(dimension)}/history${params.length ? '?' + params.join('&') : ''}`);
}
