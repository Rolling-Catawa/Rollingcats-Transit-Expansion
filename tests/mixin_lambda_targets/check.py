import re, subprocess, sys, zipfile
from functools import lru_cache
from pathlib import Path

repo = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(repo / 'tests'))
from gradle_libs import REMAPPED

cache = repo / '.gradle'
artifacts = {}
for root in (cache, *sorted(cache.glob('matrix-cache-*'))):
    for p in (root / REMAPPED).glob('MTR-*/*/*.jar'):
        if not p.name.endswith('-sources.jar'):
            artifacts.setdefault(p.name, p)
jars = sorted(artifacts.values())
if not jars:
    print('MixinLambdaTargets SKIPPED (no remapped MTR jars in the gradle cache)')
    sys.exit(0)

@lru_cache(None)
def mixin_sources(minecraft):
    roots = [repo / 'common/src/main/java']
    if minecraft == '1.21.1':
        roots.append(repo / 'common/src/mc12101/java')
    files = {}
    for root in roots:
        for f in root.rglob('*Mixin.java'):
            files[f.relative_to(root)] = f
    return files

@lru_cache(None)
def class_methods(jar, cls):
    entry = cls.replace('.', '/') + '.class'
    with zipfile.ZipFile(jar) as z:
        if entry not in z.NameToInfo:
            return None
    simple = cls.split('.')[-1]
    text = subprocess.run(['javap', '-p', '-s', '-c', '-classpath', str(jar), cls],
                          capture_output=True, encoding='utf-8', errors='replace', check=True).stdout
    result, current = {}, None
    for line in text.splitlines():
        header = re.match(r'  \S.*? ([\w$]+)\((.*)\);$', line)
        if header and not line.startswith('    '):
            current = {'name': header.group(1), 'static': ' static ' in line, 'params': [p.split('.')[-1].split('$')[-1] for p in header.group(2).split(', ') if p], 'desc': None, 'calls': set(), 'ints': set()}
            continue
        descriptor = re.match(r'    descriptor: (\S+)', line)
        if descriptor and current and current['desc'] is None:
            current['desc'] = descriptor.group(1)
            result.setdefault(current['name'], []).append(current)
            continue
        if not current:
            continue
        call = re.search(r'(?:Method|InterfaceMethod) (?:([\w/$]+)\.)?"?(<?\w+>?)"?:', line)
        if call:
            owner = (call.group(1) or simple).split('/')[-1]
            current['calls'].add(owner + '.' + call.group(2))
        constant = re.search(r'(?:bipush|sipush|iconst_)\s*(m1|-?\d+)?', line)
        if constant:
            value = constant.group(1)
            if value is None:
                value = re.search(r'iconst_(m1|\d)', line).group(1)
            current['ints'].add(-1 if value == 'm1' else int(value))
    return result

def split_params(text):
    depth, part, parts = 0, '', []
    for ch in text:
        depth += ch == '<'
        depth -= ch == '>'
        if ch == ',' and depth == 0:
            parts.append(part)
            part = ''
        else:
            part += ch
    if part.strip():
        parts.append(part)
    types = []
    for p in parts:
        p = re.sub(r'<.*>', '', p.strip()).replace('final ', '')
        types.append(p.rsplit(' ', 1)[0].split('.')[-1])
    return types

failures = []
for jar in jars:
    match = re.search(r'-(1\.\d+(?:\.\d+)?)\.jar$', jar.name)
    minecraft = match.group(1) if match else '1.20.1'
    for rel, source in sorted(mixin_sources(minecraft).items()):
        text = source.read_text(encoding='utf-8')
        if 'lambda$' not in text and '_LAMBDA_DESCRIPTOR' not in text:
            continue
        imports = {m.group(1).split('.')[-1]: m.group(1) for m in re.finditer(r'import ([\w.]+);', text)}
        target_class = re.search(r'@Mixin\((?:value\s*=\s*)?\{?\s*([\w.]+)\.class', text)
        if not target_class:
            continue
        methods = class_methods(jar, imports.get(target_class.group(1), target_class.group(1)))
        if methods is None:
            continue
        constants = {name: value for name, value in re.findall(r'String (\w+) = "([^"]*)"', text)}
        for name, value, suffix in re.findall(r'String (\w+) = "([^"]*)" \+ (\w+);', text):
            constants[name] = value + constants.get(suffix, '')
        for block in re.finditer(r'@(Inject|ModifyArg|ModifyConstant|Redirect|ModifyVariable)\((.*?)\)\s*\n\s*(?:private|public)[^(]*\(([^)]*)\)', text, re.S):
            kind, body, handler = block.groups()
            method = re.search(r'method\s*=\s*(\{[^}]*\}|"[^"]*"|\w+)', body)
            if not method:
                continue
            selectors = [constants.get(s.strip('" '), s.strip('" ')) for s in method.group(1).strip('{}').split(',')]
            if method.group(1).endswith('_LAMBDA_DESCRIPTOR'):
                expected = {
                    'SEGMENT': ('lambda$convert$1', 'lambda$convert$2'),
                    'MODEL': ('lambda$convert$2', 'lambda$convert$1'),
                    'PART': ('lambda$processModel$0', 'lambda$processModel$4'),
                }[method.group(1).split('_')[0]]
                matches = [m for overloads in methods.values() for m in overloads if m['desc'] == selectors[0]]
                static = re.search(r'\b(?:private|public) static\b', block.group(0))
                if len(matches) != 1 or matches[0]['name'] not in expected or matches[0]['static'] != bool(static):
                    failures.append(f'{jar.name} {rel.name}: expected one compatible {expected} for {selectors[0]}')
                    continue
                selectors = [matches[0]['name'] + selectors[0]]
            if not any(s.startswith('lambda$') for s in selectors):
                continue
            line = text[:block.start()].count('\n') + 1
            where = f'{jar.name} {rel.name}:{line} @{kind}'
            invoke = re.search(r'target\s*=\s*"L([\w/$]+);([\w<>$]+)', body)
            constant = re.search(r'intValue\s*=\s*(-?\d+)', body)
            handler_types = [t for t in split_params(handler) if not t.startswith('CallbackInfo')]
            hit = False
            for selector in selectors:
                name, _, desc = selector.partition('(')
                for candidate in methods.get(name, []):
                    if desc and candidate['desc'] != '(' + desc:
                        continue
                    if kind == 'Inject':
                        expected = [p.split('$')[-1] for p in candidate['params']]
                        if len(handler_types) != len(expected) or any(h != e and not h.startswith('@Coerce') for h, e in zip(handler_types, expected)):
                            failures.append(f'{where}: handler {handler_types} does not match {name}{expected}, the loader will crash')
                            continue
                    if invoke and invoke.group(1).split('/')[-1].split('$')[-1] + '.' + invoke.group(2) not in candidate['calls']:
                        continue
                    if constant and int(constant.group(1)) not in candidate['ints']:
                        continue
                    hit = True
            if not hit:
                failures.append(f'{where}: no lambda among {selectors} contains the injection point, the fix is silently skipped')

for failure in failures:
    print('FAIL ' + failure)
print(f'MixinLambdaTargets checked {len(jars)} MTR jars ' + (f'{len(failures)} FAILED' if failures else 'OK'))
sys.exit(1 if failures else 0)
