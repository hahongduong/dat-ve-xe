package vn.datvexe.user.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    static final String PHONE = "^(0|\\+84)\\d{9}$";

    public record RegisterRequest(@Email(message = "Email không hợp lệ") @NotBlank String email,
                                  @Size(min = 8, max = 72, message = "Mật khẩu từ 8 ký tự") String password,
                                  @NotBlank(message = "Nhập họ tên") @Size(max = 100) String fullName,
                                  @Pattern(regexp = PHONE, message = "Số điện thoại không hợp lệ") String phone) {}

    /** Xe dau tien cua tai xe (giong VehicleInput ben trip-service). */
    public record VehicleInput(@NotBlank String plate, @NotBlank String type, @NotBlank String brandModel, String color,
                               Integer manufactureYear, @NotNull LocalDate registrationExpiry, @NotNull LocalDate insuranceExpiry,
                               List<String> amenities) {}

    public record DriverRegisterRequest(@Email(message = "Email không hợp lệ") @NotBlank String email,
                                        @Size(min = 8, max = 72, message = "Mật khẩu từ 8 ký tự") String password,
                                        @NotBlank(message = "Nhập họ tên") @Size(max = 100) String fullName,
                                        @Pattern(regexp = PHONE, message = "Số điện thoại không hợp lệ") String phone,
                                        @NotBlank(message = "Chọn hạng GPLX") String licenseClass,
                                        @Pattern(regexp = "^\\d{12}$", message = "Số GPLX gồm 12 chữ số") String licenseNumber,
                                        @NotNull(message = "Nhập ngày hết hạn GPLX") LocalDate licenseExpiry,
                                        @NotNull(message = "Nhập thông tin xe") @Valid VehicleInput vehicle,
                                        @AssertTrue(message = "Cần cam kết thông tin GPLX và xe là chính xác") boolean commitment) {}

    /** portal: cong dang nhap. Tai khoan khac vai tro cua cong se bi tu choi. */
    public record LoginRequest(@NotBlank String login, @NotBlank String password,
                               @Pattern(regexp = "CUSTOMER|DRIVER|ADMIN") String portal) {}

    public record UserView(long id, String email, String fullName, String phone, String role, Long operatorId,
                           String status, String statusNote, Instant createdAt, Instant lastLoginAt) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds, UserView user) {}

    public record StatusRequest(@Pattern(regexp = "ACTIVE|LOCKED|REJECTED") String status, @Size(max = 255) String note) {}
}
