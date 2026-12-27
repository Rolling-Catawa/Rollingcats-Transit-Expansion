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

# MTR 4.1.0-beta.2 uses distinct static and instance lambda targets. A wrong
# alias can invalidate the entire legacy-resource class at transformation time.
for filename,required,invalid in (
    ("LegacyEndCarPriorityMixin.java", ("SEGMENT_LAMBDA_1", "PART_LAMBDA_0"), ("SEGMENT_LAMBDA_2", "PART_LAMBDA_4")),
    ("LegacyObjSegmentReversalMixin.java", ("MODEL_LAMBDA_2",), ("MODEL_LAMBDA_1",)),
    ("LegacyPlugDoorFixMixin.java", ("PART_LAMBDA_0",), ("PART_LAMBDA_4",)),
):
    source = (overlay / "cn/jstxjf_/rte/mixin" / filename).read_text(encoding="utf-8")
    assert all(name in source for name in required) and all(name not in source for name in invalid), filename
