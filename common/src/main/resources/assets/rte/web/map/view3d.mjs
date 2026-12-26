import * as THREE from 'three';
import {OrbitControls} from '../vendor/three/OrbitControls.js';
import {railColor} from './style.mjs';
import {themePalette, UI_FONT_FAMILY} from '../theme.mjs';
import {displayName} from './renderer.mjs';
import {baseHeight, railStrip, pillarSpots, stationLevels, carPlacement, sceneY} from './scene3d.mjs';

const TRAIN_DEFAULT = 0x9e9e9e;
const RAIL_WIDTH = 2.6;
const RAIL_DEPTH = 1.4;
const PILLAR_SPACING = 48;
const PILLAR_MIN_BLOCKS = 3;
const CAR_HEIGHT = 3.6;
const STATION_MARGIN = 5;
const STATION_THICKNESS = 3;
const LABEL_HEIGHT = 0.032;
const LABEL_LIFT = 18;
const CLICK_PIXELS = 5;
const INITIAL_POLAR = 0.95;

export function createView3d(canvas, {onPickTrain, onPickStation, onMove}) {
    const renderer = new THREE.WebGLRenderer({canvas, antialias: true, preserveDrawingBuffer: true});
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    const scene = new THREE.Scene();
    scene.background = new THREE.Color(themePalette().view3d.background);
    scene.fog = new THREE.Fog(themePalette().view3d.background, 4000, 16000);
    const camera = new THREE.PerspectiveCamera(45, 1, 1, 40000);
    const controls = new OrbitControls(camera, canvas);
    controls.enableDamping = true;
    controls.dampingFactor = 0.12;
    controls.screenSpacePanning = false;
    controls.maxPolarAngle = Math.PI * 0.47;
    controls.minDistance = 25;
    controls.maxDistance = 20000;
    controls.zoomSpeed = 1.2;
    controls.mouseButtons = {LEFT: THREE.MOUSE.PAN, MIDDLE: THREE.MOUSE.DOLLY, RIGHT: THREE.MOUSE.ROTATE};
    controls.touches = {ONE: THREE.TOUCH.PAN, TWO: THREE.TOUCH.DOLLY_ROTATE};
    controls.addEventListener('change', () => onMove?.());

    const hemisphereLight = new THREE.HemisphereLight(0xffffff, themePalette().view3d.hemisphereGround, 2.2);
    scene.add(hemisphereLight);
    const sun = new THREE.DirectionalLight(0xffffff, 2.2);
    sun.position.set(0.6, 1, 0.35);
    scene.add(sun);

    const groundMaterial = new THREE.MeshLambertMaterial({color: themePalette().view3d.ground});
    const ground = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), groundMaterial);
    ground.rotation.x = -Math.PI / 2;
    ground.position.y = -RAIL_DEPTH;
    scene.add(ground);
    let grid = null;

    const railMaterial = new THREE.MeshLambertMaterial({vertexColors: true, side: THREE.DoubleSide});
    let railMesh = null;
    const pillarGeometry = new THREE.CylinderGeometry(0.8, 1.1, 1, 8);
    pillarGeometry.translate(0, 0.5, 0);
    const pillarMaterial = new THREE.MeshLambertMaterial({color: themePalette().view3d.pillar});
    let pillarMesh = null;
    const stationGroup = new THREE.Group();
    scene.add(stationGroup);
    const stationMaterial = new THREE.MeshLambertMaterial({color: themePalette().view3d.station, transparent: true, opacity: 0.6, depthWrite: false});
    const connectorMaterial = new THREE.MeshLambertMaterial({color: themePalette().view3d.connector});
    const carGeometry = new THREE.BoxGeometry(1, 1, 1);
    const carMaterial = new THREE.MeshLambertMaterial({color: 0xffffff});
    let trainMesh = null;
    let trainIds = [];
    const markerMaterial = new THREE.MeshLambertMaterial({color: themePalette().view3d.marker, emissive: themePalette().view3d.marker, emissiveIntensity: 0.4});
    const marker = new THREE.Mesh(new THREE.ConeGeometry(3, 8, 16), markerMaterial);
    marker.rotation.x = Math.PI;
    marker.visible = false;
    scene.add(marker);
    const selectionMaterial = new THREE.MeshBasicMaterial({color: themePalette().view3d.selection, transparent: true, opacity: 0.28, depthWrite: false});
    let selectionMesh = null;

    const state = {base: null, rails: [], areas: null, colorMode: 'route', railsKey: null, selected: null};
    const matrix = new THREE.Matrix4();
    const position = new THREE.Vector3();
    const quaternion = new THREE.Quaternion();
    const scale = new THREE.Vector3();
    const yAxis = new THREE.Vector3(0, 1, 0);
    const color = new THREE.Color();
    const white = new THREE.Color(0xffffff);
    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();

    function colorOfRail(rail) {
        return railColor(rail, state.colorMode);
    }

    function updateBase(rails) {
        const lowest = baseHeight(rails);
        if (state.base === null || lowest < state.base) {
            state.base = lowest;
            return true;
        }
        return false;
    }

    function disposeMesh(mesh) {
        if (mesh) {
            scene.remove(mesh);
            if (mesh.geometry !== pillarGeometry && mesh.geometry !== carGeometry) {
                mesh.geometry.dispose();
            }
        }
    }

    function buildRails() {
        disposeMesh(railMesh);
        disposeMesh(pillarMesh);
        railMesh = null;
        pillarMesh = null;
        const strips = [];
        let total = 0;
        for (const rail of state.rails) {
            const strip = railStrip(rail.p, state.base, RAIL_WIDTH, RAIL_DEPTH);
            if (strip.length) {
                strips.push([strip, colorOfRail(rail)]);
                total += strip.length;
            }
        }
        if (total > 0) {
            const positions = new Float32Array(total);
            const colors = new Float32Array(total);
            let offset = 0;
            for (const [strip, rgba] of strips) {
                positions.set(strip, offset);
                for (let i = 0; i < strip.length; i += 3) {
                    colors[offset + i] = rgba[0];
                    colors[offset + i + 1] = rgba[1];
                    colors[offset + i + 2] = rgba[2];
                }
                offset += strip.length;
            }
            const geometry = new THREE.BufferGeometry();
            geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3));
            geometry.setAttribute('color', new THREE.BufferAttribute(colors, 3));
            geometry.computeVertexNormals();
            railMesh = new THREE.Mesh(geometry, railMaterial);
            scene.add(railMesh);
        }
        const seen = new Set();
        const spots = [];
        for (const rail of state.rails) {
            for (const spot of pillarSpots(rail.p, state.base, PILLAR_SPACING, PILLAR_MIN_BLOCKS)) {
                const key = `${Math.round(spot.x / 4)},${Math.round(spot.z / 4)}`;
                if (!seen.has(key)) {
                    seen.add(key);
                    spots.push(spot);
                }
            }
        }
        if (spots.length > 0) {
            pillarMesh = new THREE.InstancedMesh(pillarGeometry, pillarMaterial, spots.length);
            spots.forEach((spot, index) => {
                position.set(spot.x, -RAIL_DEPTH, spot.z);
                scale.set(1, Math.max(0.1, spot.height), 1);
                matrix.compose(position, quaternion.identity(), scale);
                pillarMesh.setMatrixAt(index, matrix);
            });
            scene.add(pillarMesh);
        }
        updateGround();
    }

    function updateGround() {
        let minX = Infinity;
        let minZ = Infinity;
        let maxX = -Infinity;
        let maxZ = -Infinity;
        for (const rail of state.rails) {
            for (let i = 0; i + 2 < rail.p.length; i += 3) {
                minX = Math.min(minX, rail.p[i]);
                maxX = Math.max(maxX, rail.p[i]);
                minZ = Math.min(minZ, rail.p[i + 2]);
                maxZ = Math.max(maxZ, rail.p[i + 2]);
            }
        }
        if (!Number.isFinite(minX)) {
            return;
        }
        const size = Math.max(maxX - minX, maxZ - minZ) + 4000;
        ground.scale.set(size, size, 1);
        ground.position.set((minX + maxX) / 2, -RAIL_DEPTH, (minZ + maxZ) / 2);
        if (grid) {
            scene.remove(grid);
            grid.geometry.dispose();
        }
        const step = 100;
        const divisions = Math.min(400, Math.ceil(size / step));
        const theme = themePalette().view3d;
        grid = new THREE.GridHelper(divisions * step, divisions, theme.gridMajor, theme.gridMinor);
        grid.position.set(Math.round((minX + maxX) / 2 / step) * step, -RAIL_DEPTH + 0.05, Math.round((minZ + maxZ) / 2 / step) * step);
        scene.add(grid);
    }

    function label(text) {
        const font = `600 40px ${UI_FONT_FAMILY}`;
        const measure = document.createElement('canvas').getContext('2d');
        measure.font = font;
        const width = Math.ceil(measure.measureText(text).width) + 28;
        const height = 60;
        const surface = document.createElement('canvas');
        surface.width = width;
        surface.height = height;
        const context = surface.getContext('2d');
        const theme = themePalette().view3d;
        context.fillStyle = theme.labelBackground;
        context.beginPath();
        if (context.roundRect) {
            context.roundRect(0, 0, width, height, 14);
        } else {
            context.rect(0, 0, width, height);
        }
        context.fill();
        context.font = font;
        context.fillStyle = theme.labelText;
        context.textBaseline = 'middle';
        context.fillText(text, 14, height / 2 + 2);
        const texture = new THREE.CanvasTexture(surface);
        texture.colorSpace = THREE.SRGBColorSpace;
        const sprite = new THREE.Sprite(new THREE.SpriteMaterial({map: texture, sizeAttenuation: false, depthTest: false, transparent: true}));
        sprite.scale.set(LABEL_HEIGHT * width / height, LABEL_HEIGHT, 1);
        sprite.renderOrder = 10;
        return sprite;
    }

    function clearStations() {
        for (const child of [...stationGroup.children]) {
            stationGroup.remove(child);
            if (child.geometry) {
                child.geometry.dispose();
            }
            if (child.isSprite) {
                child.material.map.dispose();
                child.material.dispose();
            }
        }
    }

    function buildStations() {
        clearStations();
        if (!state.areas || state.base === null) {
            return;
        }
        for (const station of state.areas.stations ?? []) {
            const info = stationLevels(station, state.areas.platforms ?? [], state.base);
            for (const level of info.levels) {
                const mesh = new THREE.Mesh(new THREE.BoxGeometry(level.maxX - level.minX + STATION_MARGIN * 2, STATION_THICKNESS, level.maxZ - level.minZ + STATION_MARGIN * 2), stationMaterial);
                mesh.position.set((level.minX + level.maxX) / 2, level.y, (level.minZ + level.maxZ) / 2);
                mesh.userData.stationId = station.id;
                mesh.renderOrder = 2;
                stationGroup.add(mesh);
            }
            if (info.levels.length > 1) {
                const bottom = info.levels[0].y;
                const connector = new THREE.Mesh(new THREE.BoxGeometry(4, info.top - bottom, 4), connectorMaterial);
                connector.position.set(info.x, (info.top + bottom) / 2, info.z);
                connector.userData.stationId = station.id;
                stationGroup.add(connector);
            }
            const sprite = label(displayName(station.name));
            sprite.position.set(info.x, info.top + LABEL_LIFT, info.z);
            sprite.userData.stationId = station.id;
            stationGroup.add(sprite);
        }
    }

    function ensureTrainCapacity(count) {
        if (trainMesh && trainMesh.instanceMatrix.count >= count) {
            return;
        }
        let capacity = 64;
        while (capacity < count) {
            capacity *= 2;
        }
        disposeMesh(trainMesh);
        trainMesh = new THREE.InstancedMesh(carGeometry, carMaterial, capacity);
        trainMesh.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
        trainMesh.setColorAt(0, white);
        trainMesh.frustumCulled = false;
        scene.add(trainMesh);
    }

    function setTrains(trains, selectedId, now) {
        if (state.base === null) {
            return;
        }
        let count = 0;
        for (const train of trains) {
            count += train.cars.length;
        }
        ensureTrainCapacity(Math.max(count, 1));
        trainIds = new Array(count);
        let index = 0;
        marker.visible = false;
        for (const train of trains) {
            color.setHex(train.color || TRAIN_DEFAULT);
            if (train.id === selectedId) {
                color.lerp(white, 0.45);
            }
            for (let carIndex = 0; carIndex < train.cars.length; carIndex++) {
                const car = train.cars[carIndex];
                const placed = carPlacement(car, state.base);
                position.set(placed.x, placed.y + RAIL_DEPTH / 2 + CAR_HEIGHT / 2, placed.z);
                quaternion.setFromAxisAngle(yAxis, placed.rotation);
                scale.set(Math.max(1, car.length * 0.94), CAR_HEIGHT, Math.max(1, car.width));
                matrix.compose(position, quaternion, scale);
                trainMesh.setMatrixAt(index, matrix);
                trainMesh.setColorAt(index, color);
                trainIds[index] = train.id;
                index++;
                if (carIndex === 0 && train.id === selectedId) {
                    marker.visible = true;
                    marker.position.set(placed.x, placed.y + CAR_HEIGHT + 14 + Math.sin(now / 300) * 2, placed.z);
                }
            }
        }
        trainMesh.count = count;
        trainMesh.instanceMatrix.needsUpdate = true;
        if (trainMesh.instanceColor) {
            trainMesh.instanceColor.needsUpdate = true;
        }
    }

    function setRails(rails, colorMode) {
        const key = `${colorMode}`;
        if (rails === state.rails && key === state.railsKey) {
            return;
        }
        state.rails = rails;
        state.colorMode = colorMode;
        state.railsKey = key;
        const baseChanged = updateBase(rails);
        buildRails();
        if (baseChanged) {
            buildStations();
        }
        setSelected(state.selected);
    }

    function selectionBounds() {
        if (state.selected === null || !state.areas || state.base === null) {
            return null;
        }
        const areas = state.areas;
        const area = [...(areas.stations ?? []), ...(areas.depots ?? [])].find(item => item.id === state.selected);
        if (!area) {
            return null;
        }
        const minX = area.minX;
        const maxX = area.maxX + 1;
        const minZ = area.minZ;
        const maxZ = area.maxZ + 1;
        const bottom = Number.isFinite(area.minY) ? Math.min(sceneY(area.minY, state.base), sceneY(Number.isFinite(area.maxY) ? area.maxY : area.minY, state.base)) : -RAIL_DEPTH;
        const top = Number.isFinite(area.maxY) ? Math.max(sceneY(area.maxY, state.base), bottom) : bottom;
        const height = Math.max(8, top - bottom + 8);
        return {minX, maxX, minZ, maxZ, bottom, height};
    }

    function setSelected(id) {
        const next = id ?? null;
        if (next === state.selected && (next === null || selectionMesh)) {
            if (selectionMesh) {
                const bounds = selectionBounds();
                if (bounds) {
                    selectionMesh.position.y = bounds.bottom + bounds.height / 2 - 2;
                }
            }
            return;
        }
        state.selected = next;
        if (selectionMesh) {
            scene.remove(selectionMesh);
            selectionMesh.geometry.dispose();
            selectionMesh = null;
        }
        const bounds = selectionBounds();
        if (!bounds) {
            return;
        }
        selectionMesh = new THREE.Mesh(new THREE.BoxGeometry(bounds.maxX - bounds.minX + 4, bounds.height, bounds.maxZ - bounds.minZ + 4), selectionMaterial);
        selectionMesh.position.set((bounds.minX + bounds.maxX) / 2, bounds.bottom + bounds.height / 2 - 2, (bounds.minZ + bounds.maxZ) / 2);
        selectionMesh.renderOrder = 3;
        scene.add(selectionMesh);
    }

    function setAreas(areas) {
        state.areas = areas;
        buildStations();
        if (selectionMesh) {
            scene.remove(selectionMesh);
            selectionMesh.geometry.dispose();
            selectionMesh = null;
        }
        setSelected(state.selected);
    }

    function setTheme() {
        const theme = themePalette().view3d;
        scene.background.setHex(theme.background);
        scene.fog.color.setHex(theme.background);
        hemisphereLight.groundColor.setHex(theme.hemisphereGround);
        groundMaterial.color.setHex(theme.ground);
        pillarMaterial.color.setHex(theme.pillar);
        stationMaterial.color.setHex(theme.station);
        connectorMaterial.color.setHex(theme.connector);
        if (state.rails.length > 0) {
            buildRails();
        }
        buildStations();
        markerMaterial.color.setHex(theme.marker);
        markerMaterial.emissive.setHex(theme.marker);
        selectionMaterial.color.setHex(theme.selection);
        setSelected(state.selected);
    }

    function reset() {
        state.base = null;
        state.rails = [];
        state.railsKey = null;
        setSelected(null);
        buildRails();
        clearStations();
    }

    function setView(x, z, distance) {
        const height = Math.cos(INITIAL_POLAR) * distance;
        const back = Math.sin(INITIAL_POLAR) * distance;
        controls.target.set(x, 0, z);
        camera.position.set(x, height, z + back);
        controls.update();
    }

    function focus(x, z) {
        const dx = x - controls.target.x;
        const dz = z - controls.target.z;
        controls.target.x += dx;
        controls.target.z += dz;
        camera.position.x += dx;
        camera.position.z += dz;
    }

    function target() {
        return {x: controls.target.x, z: controls.target.z, distance: camera.position.distanceTo(controls.target)};
    }

    function resize() {
        const width = canvas.clientWidth;
        const height = canvas.clientHeight;
        if (width === 0 || height === 0) {
            return;
        }
        renderer.setSize(width, height, false);
        camera.aspect = width / height;
        camera.updateProjectionMatrix();
    }

    function pick(clientX, clientY) {
        const rect = canvas.getBoundingClientRect();
        pointer.set((clientX - rect.left) / rect.width * 2 - 1, -((clientY - rect.top) / rect.height) * 2 + 1);
        raycaster.setFromCamera(pointer, camera);
        if (trainMesh && trainMesh.count > 0) {
            const hit = raycaster.intersectObject(trainMesh, false)[0];
            if (hit && hit.instanceId !== undefined && trainIds[hit.instanceId]) {
                onPickTrain?.(trainIds[hit.instanceId]);
                return;
            }
        }
        const station = raycaster.intersectObjects(stationGroup.children, false).find(item => item.object.userData.stationId);
        if (station) {
            onPickStation?.(station.object.userData.stationId);
        }
    }

    let down = null;
    function onPointerDown(event) {
        down = {x: event.clientX, y: event.clientY, button: event.button};
    }
    function onPointerUp(event) {
        if (down && down.button === 0 && Math.hypot(event.clientX - down.x, event.clientY - down.y) < CLICK_PIXELS) {
            pick(event.clientX, event.clientY);
        }
        down = null;
    }
    function onContextMenu(event) {
        event.preventDefault();
    }
    canvas.addEventListener('pointerdown', onPointerDown);
    canvas.addEventListener('pointerup', onPointerUp);
    canvas.addEventListener('contextmenu', onContextMenu);

    function render() {
        controls.update();
        renderer.render(scene, camera);
    }

    function snapshot() {
        render();
        return canvas;
    }

    function dispose() {
        canvas.removeEventListener('pointerdown', onPointerDown);
        canvas.removeEventListener('pointerup', onPointerUp);
        canvas.removeEventListener('contextmenu', onContextMenu);
        controls.dispose();
        clearStations();
        if (selectionMesh) {
            scene.remove(selectionMesh);
            selectionMesh.geometry.dispose();
            selectionMesh = null;
        }
        if (grid) {
            scene.remove(grid);
            grid.geometry.dispose();
            if (Array.isArray(grid.material)) {
                grid.material.forEach(material => material.dispose());
            } else {
                grid.material.dispose();
            }
            grid = null;
        }
        disposeMesh(railMesh);
        disposeMesh(pillarMesh);
        disposeMesh(trainMesh);
        ground.geometry.dispose();
        marker.geometry.dispose();
        pillarGeometry.dispose();
        carGeometry.dispose();
        selectionMaterial.dispose();
        markerMaterial.dispose();
        groundMaterial.dispose();
        railMaterial.dispose();
        pillarMaterial.dispose();
        stationMaterial.dispose();
        connectorMaterial.dispose();
        carMaterial.dispose();
        renderer.dispose();
    }

    return {setRails, setAreas, setTrains, setTheme, setView, focus, target, resize, render, snapshot, reset, dispose, setSelected};
}
