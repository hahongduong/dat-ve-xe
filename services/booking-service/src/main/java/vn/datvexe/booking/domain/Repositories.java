package vn.datvexe.booking.domain;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class Repositories {
    private Repositories() {}

    public interface TripInventoryRepo extends JpaRepository<TripInventory, Long> {
        List<TripInventory> findByDepartureTimeAfter(Instant t);
    }

    public interface BookingRepo extends JpaRepository<Booking, Long> {
        Optional<Booking> findByUserIdAndIdempotencyKey(Long userId, String key);
        List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable page);
        List<Booking> findByTripIdAndStatusIn(Long tripId, java.util.Collection<BookingStatus> statuses);
        List<Booking> findByTripIdAndStatusOrderByFromStopAsc(Long tripId, BookingStatus status);
        Optional<Booking> findByTripIdAndTicketCode(Long tripId, String ticketCode);

        /**
         * Doi soat doanh thu theo nha xe. Ve da huy boi khach van tinh phi dich vu nen tang giu lai.
         * Cot: operator_id, so ve, gia ve, phi dich vu, hoa hong, tra nha xe, phi giu lai tu ve huy.
         */
        @Query(value = """
                SELECT operator_id,
                       SUM(CASE WHEN status = 'CONFIRMED' THEN 1 ELSE 0 END),
                       COALESCE(SUM(CASE WHEN status = 'CONFIRMED' THEN ticket_amount END), 0),
                       COALESCE(SUM(CASE WHEN status = 'CONFIRMED' THEN service_fee END), 0),
                       COALESCE(SUM(CASE WHEN status = 'CONFIRMED' THEN commission_amount END), 0),
                       COALESCE(SUM(CASE WHEN status = 'CONFIRMED' THEN operator_payout END), 0),
                       COALESCE(SUM(CASE WHEN status = 'CANCELLED' AND cancel_reason = 'USER_CANCELLED'
                                         AND refund_amount IS NOT NULL THEN service_fee END), 0)
                FROM bookings
                WHERE created_at >= :from AND created_at < :to
                  AND (:operatorId IS NULL OR operator_id = :operatorId)
                GROUP BY operator_id ORDER BY operator_id""", nativeQuery = true)
        List<Object[]> revenue(@Param("from") Instant from, @Param("to") Instant to, @Param("operatorId") Long operatorId);

        @Query("SELECT b.id FROM Booking b WHERE b.status = 'PENDING_PAYMENT' AND b.holdExpiresAt < :now")
        List<Long> findExpiredHoldIds(@Param("now") Instant now, Pageable page);
    }

    /** trip_seats thao tac bang query thuan de co UPDATE co dieu kien (khong can entity). */
    public interface TripSeatRepo extends org.springframework.data.repository.Repository<TripInventory, Long> {
        @Modifying
        @Query(value = """
                INSERT IGNORE INTO trip_seats(trip_id, seat_no)
                SELECT :tripId, n FROM (WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < :seatCount)
                                        SELECT n FROM seq) s""", nativeQuery = true)
        int initSeats(@Param("tripId") long tripId, @Param("seatCount") int seatCount);

        /** CHONG BAN TRUNG o tang DB: chi cap nhat khi khong chang nao trong mask da ban. Tra ve 1 = thanh cong. */
        @Modifying
        @Query(value = """
                UPDATE trip_seats SET sold_mask = sold_mask | :mask, version = version + 1
                WHERE trip_id = :tripId AND seat_no = :seatNo AND (sold_mask & :mask) = 0""", nativeQuery = true)
        int markSold(@Param("tripId") long tripId, @Param("seatNo") int seatNo, @Param("mask") long mask);

        @Modifying
        @Query(value = """
                UPDATE trip_seats SET sold_mask = sold_mask & ~:mask, version = version + 1
                WHERE trip_id = :tripId AND seat_no = :seatNo""", nativeQuery = true)
        int unmarkSold(@Param("tripId") long tripId, @Param("seatNo") int seatNo, @Param("mask") long mask);

        @Query(value = "SELECT seat_no, sold_mask FROM trip_seats WHERE trip_id = :tripId AND sold_mask <> 0", nativeQuery = true)
        List<Object[]> soldSeats(@Param("tripId") long tripId);
    }
}
