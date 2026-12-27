package cn.jstxjf_.rte.consist;

public record TrackLocation(String segment, double offset, boolean forward) {

    public TrackLocation reversed() {
        return new TrackLocation(segment, offset, !forward);
    }
}
