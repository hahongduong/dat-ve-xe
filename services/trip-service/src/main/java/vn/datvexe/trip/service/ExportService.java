package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.export.Xlsx;
import vn.datvexe.trip.api.Dtos;
import vn.datvexe.trip.domain.Model.*;
import vn.datvexe.trip.domain.Repositories.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

/** File Excel thong ke van hanh (chuyen, chuyen theo yeu cau). Doanh thu ve chi tiet nam o booking-service. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExportService {
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final Map<String, String> TRIP_STATUS = Map.of("PLANNED", "Dự kiến (chưa xác nhận)", "OPEN", "Đang nhận khách",
            "PICKING_UP", "Đang đón", "RUNNING", "Đang chạy", "COMPLETED", "Hoàn thành", "CANCELLED", "Đã hủy");
    static final Map<String, String> REQ_STATUS = Map.of("OPEN", "Chờ tài xế", "ACCEPTED", "Đã nhận", "PICKED_UP", "Đã đón",
            "COMPLETED", "Hoàn thành", "CANCELLED", "Đã hủy", "EXPIRED", "Hết hạn");

    private final TripRepo trips;
    private final RideRequestRepo requests;
    private final DriverRepo drivers;

    public byte[] driverWorkbook(Driver d, LocalDate from, LocalDate to) {
        Instant a = from.atStartOfDay(VN).toInstant(), b = to.plusDays(1).atStartOfDay(VN).toInstant();
        String range = "Từ " + from + " đến " + to + " · Tài xế " + d.getFullName();
        try (Xlsx x = new Xlsx()) {
            List<Trip> ts = trips.forDriver(d.getId(), a, b);
            x.sheet("Chuyến xe", "LỊCH CHẠY / LỊCH SỬ CHUYẾN", range, tripHeaders(false), ts.stream().map(t -> tripRow(t, false)).toList(), null);
            List<RideRequest> rs = requests.forDriver(d.getId(), a, b);
            x.sheet("Theo yêu cầu", "CHUYẾN THEO YÊU CẦU", range, reqHeaders(false), rs.stream().map(r -> reqRow(r, false)).toList(),
                    new boolean[]{false, false, false, false, false, true, false, true});
            x.sheet("Tổng hợp", "TỔNG HỢP THEO NGÀY", range, List.of("Ngày", "Chuyến xác nhận chạy", "Chuyến hoàn thành", "Chuyến hủy",
                    "Yêu cầu hoàn thành", "Tiền chuyến theo yêu cầu (đ)"), daily(ts, rs, from, to), new boolean[]{false, true, true, true, true, true});
            return x.bytes();
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    public byte[] adminWorkbook(LocalDate from, LocalDate to) {
        Instant a = from.atStartOfDay(VN).toInstant(), b = to.plusDays(1).atStartOfDay(VN).toInstant();
        String range = "Từ " + from + " đến " + to + " · Toàn sàn";
        try (Xlsx x = new Xlsx()) {
            List<Trip> ts = trips.inRange(a, b, null).stream().filter(t -> !Trip.PLANNED.equals(t.getStatus())
                    || t.getDepartureTime().isAfter(Instant.now())).toList();
            List<RideRequest> rs = requests.inRange(a, b);
            // tong hop theo tai xe
            Map<Long, List<Trip>> byDriver = ts.stream().collect(Collectors.groupingBy(t -> t.getDriver().getId(), TreeMap::new, Collectors.toList()));
            List<List<Object>> rows = new ArrayList<>();
            for (Driver d : drivers.findAllByOrderByIdDesc()) {
                List<Trip> mine = byDriver.getOrDefault(d.getId(), List.of());
                List<RideRequest> myReq = rs.stream().filter(r -> r.getDriver() != null && r.getDriver().getId().equals(d.getId())).toList();
                rows.add(List.of(d.getFullName(), Objects.toString(d.getPhone(), ""), Objects.toString(d.getLicenseClass(), ""), d.getStatus(),
                        count(mine, "OPEN", "PICKING_UP", "RUNNING", "COMPLETED"), count(mine, "COMPLETED"), count(mine, "CANCELLED"),
                        (long) myReq.stream().filter(r -> RideRequest.COMPLETED.equals(r.getStatus())).count(),
                        sum(myReq.stream().filter(r -> RideRequest.COMPLETED.equals(r.getStatus())).map(RideRequest::getPrice).toList())));
            }
            x.sheet("Theo tài xế", "TỔNG HỢP THEO TÀI XẾ", range, List.of("Tài xế", "SĐT", "Hạng GPLX", "Trạng thái",
                    "Chuyến đã xác nhận", "Chuyến hoàn thành", "Chuyến hủy", "Yêu cầu hoàn thành", "Tiền chuyến theo yêu cầu (đ)"),
                    rows, new boolean[]{false, false, false, false, true, true, true, true, true});
            x.sheet("Chuyến xe", "DANH SÁCH CHUYẾN", range, tripHeaders(true), ts.stream().map(t -> tripRow(t, true)).toList(), null);
            x.sheet("Theo yêu cầu", "CHUYẾN THEO YÊU CẦU", range, reqHeaders(true), rs.stream().map(r -> reqRow(r, true)).toList(),
                    new boolean[]{false, false, false, false, false, false, true, false, true});
            return x.bytes();
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    private static List<String> tripHeaders(boolean withDriver) {
        List<String> h = new ArrayList<>(List.of("Mã chuyến", "Giờ xuất phát", "Tuyến", "Xe", "Loại xe", "Số ghế", "Giá ghế (đ)", "Giá bao xe (đ)", "Trạng thái", "Ghi chú"));
        if (withDriver) h.add(1, "Tài xế");
        return h;
    }

    private static List<Object> tripRow(Trip t, boolean withDriver) {
        List<Object> r = new ArrayList<>(Arrays.asList(t.getId(), t.getDepartureTime(), t.getRoute().name(), t.getVehicle().getPlate(),
                Dtos.typeLabel(t.getVehicle().getType()), t.getSeatCount(), t.getSeatPrice(), t.getWholeCarPrice(),
                TRIP_STATUS.getOrDefault(t.getStatus(), t.getStatus()), t.getNote()));
        if (withDriver) r.add(1, t.getDriver().getFullName());
        return r;
    }

    private static List<String> reqHeaders(boolean withDriver) {
        List<String> h = new ArrayList<>(List.of("Mã", "Giờ đón", "Đón", "Trả", "Loại", "Số khách", "Trạng thái", "Giá (đ)"));
        if (withDriver) h.add(1, "Tài xế");
        return h;
    }

    private static List<Object> reqRow(RideRequest r, boolean withDriver) {
        List<Object> row = new ArrayList<>(Arrays.asList(r.getId(), r.getDepartureTime(),
                r.getPickupArea().getProvince() + " - " + r.getPickupArea().getName(),
                r.getDropoffArea().getProvince() + " - " + r.getDropoffArea().getName(),
                r.isPrivateCar() ? "Bao xe" : "Đi ghép", r.getPassengers(), REQ_STATUS.getOrDefault(r.getStatus(), r.getStatus()), r.getPrice()));
        if (withDriver) row.add(1, r.getDriver() == null ? "" : r.getDriver().getFullName());
        return row;
    }

    private static List<List<Object>> daily(List<Trip> ts, List<RideRequest> rs, LocalDate from, LocalDate to) {
        List<List<Object>> rows = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            LocalDate dd = d;
            List<Trip> day = ts.stream().filter(t -> LocalDate.ofInstant(t.getDepartureTime(), VN).equals(dd)).toList();
            List<RideRequest> rd = rs.stream().filter(r -> LocalDate.ofInstant(r.getDepartureTime(), VN).equals(dd)
                    && RideRequest.COMPLETED.equals(r.getStatus())).toList();
            if (day.isEmpty() && rd.isEmpty()) continue;
            rows.add(List.of(dd, count(day, "OPEN", "PICKING_UP", "RUNNING", "COMPLETED"), count(day, "COMPLETED"), count(day, "CANCELLED"),
                    (long) rd.size(), sum(rd.stream().map(RideRequest::getPrice).toList())));
        }
        return rows;
    }

    private static long count(List<Trip> ts, String... statuses) {
        Set<String> s = Set.of(statuses);
        return ts.stream().filter(t -> s.contains(t.getStatus())).count();
    }

    private static BigDecimal sum(List<BigDecimal> xs) { return xs.stream().reduce(BigDecimal.ZERO, BigDecimal::add); }
}
