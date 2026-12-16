package vn.datvexe.booking.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 * Goi DONG BO sang trip-service de lay gia (gia luon tinh lai o server luc dat, khong tin so client gui).
 * Co circuit breaker: trip-service cham/chet -> 503 ngay. Loi nghiep vu (4xx) -> chuyen nguyen thong bao cho khach.
 */
@FeignClient(name = "trip-service", fallbackFactory = TripClient.Fallback.class)
public interface TripClient {

    record Quote(long tripId, int fromStop, int toStop, double km, BigDecimal basePrice, BigDecimal multiplier,
                 BigDecimal pricePerSeat, java.util.List<String> reasons, String tripStatus, Instant boardAt, long operatorId,
                 BigDecimal serviceFeePerSeat, BigDecimal totalPerSeat, BigDecimal commissionRate,
                 int seats, boolean wholeCar, BigDecimal surcharge, BigDecimal ticketAmount, BigDecimal serviceFee,
                 int seatCount, String routeName, long pickupAreaId, String pickupAreaName,
                 long dropoffAreaId, String dropoffAreaName) {}

    @GetMapping("/api/trips/{id}/quote")
    Quote quote(@PathVariable("id") long tripId, @RequestParam("pickupAreaId") long pickupAreaId,
                @RequestParam("dropoffAreaId") long dropoffAreaId, @RequestParam("seats") int seats,
                @RequestParam("wholeCar") boolean wholeCar);

    @Component
    class Fallback implements FallbackFactory<TripClient> {
        private final ObjectMapper om = new ObjectMapper();

        @Override
        public TripClient create(Throwable cause) {
            return (tripId, p, d, s, w) -> {
                if (cause instanceof feign.FeignException fe && fe.status() >= 400 && fe.status() < 500) {
                    String code = "TRIP_ERROR", msg = "Chuyến không hợp lệ";
                    try {
                        JsonNode n = om.readTree(fe.contentUTF8() == null ? "{}" : fe.contentUTF8());
                        code = n.path("code").asText(code);
                        msg = n.path("message").asText(msg);
                    } catch (Exception ignored) { /* giu thong bao chung */ }
                    throw new ApiException(fe.status(), code, msg);
                }
                throw new ApiException(503, "TRIP_SERVICE_UNAVAILABLE", "Không lấy được giá vé, vui lòng thử lại");
            };
        }
    }
}
