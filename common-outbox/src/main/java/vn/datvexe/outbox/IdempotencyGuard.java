package vn.datvexe.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Goi o dau handler (trong cung transaction): tra ve false neu su kien da xu ly -> bo qua.
 * Vi INSERT va xu ly nam chung transaction, neu xu ly loi thi ban ghi cung rollback -> Kafka giao lai se xu ly lai.
 */
@RequiredArgsConstructor
public class IdempotencyGuard {
    private final JdbcTemplate jdbc;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean firstTime(String eventId, String consumer) {
        return jdbc.update("INSERT IGNORE INTO processed_events(event_id, consumer) VALUES (?, ?)",
                eventId, consumer) == 1;
    }
}
