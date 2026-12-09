package cn.jstxjf_.rte.consist;

import java.util.List;

public interface TrackGraph {

    double length(String segment);

    List<Link> links(String segment, boolean atEnd);

    default Link next(String segment, boolean atEnd) {
        final List<Link> links = links(segment, atEnd);
        return links.isEmpty() ? null : links.get(0);
    }

    default double grade(String segment, double offset, boolean forward) {
        return 0;
    }

    default double radius(String segment, double offset) {
        return Double.POSITIVE_INFINITY;
    }

    record Link(String segment, boolean enterAtStart) {
    }
}
