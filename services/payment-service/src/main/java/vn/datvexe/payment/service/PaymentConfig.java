package vn.datvexe.payment.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PaymentConfig {
    @Bean
    PaymentSigner paymentSigner(@Value("${app.payment.hash-secret}") String secret) { return new PaymentSigner(secret); }
}
