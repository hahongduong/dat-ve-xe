package vn.datvexe.gateway;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import vn.datvexe.common.security.JwtSupport;
import vn.datvexe.common.web.Headers;

import java.util.List;

/**
 * Xac thuc JWT tap trung tai gateway.
 * 1. LUON xoa header X-User-* client tu gui len (chong gia mao danh tinh).
 * 2. Neu co Bearer token hop le -> gan X-User-Id, X-User-Email, X-User-Roles, X-Operator-Id.
 * 2b. Gan X-Client-Ip = IP that cua client (xoa gia tri client tu gui).
 * 3. Duong dan khong public ma khong co token hop le -> 401.
 * Phan quyen chi tiet (role) do tung service tu kiem tra.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final JwtSupport jwt;

    /** Cac duong dan khong can dang nhap. */
    static boolean isPublic(HttpMethod method, String path) {
        if (path.startsWith("/api/auth/")) return true;
        if (path.startsWith("/api/payments/callback") || path.startsWith("/api/payments/mock-gateway")) return true;
        if (path.startsWith("/ws") || path.startsWith("/demo") || path.startsWith("/actuator")) return true;
        if (method == HttpMethod.GET) {
            return path.startsWith("/api/trips/") || path.equals("/api/areas") || path.equals("/api/meta")
                    || path.equals("/api/ride-requests/estimate")
                    || path.startsWith("/api/bookings/trips/")      // so do ghe
                    || path.equals("/api/bookings/availability")    // so cho trong
                    || path.startsWith("/api/tracking/trips/");
        }
        return false;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        ServerHttpRequest.Builder b = req.mutate().headers(h -> {
            h.remove(Headers.USER_ID);
            h.remove(Headers.USER_EMAIL);
            h.remove(Headers.USER_ROLES);
            h.remove(Headers.OPERATOR_ID);
            h.remove(Headers.CLIENT_IP);
        });
        // IP that cua client (do gateway xac dinh, client khong gia mao duoc) -> cac service chong spam theo IP
        b.header(Headers.CLIENT_IP, ClientIp.of(exchange));

        String auth = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        boolean authenticated = false;
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                JwtSupport.Principal p = jwt.verify(auth.substring(7));
                b.header(Headers.USER_ID, String.valueOf(p.userId()));
                b.header(Headers.USER_EMAIL, p.email());
                b.header(Headers.USER_ROLES, String.join(",", p.roles() == null ? List.of() : p.roles()));
                if (p.operatorId() != null) b.header(Headers.OPERATOR_ID, String.valueOf(p.operatorId()));
                authenticated = true;
            } catch (JwtException | IllegalArgumentException e) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
        }
        if (!authenticated && !isPublic(req.getMethod(), req.getPath().value())) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange.mutate().request(b.build()).build());
    }

    @Override
    public int getOrder() { return Ordered.HIGHEST_PRECEDENCE + 10; }
}
