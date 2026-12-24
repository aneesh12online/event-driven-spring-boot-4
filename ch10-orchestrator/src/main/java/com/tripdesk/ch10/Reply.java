package com.tripdesk.ch10;

import java.util.UUID;

public record Reply(UUID sagaId, String step, Outcome outcome) {

    public enum Outcome { OK, FAILED, TIMED_OUT }
}
