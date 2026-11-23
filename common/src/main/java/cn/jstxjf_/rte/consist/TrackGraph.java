package cn.jstxjf_.rte.consist;

import java.util.List;

public interface TrackGraph {

    double length(String segment);

    List<Link> links(String segment, boolean atEnd);

    record Link(String segment, boolean enterAtStart) {
    }
}
