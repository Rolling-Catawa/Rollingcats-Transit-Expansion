export function openTrainStream(dimension, box, handlers) {
    const source = new EventSource(`api/${encodeURIComponent(dimension)}/stream?bbox=${box.join(',')}`);
    source.addEventListener('meta', event => handlers.meta(JSON.parse(event.data)));
    source.addEventListener('positions', event => handlers.positions(JSON.parse(event.data)));
    source.addEventListener('error', () => handlers.error?.());
    return {
        key: `${dimension}|${box.join(',')}`,
        close() {
            source.close();
        }
    };
}
