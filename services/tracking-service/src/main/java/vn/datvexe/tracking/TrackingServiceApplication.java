package vn.datvexe.tracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import vn.datvexe.common.web.CurrentUserResolver;
import vn.datvexe.common.web.GlobalExceptionHandler;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
@Import({GlobalExceptionHandler.class, CurrentUserResolver.class})
public class TrackingServiceApplication {
    public static void main(String[] args) { SpringApplication.run(TrackingServiceApplication.class, args); }
}
