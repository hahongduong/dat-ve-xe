package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.outbox.OutboxWriter;
import vn.datvexe.trip.domain.Repositories.ScheduleRepo;
import vn.datvexe.trip.domain.Repositories.TripRepo;
import vn.datvexe.trip.domain.Schedule;
import vn.datvexe.trip.domain.Trip;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Sinh chuyen tu lich co dinh cho N ngay toi. Idempotent nho UNIQUE(schedule_id, departure_time)
 * + kiem tra exists -> chay lai bao nhieu lan cung khong tao trung.
 * Moi chuyen moi -> ghi su kien TripCreated vao outbox -> booking-service khoi tao kho ghe.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripGenerator {
    private final ScheduleRepo schedules;
    private final TripRepo trips;
    private final OutboxWriter outbox;
    private final org.springframework.transaction.support.TransactionTemplate tx;

    @Value("${app.trip-generation.days-ahead:14}") private int daysAhead;
    @Value("${app.timezone:Asia/Ho_Chi_Minh}") private String timezone;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() { generateAll(); }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")
    public void nightly() { generateAll(); }

    public void generateAll() {
        int created = 0;
        for (Schedule s : schedules.findByActiveTrue()) created += tx.execute(st -> generateFor(s));
        if (created > 0) log.info("Da sinh {} chuyen moi cho {} ngay toi", created, daysAhead);
    }

    /** Phai chay trong transaction (OutboxWriter yeu cau MANDATORY). */
    public int generateFor(Schedule s) {
        ZoneId zone = ZoneId.of(timezone);
        LocalDate today = LocalDate.now(zone);
        int created = 0;
        for (int d = 0; d < daysAhead; d++) {
            Instant dep = today.plusDays(d).atTime(s.getDepartureTime()).atZone(zone).toInstant();
            if (dep.isBefore(Instant.now()) || trips.existsByScheduleIdAndDepartureTime(s.getId(), dep)) continue;
            Trip t = new Trip();
            t.setRoute(s.getRoute());
            t.setBus(s.getBus());
            t.setOperatorId(s.getRoute().getOperatorId());
            t.setScheduleId(s.getId());
            t.setDepartureTime(dep);
            t.setSeatCount(s.getBus().getSeatCount());
            t.setStopCount(s.getRoute().getStops().size());
            trips.save(t);
            outbox.append(Topics.TRIP_CREATED, t.getId(), new Events.TripCreated(Events.newId(), Instant.now(),
                    t.getId(), s.getRoute().getId(), t.getOperatorId(), t.getSeatCount(), t.getStopCount(), dep));
            created++;
        }
        return created;
    }
}
