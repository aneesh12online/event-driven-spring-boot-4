package com.tripdesk.ch10;

import java.util.UUID;

public record Command(UUID sagaId, String action, long amountCents) {

    public String participant() {
        return action.substring(0, action.indexOf('.'));
    }
}
