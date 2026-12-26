import sys
from pathlib import Path

repo = Path(__file__).resolve().parents[2]
shared = repo / 'common/src/main/java'
overlay = repo / 'common/src/mc12101/java'
DISABLED = set((Path(__file__).parent / 'disabled.txt').read_text(encoding='utf-8').split())

empty = {path.relative_to(overlay).as_posix() for path in overlay.rglob('*.java') if not path.read_text(encoding='utf-8').strip()}
unexpected = sorted(empty - DISABLED)
stale = sorted(DISABLED - empty)
for name in unexpected:
    print('FAIL empty 1.21.1 overlay disables', name)
for name in stale:
    print('FAIL no longer empty, remove from disabled.txt:', name)
if unexpected or stale:
    sys.exit(1)
print('version overlays OK,', len(empty), 'classes disabled on 1.21.1')
