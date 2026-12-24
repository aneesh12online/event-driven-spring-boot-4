package com.tripdesk.ch13;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read side: shaped for one screen, with no business rules. */
@Service
public class TripQueries {

    public record CitySummary(String city, long trips, long totalCents) {
    }

    private final JdbcClient jdbc;

    TripQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<CitySummary> revenueByCity() {
        return jdbc.sql("select city, trips, total_cents from city_summary order by city")
                .query((rs, n) -> new CitySummary(rs.getString(1), rs.getLong(2),
                        rs.getLong(3)))
                .list();
    }
}
