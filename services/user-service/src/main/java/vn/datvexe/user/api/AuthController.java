package vn.datvexe.user.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.CurrentUser;
import vn.datvexe.user.api.Dtos.*;
import vn.datvexe.user.service.AuthService;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/api/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @GetMapping("/api/users/me")
    public UserView me(CurrentUser user) { return auth.me(user.id()); }

    @GetMapping("/api/users")
    public java.util.List<UserView> staff(CurrentUser user) {
        user.require(Roles.ADMIN);
        return auth.staff();
    }

    @PostMapping("/api/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createStaff(CurrentUser user, @Valid @RequestBody CreateStaffRequest r) {
        user.require(Roles.ADMIN);
        return auth.createStaff(r);
    }
}
