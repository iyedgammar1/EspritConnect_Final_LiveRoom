package tn.esprit.gestionfoyer.Configs;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import tn.esprit.gestionfoyer.Services.EventLiveWebSocketHandler;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class EventLiveWebSocketConfig implements WebSocketConfigurer {

    private final EventLiveWebSocketHandler eventLiveWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(eventLiveWebSocketHandler, "/ws/events/live")
                .setAllowedOrigins(
                        "http://localhost:4200",
                        "http://127.0.0.1:4200",
                        "http://localhost:4204",
                        "http://127.0.0.1:4204"
                );
    }
}
