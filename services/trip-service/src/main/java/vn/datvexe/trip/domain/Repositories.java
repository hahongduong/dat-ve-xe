package vn.datvexe.trip.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public final class Repositories {
    private Repositories() {}

    public interface OperatorRepo extends JpaRepository<Operator, Long> {}

    public interface StopRepo extends JpaRepository<Stop, Long> {
        List<Stop> findByProvinceIgnoreCase(String province);
    }

    public interface RouteRepo extends JpaRepository<Route, Long> {
        List<Route> findByOperatorId(Long operatorId);

        /** Cac tuyen di qua stop A roi moi toi stop B (dung de tim chuyen theo chang). */
        @Query("""
                SELECT DISTINCT r FROM Route r JOIN r.stops a JOIN r.stops b
                WHERE a.stop.id IN :fromStops AND b.stop.id IN :toStops AND a.stopOrder < b.stopOrder""")
        List<Route> findRoutesServing(@Param("fromStops") List<Long> fromStops, @Param("toStops") List<Long> toStops);
    }

    public interface BusRepo extends JpaRepository<Bus, Long> {
        List<Bus> findByOperatorId(Long operatorId);
    }

    public interface ScheduleRepo extends JpaRepository<Schedule, Long> {
        List<Schedule> findByActiveTrue();
        List<Schedule> findAllByOrderByIdAsc();
        List<Schedule> findByRouteOperatorIdOrderByIdAsc(Long operatorId);
    }

    public interface TripRepo extends JpaRepository<Trip, Long> {
        boolean existsByScheduleIdAndDepartureTime(Long scheduleId, Instant departureTime);

        /** Trang quan tri: chuyen trong khoang thoi gian; operatorId = null -> toan san (ADMIN). */
        @Query("""
                SELECT t FROM Trip t WHERE t.departureTime >= :from AND t.departureTime < :to
                AND (:operatorId IS NULL OR t.operatorId = :operatorId) ORDER BY t.departureTime""")
        List<Trip> findForManagement(@Param("from") Instant from, @Param("to") Instant to, @Param("operatorId") Long operatorId);

        @Query("""
                SELECT t FROM Trip t WHERE t.route.id IN :routeIds AND t.status = 'SCHEDULED'
                AND t.departureTime BETWEEN :from AND :to ORDER BY t.departureTime""")
        List<Trip> findForSearch(@Param("routeIds") List<Long> routeIds, @Param("from") Instant from, @Param("to") Instant to);
    }
}
