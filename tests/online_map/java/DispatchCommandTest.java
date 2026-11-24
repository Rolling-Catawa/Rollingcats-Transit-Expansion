import cn.jstxjf_.rte.web.core.DispatchCommand;

public class DispatchCommandTest {

    public static void main(String[] args) {
        final DispatchCommand.Result hold = DispatchCommand.parse("{\"action\":\"hold\",\"dimension\":\"minecraft:overworld\",\"target\":\"00000000000000AB\"}");
        check(hold.ok() && hold.command().action() == DispatchCommand.Action.HOLD, "hold parsed");
        check(hold.command().target().equals("00000000000000ab"), "vehicle id lower-cased");
        check(hold.command().vehicleId() == 0xAB, "vehicle id parsed");
        check(DispatchCommand.parse("{\"action\":\"hold\",\"dimension\":\"minecraft:overworld\",\"target\":\"ffffffffffffffff\"}").command().vehicleId() == -1, "unsigned id");
        check(error("not json").equals("bad_request"), "bad json");
        check(error("[1]").equals("bad_request"), "non object");
        check(error("{\"action\":\"explode\"}").equals("unknown_action"), "unknown action");
        check(error("{\"action\":\"hold\",\"dimension\":\"bad dim\",\"target\":\"1\"}").equals("bad_dimension"), "bad dimension");
        check(error("{\"action\":\"hold\",\"dimension\":\"minecraft:overworld\",\"target\":\"xyz\"}").equals("bad_target"), "non hex vehicle");
        check(error("{\"action\":\"hold\",\"dimension\":\"minecraft:overworld\"}").equals("bad_target"), "missing target");
        check(error("{\"action\":\"speed_limit\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\"}").equals("bad_value"), "missing value");
        check(error("{\"action\":\"speed_limit\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":\"60\"}").equals("bad_value"), "string value");
        check(error("{\"action\":\"speed_limit\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":1}").equals("bad_value"), "too slow");
        check(error("{\"action\":\"speed_limit\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":1000}").equals("bad_value"), "too fast");
        final DispatchCommand.Result throwSwitch = DispatchCommand.parse("{\"action\":\"throw_switch\",\"dimension\":\"minecraft:overworld\",\"target\":\"21350,-60,-2997\"}");
        check(throwSwitch.ok() && throwSwitch.command().action() == DispatchCommand.Action.THROW_SWITCH, "a switch is thrown by its node position");
        check(java.util.Arrays.equals(throwSwitch.command().switchNode(), new long[]{21350, -60, -2997}), "the node position is read back as numbers");
        check(!DispatchCommand.parse("{\"action\":\"throw_switch\",\"dimension\":\"minecraft:overworld\",\"target\":\"abc\"}").ok(), "a switch target must be a node position");
        check(DispatchCommand.parse("{\"action\":\"speed_limit\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":60}").ok(), "speed limit ok");
        check(error("{\"action\":\"return_depot\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\"}").equals("confirm_required"), "dangerous needs confirm");
        check(error("{\"action\":\"return_depot\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"confirm\":\"true\"}").equals("confirm_required"), "confirm must be boolean");
        check(DispatchCommand.parse("{\"action\":\"return_depot\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"confirm\":true}").ok(), "confirmed");
        final DispatchCommand.Result block = DispatchCommand.parse("{\"action\":\"block\",\"dimension\":\"minecraft:overworld\",\"target\":\"10-64-5-20-64-5\",\"confirm\":true}");
        check(block.ok() && block.command().target().equals("10-64-5-20-64-5"), "rail id kept");
        check(error("{\"action\":\"block\",\"dimension\":\"minecraft:overworld\",\"target\":\"<script>\",\"confirm\":true}").equals("bad_target"), "rail id sanitized");
        final DispatchCommand.Result time = DispatchCommand.parse("{\"action\":\"set_time\",\"value\":12,\"confirm\":true}");
        check(time.ok(), "set time without dimension");
        check(error("{\"action\":\"set_time\",\"value\":24,\"confirm\":true}").equals("bad_value"), "hour range");
        check(DispatchCommand.dayTimeTicks(6) == 0, "6am is tick 0");
        check(DispatchCommand.dayTimeTicks(12) == 6000, "noon");
        check(DispatchCommand.dayTimeTicks(0) == 18000, "midnight");
        check(error("{\"action\":\"delay\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":2}").equals("bad_value"), "delay too short");
        check(DispatchCommand.parse("{\"action\":\"delay\",\"dimension\":\"minecraft:overworld\",\"target\":\"1\",\"value\":30}").command().detail().equals("30"), "detail text");
        final DispatchCommand.Result trip = DispatchCommand.parse("{\"action\":\"custom_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"00AB\",\"stops\":[\"0A\",\"0b\"],\"label\":\" 加开\n1 \",\"confirm\":true}");
        check(trip.ok() && trip.command().stops().equals(java.util.List.of("0a", "0b")), "trip stops lower-cased");
        check(trip.command().label().equals("加开1"), "label trimmed and control characters removed " + trip.command().label());
        check(trip.command().stopIds().equals(java.util.List.of(10L, 11L)), "stop ids parsed");
        check(trip.command().detail().equals("加开1 0a>0b"), "trip detail " + trip.command().detail());
        check(error("{\"action\":\"custom_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\"]}").equals("confirm_required"), "launch needs confirm");
        check(DispatchCommand.parse("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\"]}").ok(), "plan needs no confirm");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\"}").equals("bad_stops"), "stops required");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[]}").equals("bad_stops"), "empty stops");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"zz\"]}").equals("bad_stops"), "non hex stop");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\",\"0A\"]}").equals("bad_stops"), "repeated consecutive stop");
        final StringBuilder many = new StringBuilder();
        for (int i = 0; i <= DispatchCommand.MAX_STOPS; i++) {
            many.append(i == 0 ? "" : ",").append('"').append(Integer.toHexString(i + 1)).append('"');
        }
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[" + many + "]}").equals("bad_stops"), "too many stops");
        final String longLabel = "x".repeat(100);
        check(DispatchCommand.parse("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\"],\"label\":\"" + longLabel + "\"}").command().label().length() == DispatchCommand.MAX_LABEL_LENGTH, "label capped");
        final DispatchCommand.Result platformTrip = DispatchCommand.parse("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\",\"0b\"],\"mode\":\"platform\"}");
        check(platformTrip.ok() && platformTrip.command().fromPlatform(), "platform mode parsed");
        check(!trip.command().fromPlatform(), "siding mode is the default");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\"],\"mode\":\"platform\"}").equals("bad_stops"), "platform mode needs two stops");
        check(error("{\"action\":\"plan_trip\",\"dimension\":\"minecraft:overworld\",\"target\":\"ab\",\"stops\":[\"0a\"],\"mode\":\"teleport\"}").equals("bad_mode"), "unknown mode");
        System.out.println("DispatchCommandTest passed");
    }

    private static String error(String body) {
        final DispatchCommand.Result result = DispatchCommand.parse(body);
        check(!result.ok(), "expected failure for " + body);
        return result.error();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
