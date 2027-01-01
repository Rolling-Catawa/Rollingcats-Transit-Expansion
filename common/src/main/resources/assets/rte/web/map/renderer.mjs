import {strokeVertices, rectangleTriangles} from './geometry.mjs';
import {railColor, areaFill, areaStroke, intColor, hexColor} from './style.mjs';
import {themePalette, UI_FONT_FAMILY} from '../theme.mjs';
import {worldToScreen} from './camera.mjs';
import {carQuad} from './trains.mjs';

const VERTEX_SHADER = `
attribute vec2 position;
attribute vec2 normal;
attribute float widthPixels;
attribute vec4 color;
uniform vec2 center;
uniform vec2 halfSize;
uniform float blocksPerPixel;
varying vec4 vColor;
void main() {
    vec2 world = position + normal * widthPixels * 0.5 * blocksPerPixel;
    vec2 screen = (world - center) / blocksPerPixel;
    gl_Position = vec4(screen.x / halfSize.x, -screen.y / halfSize.y, 0.0, 1.0);
    vColor = color;
}`;

const FRAGMENT_SHADER = `
precision mediump float;
varying vec4 vColor;
void main() {
    gl_FragColor = vColor;
}`;

const TILE_VERTEX_SHADER = `
attribute vec2 position;
attribute vec2 uv;
uniform vec2 center;
uniform vec2 halfSize;
uniform float blocksPerPixel;
varying vec2 vUv;
void main() {
    vec2 screen = (position - center) / blocksPerPixel;
    gl_Position = vec4(screen.x / halfSize.x, -screen.y / halfSize.y, 0.0, 1.0);
    vUv = uv;
}`;

const TILE_FRAGMENT_SHADER = `
precision mediump float;
uniform sampler2D image;
varying vec2 vUv;
void main() {
    gl_FragColor = texture2D(image, vUv);
}`;

const MAX_TEXTURES = 256;
const RAIL_PIXELS = 1.6;
const SAVED_RAIL_PIXELS = 3.2;
const ROUTE_PIXELS = 5;
const AREA_STROKE_PIXELS = 1;
const LABEL_MAX_BLOCKS_PER_PIXEL = 32;
const LABEL_FONT_SIZE = 13;
const MARKER_FONT_SIZE = 12;
const TRAIN_DEFAULT = 0xFF6600;
const TRAIN_OUTLINE_PIXELS = 1.2;
const TRAIN_SELECTED_PIXELS = 3;

