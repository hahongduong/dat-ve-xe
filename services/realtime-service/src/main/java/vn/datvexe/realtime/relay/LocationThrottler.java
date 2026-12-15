package vn.datvexe.realtime.relay;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.datvexe.common.event.Events;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Moi chuyen chi day vi tri MOI NHAT, toi da 1 lan/giay (GPS den nhanh hon cung bo qua ban cu). */
@Component
@RequiredArgsConstructor
public class LocationThrottler {
    private final SimpMessagingTemplate ws;
    private final Map<Long, Events.VehicleLocation> latest = new ConcurrentHashMap<>();

    public void add(Events.VehicleLocation e) {
        latest.merge(e.tripId(), e, (old, neu) -> neu.occurredAt().isAfter(old.occurredAt()) ? neu : old);
    }

    @Scheduled(fixedDelayString = "${app.realtime.location-flush-ms:1000}")
    public void flush() {
        for (Long tripId : List.copyOf(latest.keySet())) {
            Events.VehicleLocation e = latest.remove(tripId);
            if (e != null) ws.convertAndSend("/topic/trips/" + tripId + "/location", e);
        }
    }
}
