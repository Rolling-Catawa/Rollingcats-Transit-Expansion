import cn.jstxjf_.rte.util.EndCarFilter;

public final class EndCarFilterTest {

    private static int failures;

    public static void main(String[] args) {
        headCarIgnoresFarTailNumberWhenHeadIsClaimed();
        tailCarIgnoresFarHeadNumberWhenTailIsClaimed();
        unclaimedEndsKeepVanillaMatching();
        singleCarMatchesBothEnds();
        middleCarsAreUnaffected();
        moduloFiltersAreUnaffected();
        emptyAndMalformedFiltersMatchVanilla();
        claimsDetectsExactCarNumbers();
        if (failures > 0) {
            System.out.println(failures + " FAILED");
            System.exit(1);
        }
        System.out.println("EndCarFilterTest OK");
    }

    private static void headCarIgnoresFarTailNumberWhenHeadIsClaimed() {
        check("2-car head ignores -2", 0, EndCarFilter.strength(split("-2"), 0, 2, true, true));
        check("2-car head keeps 1", 3, EndCarFilter.strength(split("1"), 0, 2, true, true));
        check("4-car head ignores -4", 0, EndCarFilter.strength(split("-4"), 0, 4, true, false));
        check("2-car head keeps 1 in mixed list", 3, EndCarFilter.strength(split("-2,1"), 0, 2, true, true));
    }

    private static void tailCarIgnoresFarHeadNumberWhenTailIsClaimed() {
        check("2-car tail ignores 2", 0, EndCarFilter.strength(split("2"), 1, 2, true, true));
        check("2-car tail keeps -1", 3, EndCarFilter.strength(split("-1"), 1, 2, true, true));
        check("5-car tail ignores 5", 0, EndCarFilter.strength(split("5"), 4, 5, false, true));
    }

    private static void unclaimedEndsKeepVanillaMatching() {
        check("unclaimed head keeps -2", 3, EndCarFilter.strength(split("-2"), 0, 2, false, true));
        check("unclaimed tail keeps 2", 3, EndCarFilter.strength(split("2"), 1, 2, true, false));
    }

    private static void singleCarMatchesBothEnds() {
        check("1-car matches 1", 3, EndCarFilter.strength(split("1"), 0, 1, true, true));
        check("1-car matches -1", 3, EndCarFilter.strength(split("-1"), 0, 1, true, true));
    }

    private static void middleCarsAreUnaffected() {
        check("3-car middle matches 2", 3, EndCarFilter.strength(split("2"), 1, 3, true, true));
        check("3-car middle matches -2", 3, EndCarFilter.strength(split("-2"), 1, 3, true, true));
    }

    private static void moduloFiltersAreUnaffected() {
        check("head %1", 2, EndCarFilter.strength(split("%1"), 0, 2, true, true));
        check("tail %2", 2, EndCarFilter.strength(split("%2"), 1, 2, true, true));
        check("head %2+1", 2, EndCarFilter.strength(split("%2+1"), 0, 2, true, true));
    }

    private static void emptyAndMalformedFiltersMatchVanilla() {
        check("empty string", 0, EndCarFilter.strength(split(""), 0, 2, true, true));
        check("zero-length array", 1, EndCarFilter.strength(new String[0], 0, 2, true, true));
        check("space padded number", 0, EndCarFilter.strength(split(" 1"), 0, 2, true, true));
        check("garbage", 0, EndCarFilter.strength(split("abc,%x"), 0, 2, true, true));
    }

    private static void claimsDetectsExactCarNumbers() {
        checkTrue("1 in 1,3", EndCarFilter.claims("1,3", 1));
        checkTrue("-1 in -1", EndCarFilter.claims("-1", -1));
        checkFalse("%1 is not 1", EndCarFilter.claims("%1", 1));
        checkFalse("-1 is not 1", EndCarFilter.claims("-1,2", 1));
        checkFalse("null", EndCarFilter.claims(null, 1));
    }

    private static String[] split(String value) {
        return value.split(",");
    }

    private static void check(String name, int expected, int actual) {
        if (expected != actual) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        }
    }

    private static void checkTrue(String name, boolean value) {
        check(name, 1, value ? 1 : 0);
    }

    private static void checkFalse(String name, boolean value) {
        check(name, 0, value ? 1 : 0);
    }
}
