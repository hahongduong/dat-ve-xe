package vn.datvexe.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.datvexe.common.security.JwtSupport;
import vn.datvexe.common.web.CurrentUserResolver;
import vn.datvexe.common.web.GlobalExceptionHandler;

import java.time.Duration;

@SpringBootApplication
@org.springframework.cloud.openfeign.EnableFeignClients
@Import({GlobalExceptionHandler.class, CurrentUserResolver.class})
public class UserServiceApplication {
    public static void main(String[] args) { SpringApplication.run(UserServiceApplication.class, args); }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    JwtSupport jwtSupport(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.ttl}") Duration ttl) {
        return new JwtSupport(secret, ttl);
    }
}
