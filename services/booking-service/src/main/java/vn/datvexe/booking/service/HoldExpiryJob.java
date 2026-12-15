package vn.datvexe.booking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.booking.domain.BookingStatus;
import vn.datvexe.booking.domain.Repositories.BookingRepo;

import java.time.Instant;

/**
 * Het 10 phut chua thanh toan -> huy don. Tren Redis hold da tu het han (HEXPIRE), job nay dong bo trang thai
 * trong DB va phat BookingCancelled. Neu thanh toan ve cung luc: @Version tren Booking dam bao chi 1 ben thang.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HoldExpiryJob {
    private final BookingRepo bookings;
    private final SagaHandler saga;
    private final TransactionTemplate tx;

    @Scheduled(fixedDelayString = "${app.booking.expiry-scan-ms:15000}")
    public void expire() {
        for (Long id : bookings.findExpiredHoldIds(Instant.now(), PageRequest.of(0, 200))) {
            try {
                tx.executeWithoutResult(s -> bookings.findById(id)
                        .filter(b -> b.getStatus() == BookingStatus.PENDING_PAYMENT)
                        .ifPresent(b -> saga.cancelPending(b, "HOLD_EXPIRED")));
            } catch (OptimisticLockingFailureException e) {
                log.info("Don {} vua duoc cap nhat boi luong khac (thanh toan?), bo qua", id);
            }
        }
    }
}
