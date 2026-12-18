from pathlib import Path
import re

REPO = Path(__file__).resolve().parents[1]
MODULES = Path.home() / '.gradle/caches/modules-2/files-2.1'
REMAPPED = 'loom-cache/remapped_mods/remapped/local/mtr'


def version_key(text):
    return tuple(int(part) for part in re.findall(r'\d+', text))


def gson_jar(modules=MODULES):
    jars = [p for p in (modules / 'com.google.code.gson/gson').glob('*/*/gson-*.jar') if p.name == f'gson-{p.parents[1].name}.jar']
    if not jars:
        raise SystemExit(f'No gson jar found under {modules}')
    return max(jars, key=lambda p: version_key(p.parents[1].name))


def mtr_jar(cache=REPO / '.gradle'):
    jars = [p for root in (cache, *cache.glob('matrix-cache-*'))
            for p in (root / REMAPPED).glob('MTR-fabric-*/*/*.jar') if not p.name.endswith('-sources.jar')]
    if not jars:
        raise SystemExit(f'No remapped MTR jar found under {cache}')
    return min(jars, key=lambda p: (p.parent.name != '4.0.5', version_key(p.parent.name)))
