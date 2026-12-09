package cn.jstxjf_.rte.util;

public interface PsdDoorState {

    long rte$lastWriteNanos();

    void rte$markWritten();

    long rte$lastTickNanos();

    void rte$markTicked();
}
