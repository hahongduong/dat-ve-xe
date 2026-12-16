package vn.datvexe.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;
import vn.datvexe.common.security.JwtSupport;
import vn.datvexe.common.web.Headers;

import java.time.Duration;

@Configuration
public class GatewayConfig {

    @Bean
    JwtSupport jwtSupport(@Value("${app.jwt.secret}") String secret) {
        return new JwtSupport(secret, Duration.ofHours(12));
    }

    /**
     * Khoa rate-limit: theo user neu da dang nhap, nguoc lai theo IP.
     * Header X-User-Id o day la header DO GATEWAY GAN (JwtAuthFilter chay truoc, da xoa header gia mao).
     */
    @Bean
    @org.springframework.context.annotation.Primary
    KeyResolver userOrIpKeyResolver() {
        return exchange -> {
            String uid = exchange.getRequest().getHeaders().getFirst(Headers.USER_ID);
            if (uid != null) return Mono.just("u:" + uid);
            return Mono.just("ip:" + ClientIp.of(exchange));
        };
    }

    /**
     * Khoa rate-limit CHI theo IP: dung cho dat cho, dang ky / dang nhap, dang yeu cau xe.
     * 1 may tao nhieu tai khoan ao van chung 1 IP -> van bi chan.
     */
    @Bean
    KeyResolver ipKeyResolver() {
        return exchange -> Mono.just("ip:" + ClientIp.of(exchange));
    }
}
