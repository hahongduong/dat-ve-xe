package vn.datvexe.gateway;

import org.springframework.web.server.ServerWebExchange;

/**
 * IP that cua client. Mac dinh lay dia chi ket noi TCP (khong gia mao duoc).
 * Chi khi gateway dung sau reverse proxy / load balancer tin cay moi bat TRUST_FORWARDED_FOR=true de doc
 * X-Forwarded-For (lay phan tu dau). Bat khi khong co proxy -> client tu dien IP bat ky de lach gioi han.
 */
final class ClientIp {
    private ClientIp() {}

    static final boolean TRUST_FORWARDED = Boolean.parseBoolean(System.getenv().getOrDefault("TRUST_FORWARDED_FOR", "false"));

    static String of(ServerWebExchange exchange) {
        if (TRUST_FORWARDED) {
            String xff = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        }
        var addr = exchange.getRequest().getRemoteAddress();
        return addr == null || addr.getAddress() == null ? "unknown" : addr.getAddress().getHostAddress();
    }
}
