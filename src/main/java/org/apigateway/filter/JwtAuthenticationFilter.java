package org.apigateway.filter;

import org.apigateway.exception.JwtErrorHandler;
import org.apigateway.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtErrorHandler errorHandler;

    private static final List<String> publicRoutes =
            List.of("/api/v1/auth/login", "/api/v1/user/admin", "/api/v1/user/member");

    public JwtAuthenticationFilter(JwtErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (publicRoutes.contains(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return errorHandler.unauthorizedHandler(exchange, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        try {
            JwtUtil.validateToken(token);
        } catch (Exception e) {
            log.warn("JWT validation failed for request to {}: {}", path, e.getMessage());
            return errorHandler.unauthorizedHandler(exchange, "Invalid JWT token");
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
