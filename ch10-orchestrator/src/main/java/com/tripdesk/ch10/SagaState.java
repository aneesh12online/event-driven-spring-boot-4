package com.tripdesk.ch10;

public enum SagaState {
    RESERVING_FLIGHT, RESERVING_HOTEL, CHARGING_CARD,
    CANCELLING_HOTEL, CANCELLING_FLIGHT,
    COMPLETED, ABORTED;

    public boolean finished() {
        return this == COMPLETED || this == ABORTED;
    }
}
