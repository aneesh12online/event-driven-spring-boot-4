package com.tripdesk.ch04;

import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

    public record NewBooking(String traveller, long amountCents) {
    }

    private final BookingService bookings;

    BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @PostMapping("/bookings")
    ResponseEntity<Void> create(@RequestBody NewBooking request) {
        UUID id = bookings.book(request.traveller(), request.amountCents());
        return ResponseEntity.accepted().location(URI.create("/bookings/" + id)).build();
    }
}
