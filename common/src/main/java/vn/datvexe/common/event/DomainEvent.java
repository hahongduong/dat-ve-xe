package vn.datvexe.common.event;

import java.time.Instant;

/** Moi su kien deu co eventId (de consumer chong xu ly trung - idempotent) va thoi diem phat sinh. */
public interface DomainEvent {
    String eventId();
    Instant occurredAt();
}
