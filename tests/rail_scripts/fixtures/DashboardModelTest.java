import cn.jstxjf_.rte.physics.DashboardModel;

import java.util.List;

public class DashboardModelTest {

    public static void main(String[] args) {
        final List<String> ladder = DashboardModel.notchLadder();
        check(ladder.size() == 14 && ladder.get(0).equals("P5") && ladder.get(5).equals("N") && ladder.get(12).equals("B7") && ladder.get(13).equals("EB"), "the notch ladder runs from P5 through N to B7 and EB");
        check(DashboardModel.ladderIndex(5) == 0 && DashboardModel.ladderIndex(0) == 5 && DashboardModel.ladderIndex(-7) == 12 && DashboardModel.ladderIndex(-8) == 13, "each notch has its row on the ladder");
        check(DashboardModel.ladderIndex(9) == 0 && DashboardModel.ladderIndex(-20) == 13, "notches beyond the ends stay on the ladder");

        check(DashboardModel.notchFromMtr(0, 7) == 0, "MTR neutral is neutral");
        check(DashboardModel.notchFromMtr(7, 7) == 5 && DashboardModel.notchFromMtr(1, 7) == 1, "MTR power levels spread over P1 to P5");
        check(DashboardModel.notchFromMtr(-7, 7) == -7 && DashboardModel.notchFromMtr(-1, 7) == -1, "MTR brake levels spread over B1 to B7");
        check(DashboardModel.notchFromMtr(-8, 7) == DashboardModel.EMERGENCY, "below the last brake step is emergency");
        check(DashboardModel.notchFromMtr(14, 14) == 5 && DashboardModel.notchFromMtr(-15, 14) == DashboardModel.EMERGENCY, "a larger notch multiplier still maps onto the same ladder");

        check(DashboardModel.scaleMax(0) == 40, "an unknown top speed still gives a usable scale");
        check(DashboardModel.scaleMax(80) == 100 && DashboardModel.scaleMax(81) == 100 && DashboardModel.scaleMax(100) == 120, "the scale leaves headroom and rounds up to twenty");
        check(DashboardModel.fraction(50, 100) == 0.5 && DashboardModel.fraction(150, 100) == 1 && DashboardModel.fraction(-5, 100) == 0, "the speed bar fills in proportion and stays within its ends");

        check(DashboardModel.distance(85.4).equals("85 m") && DashboardModel.distance(1234).equals("1.2 km"), "distances read in metres then kilometres");
        check(DashboardModel.distance(Double.POSITIVE_INFINITY).equals("--"), "an unknown distance reads as dashes");
        System.out.println("DashboardModelTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
