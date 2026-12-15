package vn.datvexe.realtime.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

/**
 * Kenh STOMP:
 *   /topic/trips/{tripId}/seats      so do ghe (cong khai)
 *   /topic/trips/{tripId}/location   vi tri xe (cong khai)
 *   /topic/ridepool/{poolTripId}     lo trinh xe ghep
 *   /user/queue/bookings             trang thai don CUA TOI (can JWT)
 *   /user/queue/payments             link thanh toan cua toi
 *   /user/queue/ridepool             ket qua ghep xe cua toi
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final StompAuthInterceptor auth;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue").setHeartbeatValue(new long[]{10_000, 10_000})
                .setTaskScheduler(new org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler() {{ initialize(); }});
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(auth);
    }

    /** Backpressure: client cham khong duoc lam phinh bo nho server. */
    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration r) {
        r.setSendBufferSizeLimit(512 * 1024).setSendTimeLimit(10_000).setMessageSizeLimit(64 * 1024);
    }
}
