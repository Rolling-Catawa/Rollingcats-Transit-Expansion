from pathlib import Path
import math, random, re, sys

repo = Path(__file__).resolve().parents[2]
shader = (repo / 'common/src/main/java/cn/jstxjf_/rte/gfx/shader/ShaderManager.java').read_text(encoding='utf-8')
batch = (repo / 'common/src/main/java/cn/jstxjf_/rte/gfx/batch/BatchManager.java').read_text(encoding='utf-8')
offset = re.search(r'LIGHT_STAGE_OFFSET_FACTOR = (-?[\d.]+)F;\s*private static final float LIGHT_STAGE_OFFSET_UNITS = (-?[\d.]+)F', shader)
FACTOR, UNITS = (float(offset.group(1)), float(offset.group(2))) if offset and 'enablePolygonOffset' in shader else (0.0, 0.0)
passes = re.findall(r'drawBatches\(shaderManager, batches, drawContext, (true|false)\);', batch)
assert len(passes) == 2, passes
light_last = passes == ['false', 'true']

NEAR, FAR = 0.05, 12 * 16 * 4.0
FOV, HEIGHT = math.radians(70), 1080
STEP = 1.0 / (1 << 24)
GAP = 0.0002
MMI_GAP = 0.00653

def window_depth(z):
    ndc = (FAR + NEAR) / (FAR - NEAR) - 2 * FAR * NEAR / ((FAR - NEAR) * z)
    return 0.5 * ndc + 0.5

def slope(z, tilt):
    pixel = 2 * z * math.tan(FOV / 2) / HEIGHT
    return NEAR * FAR / ((FAR - NEAR) * z * z) * pixel * math.tan(tilt)

def store(d):
    return math.floor(min(max(d, 0), 1) * ((1 << 24) - 1) + 0.5)

def draw(buffer, depth):
    if depth <= buffer[0]:
        buffer[0] = depth
        return True
    return False

def light_depth(z, tilt, factor, units, noise):
    return window_depth(z) + factor * slope(z, tilt) + units * STEP + noise

def door_screen(z, tilt, factor, units, light_first, rng):
    hits = 0
    for _ in range(400):
        noise = rng.uniform(-0.5, 0.5) * STEP
        buffer, winner = [1 << 24], None
        inner = store(window_depth(z) + noise)
        light = store(light_depth(z + GAP, tilt, factor, units, noise))
        order = [('light', light), ('inner', inner)] if light_first else [('inner', inner), ('light', light)]
        for name, depth in order:
            if draw(buffer, depth):
                winner = name
        hits += winner == 'inner'
    return hits / 400

def side_screen(z, tilt, factor, units, rng):
    hits = 0
    for _ in range(400):
        buffer, winner = [1 << 24], None
        wall = store(window_depth(z) + rng.uniform(-0.5, 0.5) * STEP)
        light = store(light_depth(z - MMI_GAP, tilt, factor, units, rng.uniform(-0.5, 0.5) * STEP))
        for name, depth in [('wall', wall), ('light', light)]:
            if draw(buffer, depth):
                winner = name
        hits += winner == 'light'
    return hits / 400

def run(label, factor, units, light_first):
    rng = random.Random(10)
    rows = []
    for z in (1, 2, 5, 8, 12, 16, 24, 32):
        door = min(door_screen(z, t, factor, units, light_first, rng) for t in (0, math.radians(45), math.radians(70)))
        side = min(side_screen(z, t, factor, units, rng) for t in (0, math.radians(45), math.radians(70)))
        rows.append((z, door, side))
    print(label)
    print('  distance  door-screen-correct  side-screen-correct')
    for z, door, side in rows:
        print('  %5.0f m   %6.0f%%              %6.0f%%' % (z, door * 100, side * 100))
    return rows

print('production: factor=%s units=%s light_last=%s' % (FACTOR, UNITS, light_last))
legacy = run('[1.0.0] factor -1 units -8, light after inner', -1, -8, False)
previous = run('[hotfix.1 draft] factor 0 units -1, light last', 0, -1, False)
current = run('[production] factor %s units %s, light %s' % (FACTOR, UNITS, 'last' if light_last else 'first'), FACTOR, UNITS, not light_last)
failures = []
if all(door == 1 for _, door, _ in legacy):
    failures.append('model no longer reproduces the 1.0.0 door screen bug')
if all(door == 1 for _, door, _ in previous):
    failures.append('model no longer reproduces the far distance regression of the draft fix')
for z, door, side in current:
    if door != 1:
        failures.append('production door screen wrong at %s m: %.0f%%' % (z, door * 100))
    if side != 1:
        failures.append('production side screen wrong at %s m: %.0f%%' % (z, side * 100))
for f in failures:
    print('FAIL ' + f)
print('LightStageDepth ' + ('%d FAILED' % len(failures) if failures else 'OK'))
sys.exit(1 if failures else 0)
