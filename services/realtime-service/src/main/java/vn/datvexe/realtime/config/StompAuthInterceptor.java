package vn.datvexe.realtime.config;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import vn.datvexe.common.security.JwtSupport;

import java.security.Principal;

/**
 * Xac thuc o buoc STOMP CONNECT (header "Authorization: Bearer ...").
 * - Khong token: van ket noi duoc nhung chi nghe kenh cong khai /topic/**.
 * - Token sai: tu choi ket noi.
 * - /user/queue/** chi danh cho nguoi da dang nhap; Spring tu dinh tuyen ve dung user -> khong nghe len duoc cua nguoi khac.
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {
    private final JwtSupport jwt;

    public record UserPrincipal(String name) implements Principal {
        @Override public String getName() { return name; }
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acc = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acc == null || acc.getCommand() == null) return message;
        if (acc.getCommand() == StompCommand.CONNECT) {
            String auth = acc.getFirstNativeHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                try {
                    acc.setUser(new UserPrincipal(String.valueOf(jwt.verify(auth.substring(7)).userId())));
                } catch (JwtException | IllegalArgumentException e) {
                    throw new MessageDeliveryException("Token khong hop le");
                }
            }
        } else if (acc.getCommand() == StompCommand.SUBSCRIBE) {
            String dest = acc.getDestination() == null ? "" : acc.getDestination();
            boolean ok = dest.startsWith("/topic/") || (dest.startsWith("/user/queue/") && acc.getUser() != null);
            if (!ok) throw new MessageDeliveryException("Khong duoc phep nghe kenh " + dest);
        } else if (acc.getCommand() == StompCommand.SEND) {
            throw new MessageDeliveryException("Kenh chi doc: client khong gui du lieu qua WebSocket");
        }
        return message;
    }
}
