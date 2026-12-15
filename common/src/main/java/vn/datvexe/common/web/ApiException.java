package vn.datvexe.common.web;

/** Loi nghiep vu co ma HTTP + ma loi on dinh cho client. */
public class ApiException extends RuntimeException {
    private final int status;
    private final String code;

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ApiException notFound(String what) { return new ApiException(404, "NOT_FOUND", what + " khong ton tai"); }
    public static ApiException conflict(String code, String msg) { return new ApiException(409, code, msg); }
    public static ApiException badRequest(String code, String msg) { return new ApiException(400, code, msg); }
    public static ApiException forbidden(String msg) { return new ApiException(403, "FORBIDDEN", msg); }

    public int status() { return status; }
    public String code() { return code; }
}
