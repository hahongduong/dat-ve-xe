package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

public final class TripDtos {
    private TripDtos() {}

    public record TripSearchResult(long tripId, long routeId, String routeName, long operatorId, String busType,
                                   int seatCount, int fromStop, String fromStopName, Instant boardAt,
                                   int toStop, String toStopName, Instant arriveAt, double km, BigDecimal price,
                                   BigDecimal serviceFee, BigDecimal totalPerSeat) {}

    public record StopView(int order, long stopId, String name, String province, double lat, double lng,
                           double kmFromStart, Instant eta) {}

    public record TripDetail(long tripId, long routeId, String routeName, long operatorId, String busPlate,
                             String busType, int seatCount, Instant departureTime, String status, List<StopView> stops) {}

    public record QuoteView(long tripId, int fromStop, int toStop, double km, BigDecimal basePrice,
                            BigDecimal multiplier, BigDecimal pricePerSeat, List<String> reasons,
                            String tripStatus, Instant boardAt, long operatorId,
                            BigDecimal serviceFeePerSeat, BigDecimal totalPerSeat, BigDecimal commissionRate) {}

    public record CreateStop(@NotBlank String name, @NotBlank String province, String address,
                             @DecimalMin("-90") @DecimalMax("90") double lat, @DecimalMin("-180") @DecimalMax("180") double lng) {}

    public record RouteStopInput(@NotNull Long stopId, @PositiveOrZero int minutesFromStart, @PositiveOrZero double kmFromStart) {}

    public record CreateRoute(@NotBlank String code, @NotBlank String name, @NotNull @Positive BigDecimal pricePerKm,
                              @Size(min = 2, max = 32, message = "Toi da 32 diem dung (31 chang - gioi han bitmask 31 bit)") @Valid List<RouteStopInput> stops) {}

    public record CreateBus(@NotBlank String plate, @NotBlank String type, @Min(1) @Max(60) int seatCount) {}

    public record CreateSchedule(@NotNull Long routeId, @NotNull Long busId, @NotNull LocalTime departureTime) {}

    public record IdView(long id) {}
}
