import re, sys
from pathlib import Path

repo = Path(__file__).resolve().parents[2]
EXEMPT = {
    'RtePacket': 'base class',
    'PacketGizmoState': 'echoes the packet back to the sender only',
    'PacketScreen': 'echoes the packet back to the sender only',
    'PacketUpdateHoldingItem': 'edits only the brush and task tags of the item in the sender hand',
    'PacketMechanismMessage': 'rate limited and range checked against the mechanism deck',
    'PacketRequestAllRails': 'read only',
    'PacketRequestRailScript': 'read only',
    'PacketRequestRoutePathColors': 'read only',
    'PacketRequestVehicleMarkers': 'read only',
    'PacketRequestVehiclePath': 'read only',
}
CHECK = re.compile(r'RailEditPermission\.(allowed|allowedAt|allowedAll|allowedRail|allowedRailId|allowedRailUpdate)\(|hasPermissions\(')
failures, checked = [], 0
for root in [repo / 'common/src/main/java', repo / 'common/src/mc12101/java']:
    for path in root.rglob('*.java'):
        text = path.read_text(encoding='utf-8', errors='replace')
        if 'void handleServer' not in text:
            continue
        name = path.stem
        checked += 1
        if name in EXEMPT:
            continue
        if not CHECK.search(text):
            failures.append(f'{path.relative_to(repo)}: handleServer has no permission check and no recorded exemption')
for failure in failures:
    print('FAIL ' + failure)
print(f'PacketPermissions checked {checked} server handlers ' + (f'{len(failures)} FAILED' if failures else 'OK'))
sys.exit(1 if failures else 0)
