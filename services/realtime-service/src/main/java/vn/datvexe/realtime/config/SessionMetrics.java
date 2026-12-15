package vn.datvexe.realtime.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.concurrent.atomic.AtomicInteger;

/** Gauge "realtime_ws_sessions" tren Prometheus/Grafana: so ket noi WebSocket dang mo. */
@Component
public class SessionMetrics {
    private final AtomicInteger sessions = new AtomicInteger();

    public SessionMetrics(MeterRegistry registry) {
        registry.gauge("realtime_ws_sessions", sessions);
    }

    @EventListener public void connected(SessionConnectedEvent e) { sessions.incrementAndGet(); }
    @EventListener public void disconnected(SessionDisconnectEvent e) { sessions.decrementAndGet(); }
}
