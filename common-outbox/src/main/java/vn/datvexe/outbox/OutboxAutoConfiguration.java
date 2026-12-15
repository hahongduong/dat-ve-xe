package vn.datvexe.outbox;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Chi can them dependency common-outbox la co OutboxWriter, OutboxRelay, IdempotencyGuard. */
@AutoConfiguration(afterName = {
        "org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
        "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration"})
@EnableScheduling
public class OutboxAutoConfiguration {

    /**
     * Consumer loi: thu lai 3 lan (cach 1s), van loi -> day sang "<topic>.DLT" de dieu tra, khong chan ca partition.
     */
    @Bean
    org.springframework.kafka.listener.CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
        return new org.springframework.kafka.listener.DefaultErrorHandler(
                new org.springframework.kafka.listener.DeadLetterPublishingRecoverer(kafka),
                new org.springframework.util.backoff.FixedBackOff(1000L, 3));
    }

    @Bean
    OutboxWriter outboxWriter(JdbcTemplate jdbc) { return new OutboxWriter(jdbc); }

    @Bean
    IdempotencyGuard idempotencyGuard(JdbcTemplate jdbc) { return new IdempotencyGuard(jdbc); }

    @Bean
    OutboxRelay outboxRelay(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka, PlatformTransactionManager tm) {
        return new OutboxRelay(jdbc, kafka, new TransactionTemplate(tm));
    }
}
