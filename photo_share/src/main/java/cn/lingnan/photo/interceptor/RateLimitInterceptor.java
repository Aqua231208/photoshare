package cn.lingnan.photo.interceptor;

import cn.lingnan.photo.annotation.RateLimit;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.util.ResultCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 基于滑动窗口的简易 API 限流拦截器
 */
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        String clientIp = getClientIp(request);
        String key = clientIp + ":" + request.getRequestURI();
        int maxRequests = rateLimit.maxRequests();
        int windowSeconds = rateLimit.windowSeconds();

        long now = System.currentTimeMillis();
        WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter(now, windowSeconds * 1000L));

        synchronized (counter) {
            counter.resetIfExpired(now);
            if (counter.count() >= maxRequests) {
                throw new BusinessException(ResultCodeEnum.SERVER_ERROR.getCode(), "请求过于频繁，请稍后再试");
            }
            counter.increment();
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static class WindowCounter {
        private final long windowMs;
        private long windowStart;
        private final AtomicInteger count;

        WindowCounter(long now, long windowMs) {
            this.windowMs = windowMs;
            this.windowStart = now;
            this.count = new AtomicInteger(0);
        }

        void resetIfExpired(long now) {
            if (now - windowStart > windowMs) {
                windowStart = now;
                count.set(0);
            }
        }

        int count() {
            return count.get();
        }

        void increment() {
            count.incrementAndGet();
        }
    }
}
