package com.tripdesk.ch13;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/** API composition: ask several services at once and tolerate a slow one. */
@Component
public class TripComposer {

    public record Trip(String flight, String hotel) {
    }

    private final ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor();

    public Trip compose(Supplier<String> flight, Supplier<String> hotel, Duration limit) {
        var f = call(flight, limit);
        var h = call(hotel, limit);
        return new Trip(f.join(), h.join());
    }

    private CompletableFuture<String> call(Supplier<String> source, Duration limit) {
        return CompletableFuture.supplyAsync(source, virtual)
                .completeOnTimeout("unavailable", limit.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionally(error -> "unavailable");
    }
}
