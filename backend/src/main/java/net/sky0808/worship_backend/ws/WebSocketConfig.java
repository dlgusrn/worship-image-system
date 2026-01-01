package net.sky0808.worship_backend.ws;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ImageWsHandler imageWsHandler;

    public WebSocketConfig(ImageWsHandler imageWsHandler) {
        this.imageWsHandler = imageWsHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(imageWsHandler, "/ws")
                .setAllowedOriginPatterns("*");
    }
}
