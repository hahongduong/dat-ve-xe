package vn.datvexe.realtime.relay;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.datvexe.common.event.Events;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GOM BATCH: luc mo ban, 1 chuyen co the co hang tram thay doi ghe/giay x hang nghin nguoi dang xem.
 * Thay vi day tung thay doi, gom theo chuyen va gui 1 ban tin moi 200ms (chi giu trang thai MOI NHAT cua moi ghe).
 * => so ban tin gui ra giam tu (so thay doi x so nguoi xem) xuong (5/giay x so nguoi xem).
 */
@Component
@RequiredArgsConstructor
public class SeatUpdateBatcher {
    private final SimpMessagingTemplate ws;
    private final Map<Long, Map<Integer, Events.SeatState>> pending = new ConcurrentHashMap<>();

    public record SeatBatch(long tripId, List<Events.SeatState> seats) {}

    public void add(Events.SeatMapChanged e) {
        Map<Integer, Events.SeatState> m = pending.computeIfAbsent(e.tripId(), k -> new ConcurrentHashMap<>());
        e.seats().forEach(s -> m.put(s.seatNo(), s));
    }

    @Scheduled(fixedDelayString = "${app.realtime.seat-flush-ms:200}")
    public void flush() {
        for (Long tripId : List.copyOf(pending.keySet())) {
            Map<Integer, Events.SeatState> m = pending.remove(tripId);
            if (m != null && !m.isEmpty()) {
                ws.convertAndSend("/topic/trips/" + tripId + "/seats", new SeatBatch(tripId, new ArrayList<>(m.values())));
            }
        }
    }

    int pendingTrips() { return pending.size(); }
}