export function createRenderer(mapCanvas, overlayCanvas) {
    const gl = mapCanvas.getContext('webgl', {antialias: true, premultipliedAlpha: false});
    if (!gl) {
        throw new Error('WebGL unavailable');
    }
    const program = linkProgram(gl, VERTEX_SHADER, FRAGMENT_SHADER);
    const tileProgram = linkProgram(gl, TILE_VERTEX_SHADER, TILE_FRAGMENT_SHADER);
    const tileBuffer = gl.createBuffer();
    const tileLocations = {
        position: gl.getAttribLocation(tileProgram, 'position'),
        uv: gl.getAttribLocation(tileProgram, 'uv'),
        center: gl.getUniformLocation(tileProgram, 'center'),
        halfSize: gl.getUniformLocation(tileProgram, 'halfSize'),
        blocksPerPixel: gl.getUniformLocation(tileProgram, 'blocksPerPixel')
    };
    const textures = new Map();
    let tileList = [];
    const buffer = gl.createBuffer();
    const trainBuffer = gl.createBuffer();
    const locations = {
        position: gl.getAttribLocation(program, 'position'),
        normal: gl.getAttribLocation(program, 'normal'),
        widthPixels: gl.getAttribLocation(program, 'widthPixels'),
        color: gl.getAttribLocation(program, 'color'),
        center: gl.getUniformLocation(program, 'center'),
        halfSize: gl.getUniformLocation(program, 'halfSize'),
        blocksPerPixel: gl.getUniformLocation(program, 'blocksPerPixel')
    };
    const overlay = overlayCanvas.getContext('2d');
    const state = {rails: [], areas: null, colorMode: 'type', selection: null, routeId: null, built: false, vertexCount: 0, trains: [], markers: [], railOverrides: new Map()};

    function setMarkers(markers) {
        state.markers = markers;
    }

    function setRailOverrides(overrides) {
        state.railOverrides = overrides;
        state.built = false;
    }

    function setRails(rails) {
        state.rails = rails;
        state.built = false;
    }

    function setAreas(areas) {
        state.areas = areas;
        state.built = false;
    }

    function setColorMode(mode) {
        state.colorMode = mode;
        state.built = false;
    }

    function setSelection(selection) {
        state.selection = selection;
        state.built = false;
    }

    function setTiles(tiles) {
        tileList = tiles;
    }

    function textureFor(tile) {
        let entry = textures.get(tile.key);
        if (entry && entry.image !== tile.image) {
            gl.deleteTexture(entry.texture);
            textures.delete(tile.key);
            entry = null;
        }
        if (!entry) {
            const texture = gl.createTexture();
            gl.bindTexture(gl.TEXTURE_2D, texture);
            gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, tile.image);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
            gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
            entry = {texture, image: tile.image, used: 0};
            textures.set(tile.key, entry);
        }
        entry.used = performance.now();
        return entry.texture;
    }

    function drawTiles(cam) {
        if (tileList.length === 0) {
            return;
        }
        for (let i = 0; i < 8; i++) {
            gl.disableVertexAttribArray(i);
        }
        gl.useProgram(tileProgram);
        gl.uniform2f(tileLocations.center, cam.centerX, cam.centerZ);
        gl.uniform2f(tileLocations.halfSize, mapCanvas.clientWidth / 2, mapCanvas.clientHeight / 2);
        gl.uniform1f(tileLocations.blocksPerPixel, cam.blocksPerPixel);
        gl.bindBuffer(gl.ARRAY_BUFFER, tileBuffer);
        gl.enableVertexAttribArray(tileLocations.position);
        gl.enableVertexAttribArray(tileLocations.uv);
        gl.activeTexture(gl.TEXTURE0);
        for (const tile of tileList) {
            gl.bindTexture(gl.TEXTURE_2D, textureFor(tile));
            gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([
                tile.minX, tile.minZ, 0, 0, tile.maxX, tile.minZ, 1, 0, tile.minX, tile.maxZ, 0, 1,
                tile.minX, tile.maxZ, 0, 1, tile.maxX, tile.minZ, 1, 0, tile.maxX, tile.maxZ, 1, 1
            ]), gl.STREAM_DRAW);
            gl.vertexAttribPointer(tileLocations.position, 2, gl.FLOAT, false, 16, 0);
            gl.vertexAttribPointer(tileLocations.uv, 2, gl.FLOAT, false, 16, 8);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
        }
        gl.disableVertexAttribArray(tileLocations.uv);
        if (textures.size > MAX_TEXTURES) {
            const oldest = [...textures.entries()].sort((a, b) => a[1].used - b[1].used).slice(0, textures.size - MAX_TEXTURES);
            for (const [key, entry] of oldest) {
                gl.deleteTexture(entry.texture);
                textures.delete(key);
            }
        }
    }

    function setTrains(trains) {
        state.trains = trains;
    }

    function setRoute(routeId) {
        state.routeId = routeId;
        state.built = false;
    }

    function build() {
        const palette = themePalette();
        const parts = [];
        const stroke = (points, width, color) => {
            const vertices = strokeVertices(points);
            if (vertices.length > 0) {
                parts.push({vertices, width, color});
            }
        };
        const fill = (minX, minZ, maxX, maxZ, color) => {
            const triangles = rectangleTriangles(minX, minZ, maxX, maxZ);
            const vertices = new Float32Array(triangles.length * 2);
            for (let i = 0; i < triangles.length; i += 2) {
                vertices[i * 2] = triangles[i];
                vertices[i * 2 + 1] = triangles[i + 1];
            }
            parts.push({vertices, width: 0, color});
        };
        const areas = state.areas;
        if (areas) {
            for (const area of [...areas.depots, ...areas.stations]) {
                fill(area.minX, area.minZ, area.maxX + 1, area.maxZ + 1, areaFill(area.color));
                const outline = [area.minX, 0, area.minZ, area.maxX + 1, 0, area.minZ, area.maxX + 1, 0, area.maxZ + 1, area.minX, 0, area.maxZ + 1, area.minX, 0, area.minZ];
                stroke(outline, AREA_STROKE_PIXELS, state.selection?.id === area.id ? palette.selection : areaStroke(area.color));
            }
        }
        for (const rail of state.rails) {
            const selected = state.selection?.id === rail.id;
            const override = state.railOverrides.get(rail.id);
            if (override && !selected) {
                stroke(rail.p, RAIL_PIXELS * 3, hexColor(override));
            }
            stroke(rail.p, selected ? RAIL_PIXELS * 2 : RAIL_PIXELS, selected ? palette.selection : railColor(rail, state.colorMode));
        }
        if (areas) {
            const route = areas.routes.find(item => item.id === state.routeId);
            const routePlatforms = new Set(route ? route.platformIds : []);
            const savedRails = [...areas.platforms.map(saved => [saved, 'PLATFORM']), ...areas.sidings.map(saved => [saved, 'SIDING'])];
            for (const [saved, type] of savedRails) {
                const highlighted = routePlatforms.has(saved.id);
                const color = state.selection?.id === saved.id ? palette.selection : highlighted ? intColor(route.color, 1) : railColor({type}, 'type');
                stroke(saved.points, highlighted ? ROUTE_PIXELS : SAVED_RAIL_PIXELS, color);
            }
        }
        let count = 0;
        for (const part of parts) {
            count += part.vertices.length / 4;
        }
        const data = new Float32Array(count * 9);
        let offset = 0;
        for (const part of parts) {
            for (let i = 0; i < part.vertices.length; i += 4) {
                data[offset++] = part.vertices[i];
                data[offset++] = part.vertices[i + 1];
                data[offset++] = part.vertices[i + 2];
                data[offset++] = part.vertices[i + 3];
                data[offset++] = part.width;
                data[offset++] = part.color[0];
                data[offset++] = part.color[1];
                data[offset++] = part.color[2];
                data[offset++] = part.color[3];
            }
        }
        gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
        gl.bufferData(gl.ARRAY_BUFFER, data, gl.STATIC_DRAW);
        state.vertexCount = count;
        state.built = true;
    }

    function draw(cam) {
        if (!state.built) {
            build();
        }
        gl.viewport(0, 0, mapCanvas.width, mapCanvas.height);
        const background = themePalette().mapBackground;
        gl.clearColor(background[0], background[1], background[2], 1);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.enable(gl.BLEND);
        gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
        drawTiles(cam);
        gl.useProgram(program);
        gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
        const stride = 36;
        gl.enableVertexAttribArray(locations.position);
        gl.vertexAttribPointer(locations.position, 2, gl.FLOAT, false, stride, 0);
        gl.enableVertexAttribArray(locations.normal);
        gl.vertexAttribPointer(locations.normal, 2, gl.FLOAT, false, stride, 8);
        gl.enableVertexAttribArray(locations.widthPixels);
        gl.vertexAttribPointer(locations.widthPixels, 1, gl.FLOAT, false, stride, 16);
        gl.enableVertexAttribArray(locations.color);
        gl.vertexAttribPointer(locations.color, 4, gl.FLOAT, false, stride, 20);
        gl.uniform2f(locations.center, cam.centerX, cam.centerZ);
        gl.uniform2f(locations.halfSize, mapCanvas.clientWidth / 2, mapCanvas.clientHeight / 2);
        gl.uniform1f(locations.blocksPerPixel, cam.blocksPerPixel);
        gl.drawArrays(gl.TRIANGLES, 0, state.vertexCount);
        drawTrains();
        drawLabels(cam);
    }

    function bindAttributes() {
        const stride = 36;
        gl.vertexAttribPointer(locations.position, 2, gl.FLOAT, false, stride, 0);
        gl.vertexAttribPointer(locations.normal, 2, gl.FLOAT, false, stride, 8);
        gl.vertexAttribPointer(locations.widthPixels, 1, gl.FLOAT, false, stride, 16);
        gl.vertexAttribPointer(locations.color, 4, gl.FLOAT, false, stride, 20);
    }

    function drawTrains() {
        if (state.trains.length === 0) {
            return;
        }
        const palette = themePalette();
        const values = [];
        const push = (x, z, nx, nz, width, color) => values.push(x, z, nx, nz, width, color[0], color[1], color[2], color[3]);
        for (const train of state.trains) {
            const selected = state.selection?.id === train.id;
            const fillColor = intColor(train.color || TRAIN_DEFAULT, 0.95);
            for (const car of train.cars) {
                const quad = carQuad(car);
                for (let i = 0; i < quad.length; i += 2) {
                    push(quad[i], quad[i + 1], 0, 0, 0, fillColor);
                }
                const outline = [quad[0], 0, quad[1], quad[2], 0, quad[3], quad[4], 0, quad[5], quad[10], 0, quad[11], quad[0], 0, quad[1]];
                const vertices = strokeVertices(outline);
                for (let i = 0; i < vertices.length; i += 4) {
                    push(vertices[i], vertices[i + 1], vertices[i + 2], vertices[i + 3], selected ? TRAIN_SELECTED_PIXELS : TRAIN_OUTLINE_PIXELS, selected ? palette.selection : palette.trainOutline);
                }
            }
        }
        gl.bindBuffer(gl.ARRAY_BUFFER, trainBuffer);
        gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(values), gl.DYNAMIC_DRAW);
        bindAttributes();
        gl.drawArrays(gl.TRIANGLES, 0, values.length / 9);
    }

    function drawLabels(cam) {
        const width = overlayCanvas.width;
        const height = overlayCanvas.height;
        const ratio = width / overlayCanvas.clientWidth;
        overlay.setTransform(1, 0, 0, 1, 0, 0);
        overlay.clearRect(0, 0, width, height);
        overlay.setTransform(ratio, 0, 0, ratio, 0, 0);
        const palette = themePalette();
        drawAreaLabels(cam, palette);
        drawMarkers(cam, palette);
    }

    function areaSize(area) {
        return Math.abs(area.maxX - area.minX) * Math.abs(area.maxZ - area.minZ);
    }

    function drawAreaLabels(cam, palette) {
        if (!state.areas || cam.blocksPerPixel >= LABEL_MAX_BLOCKS_PER_PIXEL) {
            return;
        }
        const width = overlayCanvas.clientWidth;
        const height = overlayCanvas.clientHeight;
        overlay.font = `${LABEL_FONT_SIZE}px ${UI_FONT_FAMILY}`;
        overlay.textAlign = 'center';
        overlay.textBaseline = 'middle';
        overlay.lineWidth = 3;
        overlay.strokeStyle = palette.labelStroke;
        overlay.fillStyle = palette.labelText;
        const areas = [...state.areas.depots, ...state.areas.stations].sort((a, b) => areaSize(b) - areaSize(a));
        const selectedId = state.selection?.id;
        const ordered = selectedId ? [...areas.filter(area => area.id === selectedId), ...areas.filter(area => area.id !== selectedId)] : areas;
        const placed = [];
        for (const area of ordered) {
            const [sx, sy] = worldToScreen(cam, (area.minX + area.maxX + 1) / 2, (area.minZ + area.maxZ + 1) / 2, width, height);
            if (sx < -80 || sy < -40 || sx > width + 80 || sy > height + 40) {
                continue;
            }
            const text = displayName(area.name);
            const half = (overlay.measureText(text).width + 8) / 2;
            const rect = [sx - half, sy - 9, sx + half, sy + 9];
            if (placed.some(other => rect[0] < other[2] && rect[2] > other[0] && rect[1] < other[3] && rect[3] > other[1])) {
                continue;
            }
            placed.push(rect);
            overlay.strokeText(text, sx, sy);
            overlay.fillText(text, sx, sy);
        }
    }

    function drawMarkers(cam, palette) {
        const width = overlayCanvas.clientWidth;
        const height = overlayCanvas.clientHeight;
        overlay.font = `${MARKER_FONT_SIZE}px ${UI_FONT_FAMILY}`;
        overlay.textBaseline = 'middle';
        for (const marker of state.markers) {
            overlay.strokeStyle = palette.labelStroke;
            if (marker.kind === 'path') {
                overlay.lineWidth = 2;
                overlay.strokeStyle = marker.color;
                overlay.setLineDash([6, 4]);
                overlay.beginPath();
                marker.points.forEach(([x, z], index) => {
                    const [sx, sy] = worldToScreen(cam, x, z, width, height);
                    if (index === 0) {
                        overlay.moveTo(sx, sy);
                    } else {
                        overlay.lineTo(sx, sy);
                    }
                });
                overlay.stroke();
                overlay.setLineDash([]);
                for (const [x, z] of marker.points) {
                    const [sx, sy] = worldToScreen(cam, x, z, width, height);
                    overlay.fillStyle = marker.color;
                    overlay.beginPath();
                    overlay.arc(sx, sy, 3, 0, Math.PI * 2);
                    overlay.fill();
                }
                continue;
            }
            const [sx, sy] = worldToScreen(cam, marker.x, marker.z, width, height);
            if (sx < -50 || sy < -50 || sx > width + 50 || sy > height + 50) {
                continue;
            }
            if (marker.kind === 'dot') {
                overlay.fillStyle = marker.color;
                overlay.beginPath();
                overlay.arc(sx, sy, 5, 0, Math.PI * 2);
                overlay.fill();
                overlay.lineWidth = 2;
                overlay.stroke();
            }
            if (marker.text) {
                overlay.textAlign = 'left';
                overlay.lineWidth = 3;
                overlay.strokeStyle = palette.labelStroke;
                overlay.fillStyle = marker.color;
                overlay.strokeText(marker.text, sx + 8, sy - 8);
                overlay.fillText(marker.text, sx + 8, sy - 8);
            }
        }
        overlay.font = `${LABEL_FONT_SIZE}px ${UI_FONT_FAMILY}`;
        overlay.textAlign = 'center';
        overlay.lineWidth = 3;
        overlay.strokeStyle = palette.labelStroke;
    }

    function exportImage(cam) {
        draw(cam);
        const output = document.createElement('canvas');
        output.width = mapCanvas.width;
        output.height = mapCanvas.height;
        const context = output.getContext('2d');
        context.drawImage(mapCanvas, 0, 0);
        context.drawImage(overlayCanvas, 0, 0);
        return output;
    }

    return {setRails, setAreas, setColorMode, setSelection, setRoute, setTrains, setTiles, setMarkers, setRailOverrides, draw, exportImage};
}

export function displayName(name) {
    return name.split('|').filter(part => part.length > 0).join(' ');
}

function linkProgram(gl, vertexSource, fragmentSource) {
    const program = gl.createProgram();
    for (const [type, source] of [[gl.VERTEX_SHADER, vertexSource], [gl.FRAGMENT_SHADER, fragmentSource]]) {
        const shader = gl.createShader(type);
        gl.shaderSource(shader, source);
        gl.compileShader(shader);
        if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
            throw new Error(gl.getShaderInfoLog(shader));
        }
        gl.attachShader(program, shader);
    }
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) {
        throw new Error(gl.getProgramInfoLog(program));
    }
    return program;
}
