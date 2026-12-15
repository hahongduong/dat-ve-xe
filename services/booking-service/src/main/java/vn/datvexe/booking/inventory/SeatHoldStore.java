package vn.datvexe.booking.inventory;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Lop tranh chap NHANH tren Redis (tuyen phong thu 1). Moi thao tac la 1 Lua script -> atomic.
 * Nguon su that van la MySQL (trip_seats.sold_mask) - xem SeatInventory.
 */
@Component
public class SeatHoldStore {
    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> hold = script("hold", Long.class);
    private final DefaultRedisScript<Long> confirmCheck = script("confirm_check", Long.class);
    private final DefaultRedisScript<Long> finalize = script("finalize", Long.class);
    private final DefaultRedisScript<Long> release = script("release", Long.class);
    private final DefaultRedisScript<Long> unsell = script("unsell", Long.class);
    @SuppressWarnings("rawtypes")
    private final DefaultRedisScript<List> snapshot = script("snapshot", List.class);

    public SeatHoldStore(StringRedisTemplate redis) { this.redis = redis; }

    public record SeatSnapshot(int seatNo, long soldMask, long heldMask) {
        public boolean isFree(long mask) { return SegmentMask.isFree(soldMask | heldMask, mask); }
    }

    static String key(long tripId, int seatNo) { return "seat:" + tripId + ":" + seatNo; }

    private static List<String> keys(long tripId, List<Integer> seats) {
        return seats.stream().map(s -> key(tripId, s)).toList();
    }

    /** @return null neu giu duoc tat ca; nguoc lai so ghe bi trung. */
    public Integer hold(long tripId, List<Integer> seats, long mask, String holdId, Duration ttl) {
        Long r = redis.execute(hold, keys(tripId, seats), String.valueOf(mask), holdId, String.valueOf(ttl.toSeconds()));
        return conflictSeat(r, seats);
    }

    public Integer confirmCheck(long tripId, List<Integer> seats, long mask, String holdId) {
        return conflictSeat(redis.execute(confirmCheck, keys(tripId, seats), String.valueOf(mask), holdId), seats);
    }

    public void finalizeSale(long tripId, List<Integer> seats, long mask, String holdId) {
        redis.execute(finalize, keys(tripId, seats), String.valueOf(mask), holdId);
    }

    public void release(long tripId, List<Integer> seats, String holdId) {
        redis.execute(release, keys(tripId, seats), holdId);
    }

    public void unsell(long tripId, List<Integer> seats, long mask) {
        redis.execute(unsell, keys(tripId, seats), String.valueOf(mask));
    }

    /** Khoi phuc "sold" tu MySQL (khi Redis mat du lieu / khoi dong lai). */
    public void restoreSold(long tripId, int seatNo, long soldMask) {
        redis.opsForHash().put(key(tripId, seatNo), "sold", String.valueOf(soldMask));
    }

    public List<SeatSnapshot> snapshot(long tripId, List<Integer> seats) {
        List<?> raw = redis.execute(snapshot, keys(tripId, seats));
        List<SeatSnapshot> out = new ArrayList<>(seats.size());
        for (int i = 0; i < seats.size(); i++) {
            out.add(new SeatSnapshot(seats.get(i), ((Number) raw.get(2 * i)).longValue(), ((Number) raw.get(2 * i + 1)).longValue()));
        }
        return out;
    }

    private static Integer conflictSeat(Long r, List<Integer> seats) {
        return r == null || r == 0 ? null : seats.get(r.intValue() - 1);
    }

    private static <T> DefaultRedisScript<T> script(String name, Class<T> type) {
        DefaultRedisScript<T> s = new DefaultRedisScript<>();
        s.setLocation(new ClassPathResource("lua/" + name + ".lua"));
        s.setResultType(type);
        return s;
    }
}
