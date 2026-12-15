package vn.datvexe.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.datvexe.common.security.Roles;
import vn.datvexe.user.domain.UserRepository;

/** Tai khoan demo (mat khau chung: Demo@1234). Tat bang app.seed-demo-users=false. */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed-demo-users", havingValue = "true")
public class DemoUserSeeder {
    public static final String DEMO_PASSWORD = "Demo@1234";

    @Bean
    ApplicationRunner seedUsers(AuthService auth, UserRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            auth.create("admin@datvexe.vn", DEMO_PASSWORD, "Quan tri vien", null, Roles.ADMIN, null);
            auth.create("nhaxe@datvexe.vn", DEMO_PASSWORD, "Nhan vien nha xe 1", null, Roles.OPERATOR, 1L);
            auth.create("taixe@datvexe.vn", DEMO_PASSWORD, "Tai xe 1", "0900000001", Roles.DRIVER, 1L);
            auth.create("khach@datvexe.vn", DEMO_PASSWORD, "Khach hang demo", "0900000002", Roles.CUSTOMER, null);
            auth.create("khach2@datvexe.vn", DEMO_PASSWORD, "Khach hang demo 2", "0900000003", Roles.CUSTOMER, null);
            log.info("Da tao 5 tai khoan demo (mat khau {})", DEMO_PASSWORD);
        };
    }
}
