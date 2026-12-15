package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import vn.datvexe.booking.inventory.SeatHoldStore;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;

import java.time.Instant;
import java.util.List;

/**
 * Phat SeatMapChanged cho realtime-service (so do ghe truc tiep).
 * Gui THANG len Kafka sau commit, KHONG qua outbox: day la du lieu hien thi, mat 1 ban tin khong sai nghiep vu
 * (client tu dong bo lai bang snapshot khi ket noi lai). Doi lai do tre thap hon.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatMapPublisher {
    private final SeatHoldStore holds;
    private final KafkaTemplate<String, String> kafka;

    public void publish(long tripId, List<Integer> seats) {
        AfterCommit.run(() -> {
            try {
                var states = holds.snapshot(tripId, seats).stream()
                        .map(s -> new Events.SeatState(s.seatNo(), s.soldMask(), s.heldMask())).toList();
                kafka.send(Topics.SEAT_MAP_CHANGED, String.valueOf(tripId),
                        EventJson.write(new Events.SeatMapChanged(Events.newId(), Instant.now(), tripId, states)));
            } catch (Exception e) {
                log.warn("Khong phat duoc SeatMapChanged trip {}: {}", tripId, e.getMessage());
            }
        });
    }
}
