package vn.datvexe.tracking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.datvexe.common.geo.Geo;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.tracking.client.TripClient.StopView;
import vn.datvexe.tracking.client.TripClient.TripDetail;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * GIA LAP app tai xe de demo: cho 1 "xe ao" chay doc tuyen, gui GPS moi 2 giay vao chinh luong ingest that.
 * speedup = 60 -> 1 giay thuc = 1 phut hanh trinh. Co nhieu ngau nhien toc do de ETA thay doi nhu that.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BusSimulator {
    private final TrackingService tracking;
    private final Map<Long, Sim> running = new ConcurrentHashMap<>();

    private static final class Sim {
        final TripDetail trip; final double speedup; final Instant startedAt = Instant.now();
        double km = 0; Instant lastTick = Instant.now();
        Sim(TripDetail t, double s) { trip = t; speedup = s; }
    }

    public void start(long tripId, double speedup) {
        running.put(tripId, new Sim(tracking.trip(tripId), Math.max(1, Math.min(speedup, 600))));
        log.info("Bat dau gia lap xe cho chuyen {} (x{})", tripId, speedup);
    }

    public void stop(long tripId) { running.remove(tripId); }

    public Map<Long, Double> status() {
        Map<Long, Double> m = new ConcurrentHashMap<>();
        running.forEach((k, v) -> m.put(k, Math.round(v.km * 10) / 10.0));
        return m;
    }

    @Scheduled(fixedRate = 2000)
    public void tick() {
        running.forEach((tripId, sim) -> {
            List<StopView> stops = sim.trip.stops();
            double total = stops.get(stops.size() - 1).kmFromStart();
            double planned = TrackingService.plannedSpeedKmh(stops);
            double speed = planned * ThreadLocalRandom.current().nextDouble(0.6, 1.3); // ket xe / duong thoang
            Instant now = Instant.now();
            double simHours = Duration.between(sim.lastTick, now).toMillis() / 3_600_000.0 * sim.speedup;
            sim.lastTick = now;
            sim.km = Math.min(total, sim.km + speed * simHours);
            GeoPoint[] pos = positionAt(stops, sim.km);
            tracking.ingest(new TrackingService.LocationInput(tripId, sim.trip.busPlate(), pos[0].lat(), pos[0].lng(),
                    sim.km >= total ? 0 : speed, Geo.bearingDeg(pos[1], pos[2]), now));
            if (sim.km >= total) {
                log.info("Xe ao chuyen {} da toi ben cuoi", tripId);
                running.remove(tripId);
            }
        });
    }

    /** Noi suy vi tri theo km duong bo. Tra ve [vi tri, dau doan, cuoi doan] (de tinh huong). */
    static GeoPoint[] positionAt(List<StopView> stops, double km) {
        for (int i = 0; i < stops.size() - 1; i++) {
            StopView a = stops.get(i), b = stops.get(i + 1);
            if (km <= b.kmFromStart() || i == stops.size() - 2) {
                double t = (km - a.kmFromStart()) / Math.max(1e-6, b.kmFromStart() - a.kmFromStart());
                t = Math.max(0, Math.min(1, t));
                GeoPoint pa = new GeoPoint(a.lat(), a.lng()), pb = new GeoPoint(b.lat(), b.lng());
                return new GeoPoint[]{new GeoPoint(a.lat() + t * (b.lat() - a.lat()), a.lng() + t * (b.lng() - a.lng())), pa, pb};
            }
        }
        StopView s = stops.get(0);
        GeoPoint p = new GeoPoint(s.lat(), s.lng());
        return new GeoPoint[]{p, p, p};
    }
}
