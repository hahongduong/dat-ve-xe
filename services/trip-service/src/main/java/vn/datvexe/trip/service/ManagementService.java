package vn.datvexe.trip.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.event.Events;
import vn.datvexe.common.event.Topics;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.outbox.OutboxWriter;

import java.time.Instant;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.trip.api.TripDtos.*;
import vn.datvexe.trip.domain.*;
import vn.datvexe.trip.domain.Repositories.*;

/**
 * Nghiep vu quan tri cua nha xe. Multi-tenant: nhan vien nha xe chi thao tac tren du lieu
 * co operatorId = operatorId trong JWT cua minh; ADMIN thao tac duoc tat ca.
 */
@Service
@RequiredArgsConstructor
public class ManagementService {
    private final StopRepo stops;
    private final RouteRepo routes;
    private final BusRepo buses;
    private final ScheduleRepo schedules;
    private final TripRepo trips;
    private final TripGenerator generator;
    private final OutboxWriter outbox;

    @Transactional
    public IdView createStop(CurrentUser u, CreateStop r) {
        u.require(Roles.ADMIN);
        Stop s = new Stop();
        s.setName(r.name()); s.setProvince(r.province()); s.setAddress(r.address());
        s.setLat(r.lat()); s.setLng(r.lng());
        return new IdView(stops.save(s).getId());
    }

    @Transactional
    public IdView createRoute(CurrentUser u, CreateRoute r) {
        long op = operatorOf(u);
        Route route = new Route();
        route.setOperatorId(op); route.setCode(r.code()); route.setName(r.name()); route.setPricePerKm(r.pricePerKm());
        double lastKm = -1; int lastMin = -1;
        for (int i = 0; i < r.stops().size(); i++) {
            RouteStopInput in = r.stops().get(i);
            if (in.kmFromStart() <= lastKm || in.minutesFromStart() <= lastMin) {
                throw ApiException.badRequest("INVALID_ROUTE", "Km va thoi gian phai tang dan theo thu tu diem dung");
            }
            lastKm = in.kmFromStart(); lastMin = in.minutesFromStart();
            RouteStop rs = new RouteStop();
            rs.setRoute(route); rs.setStopOrder(i);
            rs.setStop(stops.findById(in.stopId()).orElseThrow(() -> ApiException.notFound("Diem dung " + in.stopId())));
            rs.setMinutesFromStart(in.minutesFromStart()); rs.setKmFromStart(in.kmFromStart());
            route.getStops().add(rs);
        }
        return new IdView(routes.save(route).getId());
    }

    @Transactional
    public IdView createBus(CurrentUser u, CreateBus r) {
        Bus b = new Bus();
        b.setOperatorId(operatorOf(u)); b.setPlate(r.plate()); b.setType(r.type()); b.setSeatCount(r.seatCount());
        return new IdView(buses.save(b).getId());
    }

    @Transactional
    public IdView createSchedule(CurrentUser u, CreateSchedule r) {
        long op = operatorOf(u);
        Route route = routes.findById(r.routeId()).orElseThrow(() -> ApiException.notFound("Tuyen"));
        Bus bus = buses.findById(r.busId()).orElseThrow(() -> ApiException.notFound("Xe"));
        if (!u.has(Roles.ADMIN) && (route.getOperatorId() != op || bus.getOperatorId() != op)) {
            throw ApiException.forbidden("Tuyen/xe khong thuoc nha xe cua ban");
        }
        Schedule s = new Schedule();
        s.setRoute(route); s.setBus(bus); s.setDepartureTime(r.departureTime());
        schedules.save(s);
        generator.generateFor(s); // cung transaction -> chuyen + outbox commit cung luc
        return new IdView(s.getId());
    }

    @Transactional
    public void cancelTrip(CurrentUser u, long tripId) {
        long op = operatorOf(u);
        Trip t = trips.findById(tripId).orElseThrow(() -> ApiException.notFound("Chuyen xe"));
        if (!u.has(Roles.ADMIN) && t.getOperatorId() != op) throw ApiException.forbidden("Khong phai chuyen cua nha xe ban");
        if ("CANCELLED".equals(t.getStatus())) return; // bam 2 lan -> khong phat su kien lan nua
        if (!"SCHEDULED".equals(t.getStatus())) throw ApiException.conflict("TRIP_NOT_CANCELLABLE", "Chi huy duoc chuyen chua chay");
        t.setStatus("CANCELLED");
        // Cung transaction: booking-service nhan su kien -> huy moi ve cua chuyen, hoan toan bo tien cho khach
        outbox.append(Topics.TRIP_CANCELLED, t.getId(),
                new Events.TripCancelled(Events.newId(), Instant.now(), t.getId(), t.getOperatorId(), "TRIP_CANCELLED"));
    }

    private long operatorOf(CurrentUser u) {
        u.require(Roles.OPERATOR, Roles.ADMIN);
        if (u.operatorId() != null) return u.operatorId();
        if (u.has(Roles.ADMIN)) return 1L; // admin khong gan nha xe -> mac dinh nha xe 1 (demo)
        throw ApiException.forbidden("Tai khoan chua gan nha xe");
    }
}
