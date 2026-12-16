package vn.datvexe.user.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.common.web.Headers;
import vn.datvexe.user.api.Dtos.*;
import vn.datvexe.user.service.AuthService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    /** Cong KHACH HANG. */
    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest r, HttpServletRequest http) {
        return auth.registerCustomer(r, http.getHeader(Headers.CLIENT_IP));
    }

    /** Cong TAI XE: dang ky kem GPLX va xe, cho quan tri vien duyet. */
    @PostMapping("/api/auth/register/driver")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse registerDriver(@Valid @RequestBody DriverRegisterRequest r, HttpServletRequest http) {
        return auth.registerDriver(r, http.getHeader(Headers.CLIENT_IP));
    }

    /** Dang nhap theo cong (portal = CUSTOMER | DRIVER | ADMIN). Quan tri khong co dang ky. */
    @PostMapping("/api/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @GetMapping("/api/users/me")
    public UserView me(CurrentUser user) { return auth.me(user.id()); }

    @GetMapping("/api/users")
    public List<UserView> list(CurrentUser user, @RequestParam(required = false) String role, @RequestParam(required = false) String status) {
        user.require(Roles.ADMIN);
        return auth.list(role, status);
    }

    /** Quan tri: duyet tai xe (ACTIVE), tu choi (REJECTED), khoa (LOCKED). */
    @PostMapping("/api/users/{id}/status")
    public UserView setStatus(CurrentUser user, @PathVariable long id, @Valid @RequestBody StatusRequest r) {
        user.require(Roles.ADMIN);
        return auth.setStatus(user.id(), id, r);
    }
}
