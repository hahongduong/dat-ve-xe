package vn.datvexe.ridepool.domain;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.datvexe.ridepool.domain.Entities.*;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public final class Repositories {
    private Repositories() {}

    public interface VehicleRepo extends JpaRepository<PoolVehicle, String> {
        @Query("""
                SELECT v FROM PoolVehicle v WHERE v.active = true AND v.id NOT IN
                (SELECT t.vehicleId FROM PoolTrip t WHERE t.status IN ('PLANNED','DEPARTED'))""")
        List<PoolVehicle> findFree();
    }

    public interface TripRepo extends JpaRepository<PoolTrip, Long> {
        List<PoolTrip> findByStatusAndDepartAtAfter(String status, Instant t);

        @Modifying
        @Query("UPDATE PoolTrip t SET t.status = 'DEPARTED' WHERE t.status = 'PLANNED' AND t.departAt <= :now")
        int markDeparted(@Param("now") Instant now);

        /** Demo: xe xuat phat qua 3 gio coi nhu da xong chuyen -> ranh lai. */
        @Modifying
        @Query("UPDATE PoolTrip t SET t.status = 'COMPLETED' WHERE t.status = 'DEPARTED' AND t.departAt <= :before")
        int markCompleted(@Param("before") Instant before);
    }

    public interface RequestRepo extends JpaRepository<RideRequestEntity, Long> {
        List<RideRequestEntity> findByStatusOrderByLatestPickup(String status, Pageable page);
        List<RideRequestEntity> findByPoolTripIdIn(Collection<Long> tripIds);
        List<RideRequestEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable page);

        @Modifying
        @Query("UPDATE RideRequestEntity r SET r.status = 'EXPIRED' WHERE r.status = 'OPEN' AND r.latestPickup < :now")
        int expire(@Param("now") Instant now);
    }
}
