package vn.datvexe.common.web;

import java.util.Arrays;
import java.util.List;

/** Nguoi dung hien tai, dung tu header gateway gan vao. */
public record CurrentUser(long id, String email, List<String> roles, Long operatorId) {

    public static CurrentUser of(String id, String email, String roles, String operatorId) {
        if (id == null || id.isBlank()) throw new ApiException(401, "UNAUTHENTICATED", "Can dang nhap");
        return new CurrentUser(Long.parseLong(id), email,
                roles == null ? List.of() : Arrays.asList(roles.split(",")),
                operatorId == null || operatorId.isBlank() ? null : Long.parseLong(operatorId));
    }

    public boolean has(String role) { return roles.contains(role); }

    public void require(String... anyRole) {
        for (String r : anyRole) if (has(r)) return;
        throw ApiException.forbidden("Can quyen " + String.join("/", anyRole));
    }
}
