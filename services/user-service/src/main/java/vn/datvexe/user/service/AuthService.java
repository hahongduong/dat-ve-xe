package vn.datvexe.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.security.JwtSupport;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.user.api.Dtos.*;
import vn.datvexe.user.client.TripClient;
import vn.datvexe.user.domain.User;
import vn.datvexe.user.domain.UserRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Tai khoan theo 3 cong rieng:
 *   - Khach hang: tu dang ky, dung ngay.
 *   - Tai xe: tu dang ky kem GPLX + xe (trip-service kiem tra hang GPLX du cho so cho), trang thai CHO DUYET:
 *     duoc dang nhap de chuan bi tuyen / ke hoach nhung chua xac nhan chay duoc cho toi khi quan tri vien duyet.
 *   - Quan tri: KHONG dang ky duoc, chi dang nhap.
 * Moi cong chi nhan dung vai tro cua no.
 */
@Service
@RequiredArgsConstructor
public class AuthService {
    static final int MAX_FAILED_LOGINS = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);
    static final int MAX_ACCOUNTS_PER_IP_PER_DAY = 5;
    static final Map<String, String> PORTAL_NAME = Map.of(Roles.CUSTOMER, "khách hàng", Roles.DRIVER, "tài xế", Roles.ADMIN, "quản trị");

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtSupport jwt;
    private final TripClient trip;

    @Transactional
    public TokenResponse registerCustomer(RegisterRequest r, String ip) {
        User u = create(r.email(), r.password(), r.fullName(), r.phone(), Roles.CUSTOMER, User.ACTIVE, ip);
        return token(u);
    }

    @Transactional
    public TokenResponse registerDriver(DriverRegisterRequest r, String ip) {
        User u = create(r.email(), r.password(), r.fullName(), r.phone(), Roles.DRIVER, User.PENDING, ip);
        u.setStatusNote("Chờ quản trị viên đối chiếu GPLX và giấy tờ xe");
        users.flush(); // can id truoc khi tao ho so
        // trip-service kiem tra: hang GPLX con han, du hang cho so cho cua xe, bien so chua dang ky... Loi -> rollback tai khoan
        long driverId = trip.registerDriver(new TripClient.NewDriver(u.getId(), u.getFullName(), u.getPhone(), r.licenseClass(),
                r.licenseNumber(), r.licenseExpiry(), r.vehicle())).id();
        u.setOperatorId(driverId);
        return token(u);
    }

    /**
     * Dang nhap bang email hoac so dien thoai. Sai 5 lan -> khoa 15 phut (chong do mat khau).
     * Cung 1 thong bao cho "khong co tai khoan" va "sai mat khau" -> khong lo tai khoan nao ton tai.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse login(LoginRequest r) {
        String login = r.login().trim();
        User u = (login.contains("@") ? users.findByEmailIgnoreCase(login) : users.findFirstByPhone(normalizePhone(login)))
                .orElseThrow(AuthService::badCredentials);
        Instant now = Instant.now();
        if (u.getLockedUntil() != null && u.getLockedUntil().isAfter(now)) {
            throw new ApiException(429, "TEMPORARILY_LOCKED", "Đăng nhập sai quá nhiều lần. Thử lại sau "
                    + Math.max(1, Duration.between(now, u.getLockedUntil()).toMinutes()) + " phút.");
        }
        if (!encoder.matches(r.password(), u.getPasswordHash())) {
            u.setFailedLogins(u.getFailedLogins() + 1);
            if (u.getFailedLogins() >= MAX_FAILED_LOGINS) { u.setLockedUntil(now.plus(LOCK_TIME)); u.setFailedLogins(0); }
            throw badCredentials();
        }
        if (!u.getRole().equals(r.portal())) {
            throw new ApiException(403, "WRONG_PORTAL", "Đây là tài khoản " + PORTAL_NAME.getOrDefault(u.getRole(), u.getRole())
                    + ". Vui lòng đăng nhập ở cổng " + PORTAL_NAME.getOrDefault(u.getRole(), u.getRole()) + ".");
        }
        if (User.LOCKED.equals(u.getStatus())) throw ApiException.forbidden("Tài khoản đã bị khóa" + note(u));
        if (User.REJECTED.equals(u.getStatus())) throw ApiException.forbidden("Hồ sơ đăng ký bị từ chối" + note(u));
        u.setFailedLogins(0);
        u.setLockedUntil(null);
        u.setLastLoginAt(now);
        return token(u);
    }

    private static String note(User u) { return u.getStatusNote() == null ? "" : ": " + u.getStatusNote(); }

    private static ApiException badCredentials() {
        return new ApiException(401, "BAD_CREDENTIALS", "Email/số điện thoại hoặc mật khẩu không đúng");
    }

    public UserView me(long id) {
        return users.findById(id).map(AuthService::view).orElseThrow(() -> ApiException.notFound("Tài khoản"));
    }

    // ------------------- quan tri -------------------
    public List<UserView> list(String role, String status) {
        List<User> all = status != null && !status.isBlank() ? users.findByStatusOrderByIdDesc(status)
                : role != null && !role.isBlank() ? users.findByRoleOrderByIdDesc(role) : users.findAllByOrderByIdDesc();
        return all.stream().filter(u -> role == null || role.isBlank() || u.getRole().equals(role)).map(AuthService::view).toList();
    }

    /** Duyet / khoa / tu choi. Tai xe: dong bo trang thai ho so ben trip-service (ACTIVE moi duoc xac nhan chay). */
    @Transactional
    public UserView setStatus(long adminId, long userId, StatusRequest r) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("Tài khoản"));
        if (u.getId() == adminId) throw ApiException.badRequest("SELF", "Không thể tự đổi trạng thái tài khoản của mình");
        if (Roles.ADMIN.equals(u.getRole())) throw ApiException.forbidden("Không đổi trạng thái tài khoản quản trị");
        u.setStatus(r.status());
        u.setStatusNote(r.note());
        if (Roles.DRIVER.equals(u.getRole())) {
            trip.driverStatus(u.getId(), new TripClient.StatusInput(User.ACTIVE.equals(r.status()) ? "ACTIVE" : "LOCKED"));
        }
        return view(u);
    }

    User create(String email, String password, String fullName, String phone, String role, String status, String ip) {
        if (ip != null && users.countByRegisterIpAndCreatedAtAfter(ip, Instant.now().minus(Duration.ofDays(1))) >= MAX_ACCOUNTS_PER_IP_PER_DAY) {
            throw new ApiException(429, "IP_RATE_LIMIT", "Mạng của bạn đã tạo quá nhiều tài khoản hôm nay. Vui lòng thử lại sau.");
        }
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("EMAIL_TAKEN", "Email đã được đăng ký");
        String p = normalizePhone(phone);
        if (users.existsByPhone(p)) throw ApiException.conflict("PHONE_TAKEN", "Số điện thoại đã được đăng ký");
        User u = new User();
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(fullName.trim());
        u.setPhone(p);
        u.setRole(role);
        u.setStatus(status);
        u.setRegisterIp(ip);
        return users.save(u);
    }

    /** +84912345678 -> 0912345678 */
    static String normalizePhone(String p) {
        if (p == null) return null;
        String s = p.replaceAll("[\\s.-]", "");
        return s.startsWith("+84") ? "0" + s.substring(3) : s;
    }

    private TokenResponse token(User u) {
        String t = jwt.issue(new JwtSupport.Principal(u.getId(), u.getEmail(), List.of(u.getRole()), u.getOperatorId()));
        return new TokenResponse(t, "Bearer", jwt.ttl().toSeconds(), view(u));
    }

    static UserView view(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.getOperatorId(),
                u.getStatus(), u.getStatusNote(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
