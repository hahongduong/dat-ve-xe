package vn.datvexe.booking.api;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class BookingDtos {
    private BookingDtos() {}

    /**
     * Dat cho tren 1 chuyen xe ghep.
     * seatNos bo trong -> he thong tu xep {@code seats} ghe trong. wholeCar = bao ca xe (lay het ghe).
     * paymentMethod: CASH (tra tai xe khi len xe, ve xac nhan ngay) | ONLINE (giu cho 10 phut cho thanh toan).
     */
    public record CreateBookingRequest(@NotNull Long tripId,
                                       @NotNull(message = "Chọn khu vực đón") Long pickupAreaId,
                                       @NotBlank(message = "Nhập địa chỉ đón") @Size(max = 300) String pickupAddress,
                                       @NotNull(message = "Chọn khu vực trả") Long dropoffAreaId,
                                       @NotBlank(message = "Nhập địa chỉ trả") @Size(max = 300) String dropoffAddress,
                                       @Min(1) @Max(16) int seats,
                                       @Size(max = 16) List<@Positive Integer> seatNos,
                                       boolean wholeCar,
                                       @Pattern(regexp = "CASH|ONLINE") String paymentMethod,
                                       @NotBlank(message = "Nhập tên người đi") @Size(max = 100) String contactName,
                                       @Pattern(regexp = "^(0|\\+84)\\d{9}$", message = "Số điện thoại không hợp lệ") String contactPhone,
                                       @Size(max = 300) String note) {}

    public record BookingView(long id, long tripId, List<Integer> seatNos, int passengers, boolean wholeCar,
                              String routeName, Instant departureTime,
                              Long pickupAreaId, String pickupAreaName, String pickupAddress,
                              Long dropoffAreaId, String dropoffAreaName, String dropoffAddress,
                              String contactName, String contactPhone, String note,
                              BigDecimal surcharge, BigDecimal ticketAmount, BigDecimal serviceFee, BigDecimal amount,
                              String paymentMethod, boolean cashCollected, String status, String rideStatus,
                              Instant holdExpiresAt, String ticketCode, String cancelReason, BigDecimal refundAmount,
                              Instant createdAt) {}

    public record SeatView(int seatNo, boolean available, long soldMask, long heldMask) {}

    public record SeatMapView(long tripId, int seatCount, int stopCount, int fromStop, int toStop,
                              long segmentMask, int availableCount, List<SeatView> seats) {}

    /** So cho con trong cua nhieu chuyen (trang ket qua tim kiem). Chuyen chua co kho ghe -> khong co trong map. */
    public record Availability(Map<Long, Integer> available) {}
}
