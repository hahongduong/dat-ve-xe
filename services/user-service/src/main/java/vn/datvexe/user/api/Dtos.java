package vn.datvexe.user.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@Email @NotBlank String email,
                                  @Size(min = 8, message = "Mat khau toi thieu 8 ky tu") String password,
                                  @NotBlank String fullName,
                                  @Pattern(regexp = "^(0|\\+84)\\d{9}$", message = "So dien thoai khong hop le") String phone) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    /** Admin tao tai khoan nhan vien nha xe / tai xe. */
    public record CreateStaffRequest(@Email @NotBlank String email, @Size(min = 8) String password,
                                     @NotBlank String fullName, String phone,
                                     @Pattern(regexp = "OPERATOR|DRIVER|ADMIN") String role, Long operatorId) {}

    public record UserView(long id, String email, String fullName, String phone, String role, Long operatorId) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds, UserView user) {}
}
