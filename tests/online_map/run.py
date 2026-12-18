"""Run the online map unit tests: pure Java core classes and browser-side modules."""
from pathlib import Path
import subprocess, tempfile, sys, os
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from gradle_libs import mtr_jar

repo = Path(__file__).resolve().parents[2]
here = Path(__file__).resolve().parent
jar = mtr_jar()
core = repo / 'common/src/main/java/cn/jstxjf_/rte/web/core'

with tempfile.TemporaryDirectory(prefix='rte-online-map-test-') as tmp:
    out = Path(tmp) / 'out'
    sources = sorted(core.rglob('*.java')) + sorted((here / 'java').glob('*.java'))
    args = Path(tmp) / 'sources.txt'
    args.write_text('\n'.join('"' + s.as_posix() + '"' for s in sources), encoding='utf-8')
    cp = os.pathsep.join([str(out), str(jar)])
    subprocess.run(['javac', '-proc:none', '--release', '17', '-encoding', 'UTF-8', '-cp', str(jar), '-d', str(out), '@' + str(args)], check=True)
    for test in sorted((here / 'java').glob('*Test.java')):
        print('==', test.stem, flush=True)
        subprocess.run(['java', '-ea', '-cp', cp, test.stem], check=True)

web_tests = sorted((here / 'web').glob('*.test.mjs'))
if web_tests:
    subprocess.run(['node', '--test', *map(str, web_tests)], check=True)
print('online map tests passed')
