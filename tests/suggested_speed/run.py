from pathlib import Path
import subprocess, tempfile, sys
repo = Path(__file__).resolve().parents[2]
sources = [repo / 'common/src/main/java/cn/jstxjf_/rte/util/SuggestedSpeed.java',
           Path(__file__).parent / 'SuggestedSpeedTest.java']
with tempfile.TemporaryDirectory(prefix='rte-suggested-speed-') as out:
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', out, *map(str, sources)], check=True)
    sys.exit(subprocess.run(['java', '-cp', out, 'SuggestedSpeedTest']).returncode)
