from pathlib import Path
import subprocess, tempfile, shutil, sys, os
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from gradle_libs import gson_jar
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
SOURCES = ['cn/jstxjf_/rte/data/GangwayPolicy.java', 'cn/jstxjf_/rte/data/GangwayMovementFrame.java']
TESTS = ['GangwayPolicyTest', 'GangwayMovementFrameTest']
gson = gson_jar()
here = Path(__file__).parent
override = os.environ.get('RTE_GANGWAY_POLICY_SOURCE')
with tempfile.TemporaryDirectory(prefix='rte-gangway-policy-') as tmp:
    root = Path(tmp)
    files = []
    for source in SOURCES:
        target = root / source
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(Path(override) if override and target.name == 'GangwayPolicy.java' else main / source, target)
        files.append(str(target))
    for stub in (here / 'stubs').rglob('*.java'):
        target = root / stub.relative_to(here / 'stubs')
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(stub, target)
        files.append(str(target))
    for test in TESTS:
        target = root / (test + '.java')
        shutil.copyfile(here / (test + '.java'), target)
        files.append(str(target))
    out = root / 'out'
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-cp', str(gson), '-d', str(out)] + files, check=True)
    failed = False
    for test in TESTS:
        failed |= subprocess.run(['java', '-cp', str(out) + os.pathsep + str(gson), test]).returncode != 0
    sys.exit(1 if failed else 0)
