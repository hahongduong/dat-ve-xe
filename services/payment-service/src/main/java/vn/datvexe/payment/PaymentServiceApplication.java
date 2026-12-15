package vn.datvexe.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.datvexe.common.web.CurrentUserResolver;
import vn.datvexe.common.web.GlobalExceptionHandler;

@SpringBootApplication
@Import({GlobalExceptionHandler.class, CurrentUserResolver.class})
public class PaymentServiceApplication {
    public static void main(String[] args) { SpringApplication.run(PaymentServiceApplication.class, args); }

    @Bean
    TransactionTemplate transactionTemplate(PlatformTransactionManager tm) { return new TransactionTemplate(tm); }
}
