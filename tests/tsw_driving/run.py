from pathlib import Path
import subprocess, tempfile, shutil, sys
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
SOURCES = [
    'cn/jstxjf_/rte/physics/Lever.java',
    'cn/jstxjf_/rte/physics/HandleState.java',
    'cn/jstxjf_/rte/physics/BrakeCylinder.java',
    'cn/jstxjf_/rte/physics/HandleControl.java',
    'cn/jstxjf_/rte/physics/LineVoltage.java',
    'cn/jstxjf_/rte/physics/SendThrottle.java',
    'cn/jstxjf_/rte/physics/HudRules.java',
    'cn/jstxjf_/rte/physics/TrainDynamics.java',
    'cn/jstxjf_/rte/consist/ConsistWorld.java',
    'cn/jstxjf_/rte/consist/TrackGraph.java',
    'cn/jstxjf_/rte/consist/TrackLocation.java',
    'cn/jstxjf_/rte/consist/TrackWalker.java',
    'cn/jstxjf_/rte/consist/LookAhead.java',
    'cn/jstxjf_/rte/consist/PartRules.java',
    'cn/jstxjf_/rte/consist/VehicleParts.java',
]
TESTS = [
    'LeverTest',
    'HandleStateTest',
    'BrakeCylinderTest',
    'ConsistHandleTest',
    'HandleControlTest',
    'SendThrottleTest',
    'LookAheadTest',
    'HudRulesTest',
    'PartRulesTest',
    'VehiclePartsTest',
    'LineVoltageTest',
]
here = Path(__file__).parent
with tempfile.TemporaryDirectory(prefix='rte-tsw-driving-') as tmp:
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
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', str(out)] + files, check=True)
    failed = False
    for test in TESTS:
        failed |= subprocess.run(['java', '-cp', str(out), test]).returncode != 0
    sys.exit(1 if failed else 0)
