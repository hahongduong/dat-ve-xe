package vn.datvexe.booking.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import vn.datvexe.common.web.ApiException;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Goi DONG BO sang trip-service de lay gia (gia phai dung tai thoi diem dat, khong dung ban sao cu).
 * Co circuit breaker (Resilience4j): trip-service cham/chet -> fallback tra 503 ngay, khong treo thread.
 */
@FeignClient(name = "trip-service", fallbackFactory = TripClient.Fallback.class)
public interface TripClient {

    record Quote(long tripId, int fromStop, int toStop, double km, BigDecimal pricePerSeat,
                 String tripStatus, Instant boardAt, long operatorId, BigDecimal serviceFeePerSeat,
                 BigDecimal totalPerSeat, BigDecimal commissionRate) {}

    @GetMapping("/api/trips/{id}/quote")
    Quote quote(@PathVariable("id") long tripId, @RequestParam("from") int from, @RequestParam("to") int to);

    @Component
    class Fallback implements FallbackFactory<TripClient> {
        @Override
        public TripClient create(Throwable cause) {
            return (tripId, from, to) -> {
                if (cause instanceof feign.FeignException fe && fe.status() == 400) {
                    throw ApiException.badRequest("INVALID_SEGMENT", "Chang khong hop le");
                }
                if (cause instanceof feign.FeignException fe && fe.status() == 404) throw ApiException.notFound("Chuyen xe");
                throw new ApiException(503, "TRIP_SERVICE_UNAVAILABLE", "Khong lay duoc gia ve, vui long thu lai");
            };
        }
    }
}
