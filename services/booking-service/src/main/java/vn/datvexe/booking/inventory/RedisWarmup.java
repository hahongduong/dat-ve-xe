package vn.datvexe.booking.inventory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.datvexe.booking.domain.Repositories.TripInventoryRepo;
import vn.datvexe.booking.domain.Repositories.TripSeatRepo;

import java.time.Instant;

/** Redis la cache: khoi dong lai thi nap lai "sold" tu MySQL cho cac chuyen sap chay. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisWarmup {
    private final TripInventoryRepo inventories;
    private final TripSeatRepo seats;
    private final SeatHoldStore holds;

    @EventListener(ApplicationReadyEvent.class)
    public void warmup() {
        int n = 0;
        for (var t : inventories.findByDepartureTimeAfter(Instant.now())) {
            for (Object[] row : seats.soldSeats(t.getTripId())) {
                holds.restoreSold(t.getTripId(), ((Number) row[0]).intValue(), ((Number) row[1]).longValue());
                n++;
            }
        }
        log.info("Da nap {} ghe da ban tu MySQL vao Redis", n);
    }
}
