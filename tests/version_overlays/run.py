import sys
import json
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

# A real dedicated-server vehicle snapshot reads the coupling fields.
mixins = json.loads((repo / "common/src/main/resources/rte.mixins.json").read_text(encoding="utf-8"))
assert "VehicleCarAccessor" in mixins["mixins"] and "VehicleCarAccessor" not in mixins["client"], "VehicleCarAccessor must be available on dedicated servers"

for filename, descriptors in (
    ("LegacyEndCarPriorityMixin.java", {"SEGMENT": 3, "PART": 1}),
    ("LegacyObjSegmentReversalMixin.java", {"MODEL": 2}),
    ("LegacyPlugDoorFixMixin.java", {"PART": 2}),
):
    source = (overlay / "cn/jstxjf_/rte/mixin" / filename).read_text(encoding="utf-8")
    for kind, count in descriptors.items():
        key = kind + "_LAMBDA_DESCRIPTOR"
        assert f'String {key} = "(' in source and source.count(f'method = {key},') == count, filename
    assert 'lambda$convert$' not in source and 'lambda$processModel$' not in source, filename
print("1.21.1 legacy mixin descriptor selectors OK")
