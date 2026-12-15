package vn.datvexe.tracking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import vn.datvexe.common.event.EventJson;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.geo.GeoPoint;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.tracking.client.TripClient;
import vn.datvexe.tracking.client.TripClient.StopView;
import vn.datvexe.tracking.client.TripClient.TripDetail;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class TrackingService {
    private final LocationStore store;
    private final KafkaTemplate<String, String> kafka;
    private final TripClient trips;
    private final Map<Long, CachedTrip> tripCache = new ConcurrentHashMap<>();

    @Value("${app.tracking.min-speed-kmh:20}") private double minSpeed;

    private record CachedTrip(TripDetail detail, Instant fetchedAt) {}

    public record LocationInput(long tripId, String vehicleId, double lat, double lng, double speedKmh,
                                double heading, Instant recordedAt) {}

    /**
     * Nhan GPS tu app tai xe. Telemetry tan suat cao -> gui THANG Kafka (khong outbox):
     * mat 1 diem GPS khong sao, diem sau 3s se toi.
     */
    public boolean ingest(LocationInput in) {
        Instant ts = in.recordedAt() == null ? Instant.now() : in.recordedAt();
        boolean saved = store.save(new LocationStore.Location(in.tripId(), in.vehicleId(), in.lat(), in.lng(),
                in.speedKmh(), in.speedKmh(), in.heading(), ts));
        if (saved) {
            kafka.send(Topics.VEHICLE_LOCATION, String.valueOf(in.tripId()), EventJson.write(new Events.VehicleLocation(
                    Events.newId(), ts, in.tripId(), in.vehicleId(), in.lat(), in.lng(), in.speedKmh(), in.heading())));
        }
        return saved;
    }

    /** delayMinutes = null khi chuyen chua toi gio chay (vd dang chay gia lap truoc gio) - so voi lich luc do khong co nghia. */
    public record StopEta(int order, String name, double remainingKm, Instant scheduledAt, Instant eta, Long delayMinutes) {}

    public record EtaView(long tripId, String vehicleId, double lat, double lng, double speedKmh, double kmTraveled,
                          double offRouteKm, Instant lastSeen, List<StopEta> upcoming) {}

    public EtaView eta(long tripId) {
        LocationStore.Location loc = store.get(tripId);
        if (loc == null) throw ApiException.notFound("Vi tri xe cua chuyen " + tripId);
        TripDetail t = trip(tripId);
        List<StopView> stops = t.stops();
        var progress = RouteProgress.locate(stops, new GeoPoint(loc.lat(), loc.lng()));

        double plannedSpeed = plannedSpeedKmh(stops);
        double speed = loc.avgSpeedKmh() >= minSpeed ? loc.avgSpeedKmh() : plannedSpeed;
        Instant now = Instant.now();
        boolean departed = !now.isBefore(t.departureTime());
        List<StopEta> upcoming = new ArrayList<>();
        for (StopView s : stops) {
            double remaining = s.kmFromStart() - progress.kmTraveled();
            if (remaining < 0.2) continue; // da qua
            Instant eta = now.plusSeconds((long) (remaining / speed * 3600));
            upcoming.add(new StopEta(s.order(), s.name(), round(remaining), s.eta(), eta,
                    departed ? Duration.between(s.eta(), eta).toMinutes() : null));
        }
        return new EtaView(tripId, loc.vehicleId(), loc.lat(), loc.lng(), loc.speedKmh(), round(progress.kmTraveled()),
                round(progress.offRouteKm()), loc.recordedAt(), upcoming);
    }

    public TripDetail trip(long tripId) {
        CachedTrip c = tripCache.get(tripId);
        if (c == null || c.fetchedAt().isBefore(Instant.now().minus(Duration.ofMinutes(10)))) {
            c = new CachedTrip(trips.trip(tripId), Instant.now());
            tripCache.put(tripId, c);
        }
        return c.detail();
    }

    public LocationStore.Location latest(long tripId) {
        var l = store.get(tripId);
        if (l == null) throw ApiException.notFound("Vi tri xe cua chuyen " + tripId);
        return l;
    }

    public List<LocationStore.Nearby> nearby(double lat, double lng, double radiusKm) { return store.nearby(lat, lng, radiusKm, 20); }

    static double plannedSpeedKmh(List<StopView> stops) {
        StopView a = stops.get(0), b = stops.get(stops.size() - 1);
        double hours = Duration.between(a.eta(), b.eta()).toMinutes() / 60.0;
        return hours <= 0 ? 50 : (b.kmFromStart() - a.kmFromStart()) / hours;
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }
}
