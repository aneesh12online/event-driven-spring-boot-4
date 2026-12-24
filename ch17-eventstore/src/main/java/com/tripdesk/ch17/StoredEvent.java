package com.tripdesk.ch17;

public record StoredEvent(long globalSeq, String streamId, int version,
                          String type, int schema, String data) {
}
