package cn.jstxjf_.rte.data;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

public final class GangwayMovementFrame {
    private long vehicle;
    private int previousCar;
    private LongConsumer previousMove;
    private int nextCar = -1;

    public void reset() {
        vehicle = 0;
        previousMove = null;
        nextCar = -1;
    }

    public void move(long elapsed, long id, int car, boolean connected, LongSupplier ridingVehicle,
                     IntSupplier ridingCar, BooleanSupplier onGangway, LongConsumer movement) {
        if (vehicle != id) {
            reset();
            vehicle = id;
        }
        final int before = ridingCar.getAsInt();
        final boolean crossing = onGangway.getAsBoolean();
        if (before != car) {
            if (crossing && car == before - 1) {
                previousCar = car;
                previousMove = movement;
            }
            movement.accept(elapsed);
            return;
        }

        final boolean alreadyMoved = nextCar == car && crossing;
        nextCar = -1;
        movement.accept(alreadyMoved ? 0 : elapsed);
        if (ridingVehicle.getAsLong() != id || crossing == onGangway.getAsBoolean()) {
            return;
        }

        final int after = ridingCar.getAsInt();
        if (after == car + 1) {
            nextCar = after;
        } else if (after == car - 1 && previousMove != null && previousCar == after) {
            previousMove.accept(0);
        } else if (after == car && (crossing || connected)) {
            movement.accept(0);
        }
    }
}
