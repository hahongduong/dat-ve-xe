package vn.datvexe.common.web;

/**
 * Header do API Gateway gan vao sau khi xac thuc JWT.
 * Service phia sau CHI tin cac header nay vi chung chi nhan request tu mang noi bo (qua gateway).
 */
public final class Headers {
    private Headers() {}
    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLES = "X-User-Roles";
    public static final String OPERATOR_ID = "X-Operator-Id";
    /** IP that cua client (gateway gan, xoa gia tri client tu gui) - dung de chong spam theo IP. */
    public static final String CLIENT_IP = "X-Client-Ip";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
}
