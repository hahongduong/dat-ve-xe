package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import vn.datvexe.common.fleet.LicenseRules;
import vn.datvexe.common.fleet.VehicleType;
import vn.datvexe.trip.domain.Model.*;

import static vn.datvexe.trip.domain.Model.PICKUP_WINDOW_MIN;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public final class Dtos {
    private Dtos() {}
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    // ---------------- danh muc ----------------
    public record AreaView(long id, String province, String name, String description, double lat, double lng, boolean active) {}
    public record AreaInput(@NotBlank String province, @NotBlank String name, String description,
                            @DecimalMin("8") @DecimalMax("24") double lat, @DecimalMin("102") @DecimalMax("110") double lng, Boolean active) {}
    public record Option(String code, String label, int value, String note) {}
    public record MetaView(List<Option> vehicleTypes, List<Option> licenseClasses, List<Option> amenities, List<String> provinces) {}

    // ---------------- tai xe / xe ----------------
    public record VehicleView(long id, String plate, String type, String typeLabel, int seatCount, String brandModel, String color,
                              Integer manufactureYear, String status, LocalDate registrationExpiry, LocalDate insuranceExpiry,
                              List<String> amenities, String issue) {}
    public record VehicleInput(@NotBlank String plate, @NotBlank String type, @NotBlank String brandModel, String color,
                               @Min(1990) @Max(2100) Integer manufactureYear, @NotNull LocalDate registrationExpiry,
                               @NotNull LocalDate insuranceExpiry, List<String> amenities) {}
    public record VehicleStatusInput(@Pattern(regexp = "ACTIVE|MAINTENANCE|INACTIVE") String status) {}

    public record DriverView(long id, long userId, String fullName, String phone, String licenseClass, String licenseLabel,
                             String licenseNumber, LocalDate licenseExpiry, String status, BigDecimal commissionRate,
                             Instant createdAt, List<VehicleView> vehicles) {}

    // ---------------- tuyen ----------------
    public record RouteAreaView(long areaId, String areaName, String province, String description, String side,
                                BigDecimal surcharge, double lat, double lng) {}
    public record RouteView(long id, String name, String originProvince, String destinationProvince, double distanceKm,
                            int durationMinutes, BigDecimal seatPrice, BigDecimal wholeCarPrice, boolean active,
                            List<RouteAreaView> pickupAreas, List<RouteAreaView> dropoffAreas) {}
    public record RouteAreaInput(@NotNull Long areaId, @PositiveOrZero BigDecimal surcharge) {}
    public record RouteInput(@NotBlank String originProvince, @NotBlank String destinationProvince,
                             @Positive @Max(1000) double distanceKm, @Positive @Max(1440) int durationMinutes,
                             @NotNull @Min(20000) @Max(5000000) BigDecimal seatPrice, @Min(50000) @Max(20000000) BigDecimal wholeCarPrice,
                             @NotEmpty @Valid List<RouteAreaInput> pickupAreas, @NotEmpty @Valid List<RouteAreaInput> dropoffAreas,
                             boolean createReturn) {}

    // ---------------- ke hoach ----------------
    public record ScheduleView(long id, long routeId, String routeName, long vehicleId, String vehiclePlate, String vehicleType,
                               LocalTime departureTime, int daysOfWeek, boolean active) {}
    public record ScheduleInput(@NotNull Long routeId, @NotNull Long vehicleId, @NotNull LocalTime departureTime,
                                @Min(1) @Max(127) int daysOfWeek) {}
    public record OffDayView(long id, Long vehicleId, String vehiclePlate, LocalDate fromDate, LocalDate toDate, String reason) {}
    public record OffDayInput(Long vehicleId, @NotNull LocalDate fromDate, @NotNull LocalDate toDate, @Size(max = 255) String reason) {}
    public record OffDayResult(OffDayView offDay, int removedPlanned, int cancelledOpen) {}

    // ---------------- chuyen ----------------
    /** Truong stops / tripId / operatorId / busPlate / busType: giu tuong thich voi tracking-service (Feign). */
    public record StopView(int order, long stopId, String name, String province, double lat, double lng, double kmFromStart, Instant eta) {}
    public record TripView(long id, long tripId, long routeId, String routeName, String originProvince, String destinationProvince,
                           long driverId, long operatorId, String driverName, String driverPhone,
                           long vehicleId, String busPlate, String busType, String vehicleTypeLabel, String vehicleModel,
                           String vehicleColor, List<String> amenities, int seatCount,
                           Instant departureTime, Instant pickupUntil, Instant arriveAt, int durationMinutes, double distanceKm,
                           BigDecimal seatPrice, BigDecimal wholeCarPrice, String status, Long scheduleId, String note,
                           List<RouteAreaView> pickupAreas, List<RouteAreaView> dropoffAreas, List<StopView> stops) {}
    public record AdHocTripInput(@NotNull Long routeId, @NotNull Long vehicleId, @NotNull Instant departureTime,
                                 @Min(20000) BigDecimal seatPrice, @Min(50000) BigDecimal wholeCarPrice,
                                 @Size(max = 500) String note, boolean confirmNow) {}
    public record TripUpdate(Long vehicleId, @Min(20000) BigDecimal seatPrice, @Min(50000) BigDecimal wholeCarPrice, @Size(max = 500) String note) {}
    public record PlanDay(LocalDate date, boolean driverOff, String offReason, List<String> vehiclesOff, List<TripView> trips,
                          List<RideRequestView> requests) {}

    /** Bao gia (booking-service goi qua Feign khi tao don). */
    public record QuoteView(long tripId, int fromStop, int toStop, double km, BigDecimal basePrice, BigDecimal multiplier,
                            BigDecimal pricePerSeat, List<String> reasons, String tripStatus, Instant boardAt, long operatorId,
                            BigDecimal serviceFeePerSeat, BigDecimal totalPerSeat, BigDecimal commissionRate,
                            int seats, boolean wholeCar, BigDecimal surcharge, BigDecimal ticketAmount, BigDecimal serviceFee,
                            int seatCount, String routeName, long pickupAreaId, String pickupAreaName,
                            long dropoffAreaId, String dropoffAreaName) {}

    // ---------------- dat xe theo yeu cau ----------------
    public record RideRequestInput(@NotNull Long pickupAreaId, @NotBlank @Size(max = 300) String pickupAddress,
                                   @NotNull Long dropoffAreaId, @NotBlank @Size(max = 300) String dropoffAddress,
                                   @NotNull Instant departureTime, @Min(1) @Max(15) int passengers, boolean privateCar,
                                   @Min(50000) @Max(20000000) BigDecimal price, @Size(max = 500) String note,
                                   @NotBlank @Size(max = 100) String contactName,
                                   @Pattern(regexp = "^(0|\\+84)\\d{9}$", message = "Số điện thoại không hợp lệ") String contactPhone) {}
    public record Estimate(double distanceKm, BigDecimal suggestedPrice, BigDecimal minPrice, int durationMinutes) {}
    public record RideDriverView(long driverId, String fullName, String phone, String plate, String vehicleType,
                                 String vehicleModel, String vehicleColor) {}
    public record RideRequestView(long id, String status, String contactName, String contactPhone,
                                  AreaView pickupArea, String pickupAddress, AreaView dropoffArea, String dropoffAddress,
                                  Instant departureTime, int passengers, boolean privateCar, double distanceKm, BigDecimal price,
                                  String note, RideDriverView driver, Instant acceptedAt, String cancelReason, Instant createdAt) {}
    public record AcceptInput(@NotNull Long vehicleId) {}

    // ---------------- noi bo (user-service goi) ----------------
    public record NewDriver(@NotNull Long userId, @NotBlank String fullName, @NotBlank String phone, @NotBlank String licenseClass,
                            @NotBlank String licenseNumber, @NotNull LocalDate licenseExpiry, @Valid VehicleInput vehicle) {}
    public record IdView(long id) {}
    public record StatusInput(@Pattern(regexp = "PENDING|ACTIVE|LOCKED") String status) {}

    // ================= chuyen doi entity -> view =================
    public static AreaView view(Area a) {
        return new AreaView(a.getId(), a.getProvince(), a.getName(), a.getDescription(), a.getLat(), a.getLng(), a.isActive());
    }

    public static List<String> amenities(String csv) {
        return csv == null || csv.isBlank() ? List.of() : Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static String typeLabel(String type) {
        try { return VehicleType.valueOf(type).label; } catch (Exception e) { return type; }
    }

    public static VehicleView view(Vehicle v, Driver d) {
        LocalDate today = LocalDate.now(VN);
        String issue = d == null ? null : LicenseRules.check(d.getLicenseClass(), d.getLicenseExpiry(), v.getSeatCount(), today);
        if (issue == null && v.getRegistrationExpiry() != null && v.getRegistrationExpiry().isBefore(today)) issue = "Xe đã hết hạn đăng kiểm";
        if (issue == null && v.getInsuranceExpiry() != null && v.getInsuranceExpiry().isBefore(today)) issue = "Xe đã hết hạn bảo hiểm";
        return new VehicleView(v.getId(), v.getPlate(), v.getType(), typeLabel(v.getType()), v.getSeatCount(), v.getBrandModel(),
                v.getColor(), v.getManufactureYear(), v.getStatus(), v.getRegistrationExpiry(), v.getInsuranceExpiry(),
                amenities(v.getAmenities()), issue);
    }

    public static DriverView view(Driver d, List<Vehicle> vehicles) {
        return new DriverView(d.getId(), d.getUserId(), d.getFullName(), d.getPhone(), d.getLicenseClass(),
                LicenseRules.LABEL.getOrDefault(d.getLicenseClass(), d.getLicenseClass()), d.getLicenseNumber(),
                d.getLicenseExpiry(), d.getStatus(), d.getCommissionRate(), d.getCreatedAt(),
                vehicles.stream().map(v -> view(v, d)).toList());
    }

    public static RouteAreaView view(RouteArea ra) {
        Area a = ra.getArea();
        return new RouteAreaView(a.getId(), a.getName(), a.getProvince(), a.getDescription(), ra.getSide(), ra.getSurcharge(),
                a.getLat(), a.getLng());
    }

    public static RouteView view(Route r) {
        return new RouteView(r.getId(), r.name(), r.getOriginProvince(), r.getDestinationProvince(), r.getDistanceKm(),
                r.getDurationMinutes(), r.getSeatPrice(), r.getWholeCarPrice(), r.isActive(),
                r.side(RouteArea.PICKUP).stream().map(Dtos::view).toList(),
                r.side(RouteArea.DROPOFF).stream().map(Dtos::view).toList());
    }

    public static ScheduleView view(Schedule s) {
        return new ScheduleView(s.getId(), s.getRoute().getId(), s.getRoute().name(), s.getVehicle().getId(), s.getVehicle().getPlate(),
                typeLabel(s.getVehicle().getType()), s.getDepartureTime(), s.getDaysOfWeek(), s.isActive());
    }

    public static OffDayView view(OffDay o, String plate) {
        return new OffDayView(o.getId(), o.getVehicleId(), plate, o.getFromDate(), o.getToDate(), o.getReason());
    }

    public static TripView view(Trip t) {
        Route r = t.getRoute();
        Vehicle v = t.getVehicle();
        Driver d = t.getDriver();
        List<RouteAreaView> pick = r.side(RouteArea.PICKUP).stream().map(Dtos::view).toList();
        List<RouteAreaView> drop = r.side(RouteArea.DROPOFF).stream().map(Dtos::view).toList();
        // 2 "diem dung" cho tracking-service tinh ETA: tam khu vuc don dau tien -> tam khu vuc tra dau tien
        List<StopView> stops = List.of(
                new StopView(0, pick.isEmpty() ? 0 : pick.get(0).areaId(), "Đón: " + r.getOriginProvince(), r.getOriginProvince(),
                        pick.isEmpty() ? 0 : pick.get(0).lat(), pick.isEmpty() ? 0 : pick.get(0).lng(), 0, t.getDepartureTime()),
                new StopView(1, drop.isEmpty() ? 0 : drop.get(0).areaId(), "Trả: " + r.getDestinationProvince(), r.getDestinationProvince(),
                        drop.isEmpty() ? 0 : drop.get(0).lat(), drop.isEmpty() ? 0 : drop.get(0).lng(), r.getDistanceKm(), t.arriveAt()));
        return new TripView(t.getId(), t.getId(), r.getId(), r.name(), r.getOriginProvince(), r.getDestinationProvince(),
                d.getId(), d.getId(), d.getFullName(), d.getPhone(), v.getId(), v.getPlate(), v.getType(), typeLabel(v.getType()),
                v.getBrandModel(), v.getColor(), amenities(v.getAmenities()), t.getSeatCount(), t.getDepartureTime(),
                t.getDepartureTime().plusSeconds(60L * PICKUP_WINDOW_MIN), t.arriveAt(), r.getDurationMinutes(), r.getDistanceKm(),
                t.getSeatPrice(), t.getWholeCarPrice(), t.getStatus(), t.getScheduleId(), t.getNote(), pick, drop, stops);
    }

    /** showContact: chu yeu cau, tai xe da nhan, admin moi thay SDT khach; tai xe dang xem danh sach chi thay so da che. */
    public static RideRequestView view(RideRequest r, boolean showContact) {
        RideDriverView dv = r.getDriver() == null ? null : new RideDriverView(r.getDriver().getId(), r.getDriver().getFullName(),
                r.getDriver().getPhone(), r.getVehicle() == null ? null : r.getVehicle().getPlate(),
                r.getVehicle() == null ? null : typeLabel(r.getVehicle().getType()),
                r.getVehicle() == null ? null : r.getVehicle().getBrandModel(), r.getVehicle() == null ? null : r.getVehicle().getColor());
        String phone = showContact ? r.getContactPhone() : mask(r.getContactPhone());
        return new RideRequestView(r.getId(), r.getStatus(), r.getContactName(), phone, view(r.getPickupArea()),
                showContact ? r.getPickupAddress() : r.getPickupArea().getName(), view(r.getDropoffArea()),
                showContact ? r.getDropoffAddress() : r.getDropoffArea().getName(), r.getDepartureTime(), r.getPassengers(),
                r.isPrivateCar(), r.getDistanceKm(), r.getPrice(), r.getNote(), dv, r.getAcceptedAt(), r.getCancelReason(), r.getCreatedAt());
    }

    static String mask(String phone) {
        return phone == null || phone.length() < 6 ? "***" : phone.substring(0, 4) + "***" + phone.substring(phone.length() - 3);
    }

    /** Anh tai len dang base64 (co the kem tien to data:image/jpeg;base64,). Gioi han ~3 MB anh -> ~4 MB chuoi. */
    public record DocumentInput(@Size(max = 30) String contentType, @NotBlank @Size(max = 4_300_000) String data) {}
}
