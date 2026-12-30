from pathlib import Path
import json
import re
import subprocess
import tempfile

here = Path(__file__).resolve().parent
main = here.parents[1] / "common/src/main"
src = main / "java/cn/jstxjf_/rte"
gui = src / "gui/imgui"

def contents(path):
    return path.read_text(encoding="utf-8")

def properties(filename, obj):
    return set(re.findall(obj + r'\.add(?:Property)?\("(\w+)"', contents(src / filename)))

client = properties("ClientConfig.java", "configObject")
dashboard = properties("render/console/DashboardStyle.java", "json")
world = properties("RTEConfig.java", "configObject")
registered = set(re.findall(r'\b[A-Z_]+\("(\w+)"', contents(src / "data/ServerOption.java")))
settings = contents(gui / "ClientSettings.java")
names = set(re.findall(r'"(\w+)"', settings))
missing = (client | dashboard) - names
assert not missing, f"Unindexed client settings: {missing}"
assert registered == world, f"Server option mismatch: {registered ^ world}"
assert "ServerOption.values()" in contents(gui / "ServerConfigPanel.java")
assert "Domain.values()" in settings and ".rivals()" in settings
assert all(group in settings for group in ("eyecandyScreenGroup", "directNodeScreenGroup", "rollAnglesListEntryGroup"))
assert all(field in settings for field in ("entry.min", "entry.max", "entry.step", "entry.modes"))
labels = set(re.findall(r'\b(?:option|toggle|reloadToggle|vehicleToggle|integer|reloadInteger|decimal|sizeChoice)\("(\w+)"', settings))
labels.update("tab." + k for k in re.findall(r'\bpage\("(\w+)"', settings))
labels.update("group." + k for k in re.findall(r'\bgroup\("(\w+)"', settings))
required = {"gui.rte.config.client." + k for k in labels} | {"gui.rte.config.server." + k for k in world}
required.update(re.findall(r'"(key\.rte\.\w+)"', contents(src / "KeyMappings.java")))
required.add("gui.rte.config.client.unavailable")
overlay = main.parent / "mc12101/java/cn/jstxjf_/rte/gui/imgui/ClientOptionSupport.java"
gated = set(re.findall(r'"(\w+)"', contents(overlay)))
assert gated <= client, f"Unrecognized gated options: {gated - client}"
for locale in ("en_us", "zh_cn", "zh_tw", "zh_hk"):
    lang = json.loads(contents(main / f"resources/assets/rte/lang/{locale}.json"))
    for name, value in lang.items():
        if name.startswith("gui.rte.config."):
            assert not re.search(r"%(?![sd]|\d+\$[sd])", value.replace("%%", "")), (locale, name, value)
    assert not required - lang.keys(), f"{locale} missing: {required - lang.keys()}"
with tempfile.TemporaryDirectory(prefix="rte-config-") as tmp:
    subprocess.run(["javac", "--release", "17", "-encoding", "UTF-8", "-d", tmp,
                    str(gui / "ConfigIndex.java"), str(gui / "ClientOptionSupport.java"), str(here / "ConfigIndexTest.java"),
                    str(src / "render/RailReadoutCache.java"), str(here / "RailReadoutTest.java")], check=True)
    subprocess.run(["java", "-cp", tmp, "cn.jstxjf_.rte.render.RailReadoutTest"], check=True)
    subprocess.run(["java", "-cp", tmp, "cn.jstxjf_.rte.gui.imgui.ConfigIndexTest", "legacy"], check=True)
    subprocess.run(["javac", "--release", "17", "-encoding", "UTF-8", "-d", tmp, str(overlay)], check=True)
    subprocess.run(["java", "-cp", tmp, "cn.jstxjf_.rte.gui.imgui.ConfigIndexTest", "12101"], check=True)
print(f"Client: {len(client)}, dashboard: {len(dashboard)}, server: {len(world)}, locales: 4")
