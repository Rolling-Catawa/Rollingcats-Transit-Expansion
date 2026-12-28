from pathlib import Path
import subprocess, tempfile, shutil, sys, os
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from gradle_libs import gson_jar
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
SOURCES = ['cn/jstxjf_/rte/scripting/ScriptClassPolicy.java',
           'cn/jstxjf_/rte/scripting/ScriptConsole.java',
           'cn/jstxjf_/rte/scripting/engine/ScriptBackend.java',
           'cn/jstxjf_/rte/scripting/engine/RhinoScriptBackend.java']
TESTS = ['ScriptClassPolicyTest', 'RhinoProxySandboxTest']
cache = Path.home() / '.gradle/caches/modules-2/files-2.1'
gson = gson_jar()
rhino = next(p for p in (cache / 'org.mozilla/rhino/1.7.15').glob('*/rhino-1.7.15.jar'))
here = Path(__file__).parent
with tempfile.TemporaryDirectory(prefix='rte-script-sandbox-') as tmp:
    root = Path(tmp)
    files = []
    for source in SOURCES:
        target = root / source
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(main / source, target)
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
    classpath = os.pathsep.join([str(gson), str(rhino)])
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-cp', classpath, '-d', str(out)] + files, check=True)
    failed = False
    for test in TESTS:
        failed |= subprocess.run(['java', '-cp', str(out) + os.pathsep + classpath, test]).returncode != 0
    sys.exit(1 if failed else 0)
