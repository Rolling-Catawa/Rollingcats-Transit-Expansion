from pathlib import Path
import subprocess, tempfile, shutil, sys, os
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
SOURCES = ['cn/jstxjf_/rte/scripting/util/ScriptScreenGate.java']
TESTS = ['ScriptScreenGateTest']
gson = next((Path.home() / '.gradle/caches/modules-2/files-2.1/com.google.code.gson/gson').glob('2.10*/*/gson-2.10*.jar'))
here = Path(__file__).parent
with tempfile.TemporaryDirectory(prefix='rte-script-screen-gate-') as tmp:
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
        failed |= subprocess.run(['java', '-cp', str(out) + os.pathsep + classpath, test]).returncode != 0
    sys.exit(1 if failed else 0)
