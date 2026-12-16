package vn.datvexe.trip.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.datvexe.trip.domain.Model.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class Repositories {
    private Repositories() {}

    public interface AreaRepo extends JpaRepository<Area, Long> {
        List<Area> findByActiveTrueOrderByProvinceAscIdAsc();
        List<Area> findAllByOrderByProvinceAscIdAsc();
    }

    public interface DriverDocumentRepo extends JpaRepository<DriverDocument, Long> {
        List<DriverDocument> findByDriverIdOrderByDocTypeDesc(Long driverId);
        Optional<DriverDocument> findByDriverIdAndDocType(Long driverId, String docType);
        long countByDriverIdAndDocTypeIn(Long driverId, Collection<String> types);
    }

    public interface DriverRepo extends JpaRepository<Driver, Long> {
        Optional<Driver> findByUserId(Long userId);
        List<Driver> findAllByOrderByIdDesc();
        List<Driver> findByStatusOrderByIdDesc(String status);
        boolean existsByLicenseNumber(String licenseNumber);
    }

    public interface VehicleRepo extends JpaRepository<Vehicle, Long> {
        List<Vehicle> findByDriverIdOrderByIdAsc(Long driverId);
        boolean existsByPlateIgnoreCase(String plate);
    }

    public interface RouteRepo extends JpaRepository<Route, Long> {
        List<Route> findByDriverIdOrderByIdAsc(Long driverId);
    }

    public interface ScheduleRepo extends JpaRepository<Schedule, Long> {
        List<Schedule> findByActiveTrue();
        List<Schedule> findByDriverIdOrderByDepartureTimeAsc(Long driverId);
    }

    public interface OffDayRepo extends JpaRepository<OffDay, Long> {
        List<OffDay> findByDriverIdAndToDateGreaterThanEqualOrderByFromDateAsc(Long driverId, LocalDate from);

        @Query("SELECT o FROM OffDay o WHERE o.driverId = :driverId AND o.fromDate <= :d AND o.toDate >= :d")
        List<OffDay> on(@Param("driverId") Long driverId, @Param("d") LocalDate d);
    }

    public interface TripRepo extends JpaRepository<Trip, Long> {
        boolean existsByScheduleIdAndDepartureTime(Long scheduleId, Instant departureTime);

        @Query("""
                SELECT t FROM Trip t WHERE t.driver.id = :driverId AND t.departureTime >= :from AND t.departureTime < :to
                ORDER BY t.departureTime""")
        List<Trip> forDriver(@Param("driverId") Long driverId, @Param("from") Instant from, @Param("to") Instant to);

        @Query("""
                SELECT t FROM Trip t WHERE t.departureTime >= :from AND t.departureTime < :to
                AND (:driverId IS NULL OR t.driver.id = :driverId) ORDER BY t.departureTime""")
        List<Trip> inRange(@Param("from") Instant from, @Param("to") Instant to, @Param("driverId") Long driverId);

        /** Tim kiem cua khach: chi chuyen tai xe DA XAC NHAN CHAY (OPEN). */
        @Query("""
                SELECT t FROM Trip t WHERE t.status = 'OPEN' AND t.route.originProvince = :origin
                AND t.route.destinationProvince = :destination AND t.departureTime >= :from AND t.departureTime < :to
                ORDER BY t.departureTime""")
        List<Trip> searchable(@Param("origin") String origin, @Param("destination") String destination,
                              @Param("from") Instant from, @Param("to") Instant to);

        /** Chuyen con hieu luc cua tai xe (de kiem tra trung gio). */
        @Query("""
                SELECT t FROM Trip t WHERE t.driver.id = :driverId AND t.status IN :statuses
                AND t.departureTime > :from AND t.departureTime < :to""")
        List<Trip> activeAround(@Param("driverId") Long driverId, @Param("statuses") Collection<String> statuses,
                                @Param("from") Instant from, @Param("to") Instant to);
    }

    public interface RideRequestRepo extends JpaRepository<RideRequest, Long> {
        List<RideRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
        long countByUserIdAndStatusIn(Long userId, Collection<String> statuses);
        long countByCreatedIpAndCreatedAtAfter(String ip, Instant after);
        long countByUserIdAndStatusAndCancelReasonAndCreatedAtAfter(Long userId, String status, String reason, Instant after);

        @Query("SELECT r FROM RideRequest r WHERE r.status = 'OPEN' AND r.departureTime > :now AND r.departureTime < :until ORDER BY r.departureTime")
        List<RideRequest> openBetween(@Param("now") Instant now, @Param("until") Instant until);

        @Query("SELECT r FROM RideRequest r WHERE r.driver.id = :driverId AND r.departureTime >= :from AND r.departureTime < :to ORDER BY r.departureTime")
        List<RideRequest> forDriver(@Param("driverId") Long driverId, @Param("from") Instant from, @Param("to") Instant to);

        @Query("SELECT r FROM RideRequest r WHERE r.departureTime >= :from AND r.departureTime < :to ORDER BY r.departureTime")
        List<RideRequest> inRange(@Param("from") Instant from, @Param("to") Instant to);

        @Query("SELECT r FROM RideRequest r WHERE r.status = 'OPEN' AND r.departureTime < :now")
        List<RideRequest> expired(@Param("now") Instant now);
    }
}
