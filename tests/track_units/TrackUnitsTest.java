import cn.jstxjf_.rte.util.TrackUnits;

public class TrackUnitsTest {

    public static void main(String[] args) {
        near(1.1457628, TrackUnits.degreesFromPermille(20), 1E-6, "20 permille in degrees");
        near(20, TrackUnits.permilleFromDegrees(TrackUnits.degreesFromPermille(20)), 1E-9, "round trip of a grade");
        near(-35, TrackUnits.permilleFromDegrees(TrackUnits.degreesFromPermille(-35)), 1E-9, "round trip of a descent");
        same(Double.isNaN(TrackUnits.permilleFromDegrees(90)), "vertical pitch has no grade");
        same(Double.isNaN(TrackUnits.permilleFromDegrees(-120)), "inverted pitch has no grade");
        text("1\u00B08\u203245\u2033", TrackUnits.degreesMinutesSeconds(TrackUnits.degreesFromPermille(20)), "20 permille");
        text("-1\u00B08\u203245\u2033", TrackUnits.degreesMinutesSeconds(TrackUnits.degreesFromPermille(-20)), "-20 permille");
        text("2\u00B00\u20320\u2033", TrackUnits.degreesMinutesSeconds(1.99999), "seconds carry over");
        text("0\u00B00\u20320\u2033", TrackUnits.degreesMinutesSeconds(-1E-9), "no negative zero");
        near(15, TrackUnits.cantCentimetres(Math.asin(0.1)), 1E-9, "cant of a roll angle");
        near(Math.asin(0.1), TrackUnits.rollFromCant(15), 1E-12, "roll angle of a cant");
        near(-Math.asin(0.1), TrackUnits.rollFromCant(-15), 1E-12, "cant to the other side");
        near(Math.PI / 2, TrackUnits.rollFromCant(1000), 1E-12, "cant is limited to the rail spacing");
        System.out.println("TrackUnits PASS");
    }

    private static void near(double expected, double actual, double tolerance, String name) {
        if (!(Math.abs(expected - actual) <= tolerance)) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void text(String expected, String actual, String name) {
        if (!expected.equals(actual)) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void same(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
