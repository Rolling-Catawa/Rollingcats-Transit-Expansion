import argparse
import os
import platform
import shutil
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

INCLUDES = [
    'imgui',
    'imnodes',
    'imgui-node-editor',
    'imguizmo',
    'implot',
    'ImGuiColorTextEdit',
    'ImGuiFileDialog',
    'imgui_club/imgui_memory_editor',
    'imgui-knobs',
]

GENERATOR = '''
import com.badlogic.gdx.jnigen.NativeCodeGenerator;

public class Gen {
    public static void main(String[] args) throws Exception {
        new NativeCodeGenerator().generate(args[0], args[1], args[2]);
    }
}
'''

API_LEVEL = 21
TARGETS = {
    'arm64-v8a': ('aarch64', 'android-arm64'),
    'x86_64': ('x86_64', 'android-x86_64'),
}


def host_tag():
    system = platform.system()
    if system == 'Windows':
        return 'windows-x86_64', '.exe'
    if system == 'Darwin':
        return 'darwin-x86_64', ''
    return 'linux-x86_64', ''


def run(command, **kwargs):
    subprocess.run([str(part) for part in command], check=True, **kwargs)


def generate_jni(imgui_java, jnigen, javaparser, work):
    sources = imgui_java / 'imgui-binding/src/main/java'
    classes = work / 'classes'
    tool = work / 'tool'
    jni = work / 'jni'
    for directory in (classes, tool, jni):
        directory.mkdir(parents=True)
    source_list = work / 'sources.txt'
    source_list.write_text('\n'.join(path.as_posix() for path in sources.rglob('*.java')), encoding='utf-8')
    run(['javac', '--release', '8', '-nowarn', '-encoding', 'UTF-8', '-d', classes, '@' + str(source_list)])
    (tool / 'Gen.java').write_text(GENERATOR, encoding='utf-8')
    classpath = os.pathsep.join([str(jnigen), str(javaparser)])
    run(['javac', '-cp', classpath, '-d', tool, tool / 'Gen.java'])
    run(['java', '-cp', os.pathsep.join([str(tool), classpath]), 'Gen', sources, classes, jni], stdout=subprocess.DEVNULL)
    return jni


def copy_sources(imgui_java, jni):
    include = imgui_java / 'include'
    for name in INCLUDES:
        for path in (include / name).iterdir():
            if path.is_file() and path.suffix in ('.h', '.cpp', '.inl'):
                shutil.copyfile(path, jni / path.name)
    shutil.copytree(imgui_java / 'imgui-binding/src/main/native', jni, dirs_exist_ok=True)


def build(jni, ndk, work, target_triple, output):
    tag, suffix = host_tag()
    compiler = ndk / 'toolchains/llvm/prebuilt' / tag / 'bin' / ('clang++' + suffix)
    objects = work / 'obj'
    objects.mkdir()
    sources = sorted(jni.rglob('*.cpp'))

    def compile_one(source):
        target = objects / (source.stem + '.o')
        run([compiler, '--target=' + target_triple, '-c', '-O2', '-fPIC', '-fmessage-length=0', '-std=c++14', '-w',
             '-DJNI_VERSION_1_8=0x00010008', '-I.', source.relative_to(jni), '-o', target], cwd=jni)
        return target

    with ThreadPoolExecutor(max_workers=os.cpu_count() or 4) as pool:
        built = list(pool.map(compile_one, sources))
    output.parent.mkdir(parents=True, exist_ok=True)
    run([compiler, '--target=' + target_triple, '-shared', '-static-libstdc++', '-Wl,-z,max-page-size=16384',
         '-Wl,--gc-sections', '-Wl,-s', '-o', output] + built + ['-llog', '-lm'])


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--imgui-java', required=True, type=Path)
    parser.add_argument('--ndk', required=True, type=Path)
    parser.add_argument('--jnigen', required=True, type=Path)
    parser.add_argument('--javaparser', required=True, type=Path)
    parser.add_argument('--abi', choices=TARGETS, default='arm64-v8a')
    parser.add_argument('--output', type=Path)
    args = parser.parse_args()
    arch, folder = TARGETS[args.abi]
    target = f'{arch}-linux-android{API_LEVEL}'
    base = Path(__file__).resolve().parents[1] / 'common/src/main/resources/rte/natives'
    output = args.output or base / folder / 'libimgui-java64.so'
    if not (args.imgui_java / 'include/imgui/imgui.h').is_file():
        sys.exit('imgui-java checkout is missing its submodules; clone v1.86.12 with --recursive')
    with tempfile.TemporaryDirectory(prefix='rte-imgui-android-') as temporary:
        work = Path(temporary)
        jni = generate_jni(args.imgui_java.resolve(), args.jnigen.resolve(), args.javaparser.resolve(), work)
        copy_sources(args.imgui_java.resolve(), jni)
        shutil.copyfile(args.imgui_java / 'imgui-binding/src/main/native/imconfig.h', jni / 'imconfig.h')
        build(jni, args.ndk.resolve(), work, target, output.resolve())
    print(output)


if __name__ == '__main__':
    main()
