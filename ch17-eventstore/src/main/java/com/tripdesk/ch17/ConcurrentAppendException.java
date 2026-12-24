package com.tripdesk.ch17;

public class ConcurrentAppendException extends RuntimeException {
    public ConcurrentAppendException(String stream, int expected) {
        super("stream " + stream + " moved past version " + expected);
    }
}
