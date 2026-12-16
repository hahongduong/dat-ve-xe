package vn.datvexe.user.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.user.api.Dtos.VehicleInput;

import java.io.InputStream;
import java.time.LocalDate;

/** Goi API noi bo cua trip-service: tao ho so tai xe + xe, dong bo trang thai duyet. */
@FeignClient(name = "trip-service", contextId = "tripInternal", configuration = TripClient.Config.class)
public interface TripClient {

    record NewDriver(long userId, String fullName, String phone, String licenseClass, String licenseNumber,
                     LocalDate licenseExpiry, VehicleInput vehicle) {}
    record IdView(long id) {}
    record StatusInput(String status) {}

    @PostMapping("/internal/drivers")
    IdView registerDriver(@RequestBody NewDriver d);

    @PostMapping("/internal/drivers/by-user/{userId}/status")
    IdView driverStatus(@PathVariable("userId") long userId, @RequestBody StatusInput s);

    /** Loi nghiep vu cua trip-service (GPLX khong du hang, bien so trung...) -> chuyen nguyen van cho client. */
    class Config {
        @Bean
        ErrorDecoder tripErrorDecoder(ObjectMapper om) {
            return (method, r) -> decode(om, r);
        }

        static Exception decode(ObjectMapper om, Response r) {
            try (InputStream in = r.body() == null ? null : r.body().asInputStream()) {
                if (in != null && r.status() < 500) {
                    JsonNode n = om.readTree(in);
                    return new ApiException(r.status(), n.path("code").asText("TRIP_SERVICE_ERROR"), n.path("message").asText("Lỗi dữ liệu tài xế"));
                }
            } catch (Exception ignored) { /* roi xuong loi chung */ }
            return new ApiException(503, "TRIP_SERVICE_UNAVAILABLE", "Hệ thống tạm thời bận, vui lòng thử lại");
        }
    }
}
