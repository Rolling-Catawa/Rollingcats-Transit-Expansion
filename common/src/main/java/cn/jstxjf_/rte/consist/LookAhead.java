package cn.jstxjf_.rte.consist;

public final class LookAhead {

    public static final double MAX_DISTANCE = 2000;
    private static final int MAX_SEGMENTS = 10000;

    private LookAhead() {
    }

    public interface Sources {

        double limitKph(String segment);

        String platform(String segment);
    }

    public record Result(double limitKph, double nextLimitKph, double nextLimitDistance, String platform, double platformDistance) {
    }

    public static Result scan(TrackGraph graph, Sources sources, TrackLocation front, double maxDistance) {
        String segment = front.segment();
        boolean towardEnd = front.forward();
        double offset = front.offset();
        final double limit = sources.limitKph(segment);
        double nextLimit = Double.NaN;
        double nextLimitDistance = Double.NaN;
        String platform = null;
        double platformDistance = Double.NaN;
        double travelled = 0;
        for (int guard = 0; guard < MAX_SEGMENTS; guard++) {
            final double length = graph.length(segment);
            if (guard > 0 && Double.isNaN(nextLimitDistance) && Double.compare(sources.limitKph(segment), limit) != 0) {
                nextLimit = sources.limitKph(segment);
                nextLimitDistance = travelled;
            }
            if (platform == null) {
                final String name = sources.platform(segment);
                final double toMiddle = towardEnd ? length / 2 - offset : offset - length / 2;
                if (name != null && toMiddle > 0 && travelled + toMiddle <= maxDistance) {
                    platform = name;
                    platformDistance = travelled + toMiddle;
                }
            }
            if (platform != null && !Double.isNaN(nextLimitDistance)) {
                break;
            }
            travelled += towardEnd ? length - offset : offset;
            if (travelled > maxDistance) {
                break;
            }
            final TrackGraph.Link link = graph.next(segment, towardEnd);
            if (link == null) {
                break;
            }
            segment = link.segment();
            towardEnd = link.enterAtStart();
            offset = towardEnd ? 0 : graph.length(segment);
        }
        return new Result(limit, nextLimit, nextLimitDistance, platform, platformDistance);
    }
}
