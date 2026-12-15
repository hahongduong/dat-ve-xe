package vn.datvexe.realtime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import vn.datvexe.common.security.JwtSupport;

import java.time.Duration;

/**
 * Cong WebSocket duy nhat cua he thong. Cac service nghiep vu KHONG giu ket noi client:
 * chung chi phat su kien Kafka, service nay chuyen tiep xuong trinh duyet qua STOMP.
 */
@SpringBootApplication
@EnableScheduling
public class RealtimeServiceApplication {
    public static void main(String[] args) { SpringApplication.run(RealtimeServiceApplication.class, args); }

    @Bean
    JwtSupport jwtSupport(@Value("${app.jwt.secret}") String secret) { return new JwtSupport(secret, Duration.ofHours(12)); }
}
