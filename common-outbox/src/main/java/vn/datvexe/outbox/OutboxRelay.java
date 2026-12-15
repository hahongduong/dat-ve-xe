package vn.datvexe.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Doc outbox chua gui -> day len Kafka -> danh dau da gui.
 * FOR UPDATE SKIP LOCKED: chay nhieu instance song song ma khong gui trung cung 1 dong.
 * Dam bao "at-least-once"; phia consumer chong trung bang IdempotencyGuard.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:300}")
    public void relay() {
        Integer sent;
        do {
            sent = tx.execute(s -> publishBatch());
        } while (sent != null && sent == 100);
    }

    private int publishBatch() {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT id, topic, msg_key, payload FROM outbox_events
                WHERE published_at IS NULL ORDER BY created_at LIMIT 100 FOR UPDATE SKIP LOCKED""");
        for (Map<String, Object> r : rows) {
            String id = (String) r.get("id");
            try {
                kafka.send((String) r.get("topic"), (String) r.get("msg_key"), (String) r.get("payload"))
                        .get(5, TimeUnit.SECONDS);
                jdbc.update("UPDATE outbox_events SET published_at = UTC_TIMESTAMP(6) WHERE id = ?", id);
            } catch (Exception e) {
                jdbc.update("UPDATE outbox_events SET attempts = attempts + 1 WHERE id = ?", id);
                log.warn("Gui outbox {} that bai, se thu lai: {}", id, e.getMessage());
                return 0; // dung lai de giu thu tu, lan poll sau thu tiep
            }
        }
        return rows.size();
    }

    /** Don dep su kien da gui qua 3 ngay. */
    @Scheduled(cron = "0 15 3 * * *")
    public void cleanup() {
        jdbc.update("DELETE FROM outbox_events WHERE published_at < UTC_TIMESTAMP(6) - INTERVAL 3 DAY");
        jdbc.update("DELETE FROM processed_events WHERE processed_at < UTC_TIMESTAMP(6) - INTERVAL 7 DAY");
    }
}
