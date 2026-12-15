package vn.datvexe.booking.api;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record CreateBookingRequest(@NotNull Long tripId,
                                       @NotEmpty @Size(max = 5) List<@Positive Integer> seatNos,
                                       @PositiveOrZero int fromStop, @Positive int toStop) {}

    public record BookingView(long id, long tripId, List<Integer> seatNos, int fromStop, int toStop,
                              BigDecimal ticketAmount, BigDecimal serviceFee, BigDecimal amount, String status,
                              Instant holdExpiresAt, String ticketCode, String cancelReason, BigDecimal refundAmount,
                              Instant createdAt) {}

    public record SeatView(int seatNo, boolean available, long soldMask, long heldMask) {}

    public record SeatMapView(long tripId, int seatCount, int stopCount, int fromStop, int toStop,
                              long segmentMask, int availableCount, List<SeatView> seats) {}
}
