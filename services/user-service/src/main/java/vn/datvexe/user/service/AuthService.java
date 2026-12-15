package vn.datvexe.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datvexe.common.security.JwtSupport;
import vn.datvexe.common.security.Roles;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.user.api.Dtos.*;
import vn.datvexe.user.domain.User;
import vn.datvexe.user.domain.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtSupport jwt;

    @Transactional
    public TokenResponse register(RegisterRequest r) {
        User u = create(r.email(), r.password(), r.fullName(), r.phone(), Roles.CUSTOMER, null);
        return token(u);
    }

    @Transactional
    public UserView createStaff(CreateStaffRequest r) {
        if (!Roles.ADMIN.equals(r.role()) && r.operatorId() == null) {
            throw ApiException.badRequest("OPERATOR_REQUIRED", "Nhan vien/tai xe phai thuoc mot nha xe");
        }
        return view(create(r.email(), r.password(), r.fullName(), r.phone(), r.role(), r.operatorId()));
    }

    public TokenResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                // cung mot thong bao cho ca 2 truong hop -> khong lo email nao ton tai
                .orElseThrow(() -> new ApiException(401, "BAD_CREDENTIALS", "Email hoac mat khau khong dung"));
        return token(u);
    }

    public UserView me(long id) {
        return users.findById(id).map(AuthService::view).orElseThrow(() -> ApiException.notFound("User"));
    }

    User create(String email, String password, String fullName, String phone, String role, Long operatorId) {
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("EMAIL_TAKEN", "Email da duoc dang ky");
        User u = new User();
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setRole(role);
        u.setOperatorId(operatorId);
        return users.save(u);
    }

    private TokenResponse token(User u) {
        String t = jwt.issue(new JwtSupport.Principal(u.getId(), u.getEmail(), List.of(u.getRole()), u.getOperatorId()));
        return new TokenResponse(t, "Bearer", jwt.ttl().toSeconds(), view(u));
    }

    /** Danh sach nhan vien (nha xe, tai xe, quan tri) - khong gom khach hang. */
    public List<UserView> staff() {
        return users.findByRoleNotOrderByIdAsc(Roles.CUSTOMER).stream().map(AuthService::view).toList();
    }

    static UserView view(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.getOperatorId());
    }
}
