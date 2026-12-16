package vn.datvexe.common.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/** Dinh dang loi thong nhat cho moi service servlet. Kich hoat bang @Import(GlobalExceptionHandler.class). */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ErrorBody(Instant timestamp, int status, String code, String message, Map<String, String> fields) {}

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorBody> handleApi(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ErrorBody(Instant.now(), e.status(), e.code(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> fields = e.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(f -> f.getField(), f -> String.valueOf(f.getDefaultMessage()), (a, b) -> a));
        String first = e.getBindingResult().getFieldErrors().stream().findFirst()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).orElse("");
        return ResponseEntity.badRequest().body(new ErrorBody(Instant.now(), 400, "VALIDATION_FAILED",
                "Dữ liệu không hợp lệ" + (first.isEmpty() ? "" : " (" + first + ")"), fields));
    }

    /** JSON sai dinh dang / sai kieu (vd ngay khong hop le). */
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> handleUnreadable(Exception e) {
        return ResponseEntity.badRequest().body(new ErrorBody(Instant.now(), 400, "BAD_REQUEST", "Dữ liệu gửi lên không đúng định dạng", Map.of()));
    }
}
