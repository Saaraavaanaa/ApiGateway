package org.apigateway.filter;

import org.apigateway.exception.RateLimitErrorHandler;
import org.apigateway.util.RequestInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimitErrorHandler errorHandler;

    public RateLimitFilter(RateLimitErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    private final ConcurrentHashMap<String, RequestInfo> requestCounts = new ConcurrentHashMap<>();

    private static final int MAX_REQUESTS = 5;
    private static final long WINDOW_TIME = 5 * 60 * 1000; // 5 minutes

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String clientIp = exchange.getRequest()
                .getRemoteAddress()
                .getAddress()
                .getHostAddress();

        long currentTime = System.currentTimeMillis();

        requestCounts.putIfAbsent(clientIp, new RequestInfo(0, currentTime));

        RequestInfo info = requestCounts.get(clientIp);

        synchronized (info) {

            if (currentTime - info.getStartTime() > WINDOW_TIME) {

                // Reset after window
                info.reset(currentTime);

            } else {

                info.increment();

                if (info.getCount() > MAX_REQUESTS) {
                    log.warn("Rate limit exceeded for IP {}", clientIp);
                    return errorHandler.tooManyRequestsHandler(
                            exchange,
                            "Security Alert: Too many requests from IP " + clientIp
                    );
                }
            }
        }

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
