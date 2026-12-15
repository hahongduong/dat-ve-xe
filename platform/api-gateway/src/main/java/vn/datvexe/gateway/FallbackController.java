package vn.datvexe.gateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Circuit breaker mo -> tra loi nhanh thay vi de client cho timeout. */
@RestController
public class FallbackController {
    @RequestMapping("/fallback/unavailable")
    public ResponseEntity<Map<String, String>> unavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("code", "SERVICE_UNAVAILABLE", "message", "He thong dang qua tai, vui long thu lai sau it phut"));
    }
}
