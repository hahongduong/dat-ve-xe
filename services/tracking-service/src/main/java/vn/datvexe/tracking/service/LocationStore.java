package vn.datvexe.tracking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Luu vi tri moi nhat tren Redis:
 *   GEO  "geo:vehicles"        -> tim xe gan mot diem (GEOSEARCH) - dung cho ghep xe / dieu phoi
 *   HASH "loc:trip:{tripId}"   -> vi tri + toc do (EMA) moi nhat cua chuyen, TTL 6h
 */
@Component
@RequiredArgsConstructor
public class LocationStore {
    private static final String GEO_KEY = "geo:vehicles";
    private final StringRedisTemplate redis;

    public record Location(long tripId, String vehicleId, double lat, double lng, double speedKmh,
                           double avgSpeedKmh, double heading, Instant recordedAt) {}

    /** @return false neu ban tin cu hon ban tin dang luu (GPS gui lai / den sai thu tu). */
    public boolean save(Location l) {
        Location prev = get(l.tripId());
        if (prev != null && !l.recordedAt().isAfter(prev.recordedAt())) return false;
        // Trung binh truot (EMA) de ETA khong nhay loan khi xe dung den do
        double avg = prev == null ? l.speedKmh() : 0.8 * prev.avgSpeedKmh() + 0.2 * l.speedKmh();
        String key = "loc:trip:" + l.tripId();
        redis.opsForHash().putAll(key, Map.of(
                "vehicleId", l.vehicleId(), "lat", d(l.lat()), "lng", d(l.lng()), "speed", d(l.speedKmh()),
                "avgSpeed", d(avg), "heading", d(l.heading()), "ts", l.recordedAt().toString()));
        redis.expire(key, Duration.ofHours(6));
        redis.opsForGeo().add(GEO_KEY, new Point(l.lng(), l.lat()), l.vehicleId());
        return true;
    }

    public Location get(long tripId) {
        Map<Object, Object> h = redis.opsForHash().entries("loc:trip:" + tripId);
        if (h.isEmpty()) return null;
        return new Location(tripId, (String) h.get("vehicleId"), num(h, "lat"), num(h, "lng"), num(h, "speed"),
                num(h, "avgSpeed"), num(h, "heading"), Instant.parse((String) h.get("ts")));
    }

    public record Nearby(String vehicleId, double distanceKm) {}

    public List<Nearby> nearby(double lat, double lng, double radiusKm, int limit) {
        var args = RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs().includeDistance().sortAscending().limit(limit);
        var res = redis.opsForGeo().radius(GEO_KEY, new Circle(new Point(lng, lat), new Distance(radiusKm, Metrics.KILOMETERS)), args);
        if (res == null) return List.of();
        return res.getContent().stream().map(r -> new Nearby(r.getContent().getName(), r.getDistance().getValue())).toList();
    }

    private static String d(double v) { return Double.toString(v); }
    private static double num(Map<Object, Object> h, String k) { return Double.parseDouble((String) h.get(k)); }
}
