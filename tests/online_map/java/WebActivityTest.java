import cn.jstxjf_.rte.web.core.WebActivity;

public class WebActivityTest {

    public static void main(String[] args) {
        final WebActivity activity = new WebActivity(60_000);
        assert !activity.isActive(1_000) : "nobody has opened the map yet";
        activity.touch(1_000);
        assert activity.isActive(1_000);
        assert activity.isActive(61_000) : "still active at the end of the window";
        assert !activity.isActive(61_001) : "idle after the window";
        activity.touch(70_000);
        activity.touch(69_000);
        assert activity.isActive(130_000) : "an older touch does not shorten the window";
        activity.clear();
        assert !activity.isActive(70_000);
        System.out.println("WebActivityTest OK");
    }
}
