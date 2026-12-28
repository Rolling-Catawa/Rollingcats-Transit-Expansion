from pathlib import Path
import os, subprocess, tempfile
repo = Path(__file__).resolve().parents[2]
main = repo / 'common/src/main/java'
resources = repo / 'common/src/main/resources'
here = Path(__file__).parent
for arch, machine in [('arm64', 183), ('x86_64', 62)]:
    library = resources / f'rte/natives/android-{arch}/libimgui-java64.so'
    binary = library.read_bytes()
    if b'rte-imgui-android-' in binary:
        raise SystemExit(f'Build directory embedded in {library}')
    header = binary[:20]
    if header[:6] != b'\x7fELF\x02\x01' or int.from_bytes(header[18:20], 'little') != machine:
        raise SystemExit(f'Invalid Android {arch} library: {library}')
with tempfile.TemporaryDirectory(prefix='rte-imgui-natives-') as tmp:
    root = Path(tmp)
    sources = [main / 'cn/jstxjf_/rte/gui/imgui/ImGuiNatives.java', here / 'ImGuiNativesTest.java']
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', root, *sources], check=True)
    subprocess.run(['java', '-Djava.io.tmpdir=' + str(root), '-cp', str(root) + os.pathsep + str(resources),
                    'ImGuiNativesTest'], env={**os.environ, 'ANDROID_ROOT': '/system'}, check=True)
