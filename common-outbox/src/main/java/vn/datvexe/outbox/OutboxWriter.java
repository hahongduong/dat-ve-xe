package vn.datvexe.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.event.DomainEvent;
import vn.datvexe.common.event.EventJson;


/**
 * Ghi su kien vao bang outbox_events. BAT BUOC goi ben trong transaction nghiep vu
 * (Propagation.MANDATORY) -> neu transaction rollback thi su kien cung bien mat.
 */
@RequiredArgsConstructor
public class OutboxWriter {
    private final JdbcTemplate jdbc;

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String topic, Object key, DomainEvent event) {
        jdbc.update("INSERT INTO outbox_events(id, topic, msg_key, payload) VALUES (?,?,?,?)",
                event.eventId(), topic, String.valueOf(key), EventJson.write(event));
    }
}
