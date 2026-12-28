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

# The Fabric and NeoForge artifacts have different lambda names for the same
# signatures; every injection must match the descriptor and both loader aliases.
for filename, pairs in (
    ("LegacyEndCarPriorityMixin.java", (("SEGMENT_LAMBDA_1", "SEGMENT_LAMBDA_2", "lambda$convert$1", "lambda$convert$2", "SEGMENT_LAMBDA_DESCRIPTOR", 3), ("PART_LAMBDA_0", "PART_LAMBDA_4", "lambda$processModel$0", "lambda$processModel$4", "PART_LAMBDA_DESCRIPTOR", 1))),
    ("LegacyObjSegmentReversalMixin.java", (("MODEL_LAMBDA_2", "MODEL_LAMBDA_1", "lambda$convert$2", "lambda$convert$1", "MODEL_LAMBDA_DESCRIPTOR", 2),)),
    ("LegacyPlugDoorFixMixin.java", (("PART_LAMBDA_0", "PART_LAMBDA_4", "lambda$processModel$0", "lambda$processModel$4", "PART_LAMBDA_DESCRIPTOR", 2),)),
):
    source = (overlay / "cn/jstxjf_/rte/mixin" / filename).read_text(encoding="utf-8")
    for first, second, first_lambda, second_lambda, descriptor, count in pairs:
        assert f'{first} = "{first_lambda}" + {descriptor};' in source, filename
        assert f'{second} = "{second_lambda}" + {descriptor};' in source, filename
        assert source.count("method = {" + first + ", " + second + "}") == count, filename
print("1.21.1 legacy mixin loader aliases OK")
