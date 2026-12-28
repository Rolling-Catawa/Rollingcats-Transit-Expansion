"""Verify the movement hook against already cached, remapped local MTR jars; no Gradle/game."""
import re
import subprocess
from pathlib import Path

repo = Path(__file__).resolve().parents[2]
cache = repo / ".gradle/loom-cache/remapped_mods/remapped/local/mtr"
source = (repo / "common/src/main/java/cn/jstxjf_/rte/mixin/GangwayMovementMixin.java").read_text(encoding="utf-8")
targets = set(re.findall(r'"(lambda\$render\$\d+)"', source))
redirect = re.search(r'target = "(L[^"]+;movePlayer\([^"]+\)V)"', source)
if not redirect:
    raise AssertionError("No movement redirect descriptor")
expected = redirect.group(1).replace(";", ".", 1).lstrip("L")
expected = expected.replace(".movePlayer(", ".movePlayer:(")
jars = sorted(cache.rglob("MTR-fabric-*.jar"))
versions = {"1.19.2": "-1.19.2", "1.20.1": "-4.0.5.jar", "1.20.4": "-1.20.4", "1.21.1": "-1.21.1"}
checked = 0
for mc, suffix in versions.items():
    jar = next((p for p in jars if suffix in p.name), None)
    if jar is None:
        print(mc, "SKIP (no cached local dependency)")
        continue
    modern = mc == "1.21.1"
    package = "org.mtr" if modern else "org.mtr.mod"
    method = expected.replace("org/mtr/mod/", "org/mtr/") if modern else expected
    render = subprocess.run(["javap", "-classpath", str(jar), "-p", "-c", package+".render.RenderVehicles"],
                            capture_output=True, text=True, check=True).stdout
    owner, matches = None, []
    for line in render.splitlines():
        header = re.match(r'^  (?:private|public|protected).*? (\w+\$render\$\d+)\(', line)
        if header:
            owner = header.group(1)
        elif re.match(r'^  (?:private|public|protected).*\(', line):
            owner = None
        if "VehicleRidingMovement.movePlayer:" in line:
            if method not in line:
                raise AssertionError(f"{mc}: unexpected movement invocation descriptor")
            matches.append(owner)
    if not matches or not all(name in targets for name in matches):
        raise AssertionError(f"{mc}: uncovered movement hook {matches}")
    movement = subprocess.run(["javap", "-classpath", str(jar), "-p", package+".client.VehicleRidingMovement"],
                              capture_output=True, text=True, check=True).stdout
    for field in ("boolean isOnGangway;", "long ridingVehicleId;", "int ridingVehicleCarNumber;"):
        if field not in movement:
            raise AssertionError(f"{mc}: missing accessor field {field}")
    print(mc, "PASS", ", ".join(matches))
    checked += 1
if not checked:
    print("No local MTR jars; static target verification skipped")