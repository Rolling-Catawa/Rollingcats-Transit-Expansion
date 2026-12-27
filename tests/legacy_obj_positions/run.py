from pathlib import Path
import subprocess, tempfile, shutil, sys, os, argparse, json
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from gradle_libs import gson_jar
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
SOURCES = ['cn/jstxjf_/rte/util/LegacyObjPositions.java']
TESTS = ['LegacyObjPositionsTest']
gson = gson_jar()
here = Path(__file__).parent
parser = argparse.ArgumentParser()
parser.add_argument('--local-properties', type=Path,
                    help='Optional authorized local legacy model-properties JSON; no asset is copied or downloaded.')
args = parser.parse_args()
samples = []
if args.local_properties:
    data = json.loads(args.local_properties.read_text(encoding='utf-8-sig'))
    for part in data.get('parts', []):
        excluded = {item.strip() for item in str(part.get('blacklisted_cars', '')).split(',')}
        if part.get('mirror', False) or not {'1', '-1'}.issubset(excluded):
            continue
        for position in part.get('positions', []):
            if isinstance(position, list) and len(position) >= 2 and position[1] != 0:
                samples.append(f'{float(position[0])},{float(position[1])}')
    if not samples:
        raise SystemExit('No non-mirrored middle-only placement with nonzero longitudinal offset found')
with tempfile.TemporaryDirectory(prefix='rte-legacy-obj-positions-') as tmp:
    root = Path(tmp)
    files = []
    for source in SOURCES:
        target = root / source
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(main / source, target)
        files.append(str(target))
    for test in TESTS:
        target = root / (test + '.java')
        shutil.copyfile(here / (test + '.java'), target)
        files.append(str(target))
    out = root / 'out'
    classpath = str(gson)
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-cp', classpath, '-d', str(out)] + files, check=True)
    failed = False
    for test in TESTS:
        failed |= subprocess.run(['java', '-cp', str(out) + os.pathsep + classpath, test] + samples).returncode != 0
    sys.exit(1 if failed else 0)
