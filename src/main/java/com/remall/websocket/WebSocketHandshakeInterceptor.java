package com.remall.websocket;

import com.remall.common.util.JwtUtils;
import lombok.RequiredArgsConstructor; // Using Lombok for constructor injection
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URI;
import java.util.Map;

/**
 * WebSocket Handshake Interceptor
 * Validates JWT token from URL query parameters before allowing connection
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtils jwtUtils;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        URI uri = request.getURI();
        String query = uri.getQuery();

        if (query == null || !query.contains("token=")) {
            log.warn("WebSocket handshake failed: No token provided");
            return false;
        }

        // Simple parsing of query string
        // Assuming format: token=xxxxx
        String token = null;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=");
            if (keyValue.length == 2 && "token".equals(keyValue[0])) {
                token = keyValue[1];
                break;
            }
        }

        if (token != null && jwtUtils.validateToken(token)) {
            Long userId = jwtUtils.extractUserId(token);
            String username = jwtUtils.extractUsername(token);

            // Store user info in WebSocket session attributes
            attributes.put("userId", userId);
            attributes.put("username", username);

            log.info("WebSocket handshake success: User {} ({})", username, userId);
            return true;
        }

        log.warn("WebSocket handshake failed: Invalid token");
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, Exception exception) {
        // No action needed after handshake
    }
}
