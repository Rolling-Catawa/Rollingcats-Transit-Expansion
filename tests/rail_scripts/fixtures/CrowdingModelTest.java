import cn.jstxjf_.rte.util.CrowdingModel;

public class CrowdingModelTest {

    private static final long MORNING_PEAK = 2000;
    private static final long NIGHT = 21000;

    public static void main(String[] args) {
        check(CrowdingModel.load(42, 3, 2, 6, MORNING_PEAK, 0, 20) == CrowdingModel.load(42, 3, 2, 6, MORNING_PEAK, 0, 20), "the same train, stop, car and time always give the same load");

        double peak = 0;
        double night = 0;
        double middle = 0;
        double end = 0;
        int changed = 0;
        final int trains = 400;
        for (long id = 1; id <= trains; id++) {
            for (int car = 0; car < 8; car++) {
                final double value = CrowdingModel.load(id, 2, car, 8, MORNING_PEAK, 0, 20);
                check(value >= 0 && value <= CrowdingModel.MAX_LOAD, "loads stay between empty and crush load");
                check(CrowdingModel.load(id, 2, car, 8, NIGHT, 0, 20) >= 0, "night loads are never negative");
            }
            peak += CrowdingModel.load(id, 2, 3, 8, MORNING_PEAK, 0, 20);
            night += CrowdingModel.load(id, 2, 3, 8, NIGHT, 0, 20);
            middle += CrowdingModel.load(id, 5, 4, 8, MORNING_PEAK, 0, 20);
            end += CrowdingModel.load(id, 5, 0, 8, MORNING_PEAK, 0, 20);
            if (CrowdingModel.load(id, 4, 3, 8, MORNING_PEAK, 0, 20) != CrowdingModel.load(id, 5, 3, 8, MORNING_PEAK, 0, 20)) {
                changed++;
            }
        }
        check(peak / trains > night / trains + 0.3, "the morning peak is clearly busier than the middle of the night");
        check(middle / trains > end / trains, "middle cars are busier than end cars");
        check(changed > trains * 9 / 10, "the load changes after people board and alight at a stop");
        check(CrowdingModel.load(7, 1, 0, 1, MORNING_PEAK, 0, 20) >= 0, "a single car train works");

        check(CrowdingModel.load(9, 1, 0, 4, NIGHT, 3, 20) > CrowdingModel.load(9, 1, 0, 4, NIGHT, 0, 20), "players riding in a car add to its load");

        check(CrowdingModel.level(0.1) == 0, "below 40 percent is comfortable");
        check(CrowdingModel.level(0.5) == 1, "40 to 70 percent is moderate");
        check(CrowdingModel.level(0.8) == 2, "70 to 95 percent is busy");
        check(CrowdingModel.level(1.1) == 3, "95 percent and above is crowded");
        System.out.println("CrowdingModelTest passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
