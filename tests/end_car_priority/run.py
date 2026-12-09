from pathlib import Path
import subprocess, tempfile, shutil
repo = Path(__file__).resolve().parents[2]
source = repo / 'common/src/main/java/cn/jstxjf_/rte/util/EndCarFilter.java'
with tempfile.TemporaryDirectory(prefix='rte-end-car-') as tmp:
    root = Path(tmp)
    target = root / 'cn/jstxjf_/rte/util/EndCarFilter.java'
    target.parent.mkdir(parents=True)
    shutil.copyfile(source, target)
    shutil.copyfile(Path(__file__).parent / 'EndCarFilterTest.java', root / 'EndCarFilterTest.java')
    out = root / 'out'
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', str(out), str(target), str(root / 'EndCarFilterTest.java')], check=True)
    subprocess.run(['java', '-cp', str(out), 'EndCarFilterTest'], check=True)
