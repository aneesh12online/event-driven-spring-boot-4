package com.tripdesk.ch14;

import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TripController {

    private final TripReader reader;

    TripController(TripReader reader) {
        this.reader = reader;
    }

    /** minVersion is the version the caller's own write produced. */
    @GetMapping("/trips/{id}")
    ResponseEntity<TripReader.Trip> trip(@PathVariable UUID id,
                                         @RequestParam(defaultValue = "0") long minVersion) {
        return reader.await(id, minVersion, Duration.ofSeconds(2))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.ACCEPTED)
                        .header("Retry-After", "1").build());
    }
}
