package com.aistudymentor.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;

@Configuration
public class RequestLimits implements WebMvcConfigurer, HandlerInterceptor {
    private final Map<String, Integer> requests = new HashMap<>();
    private long minute;
    private final Semaphore models = new Semaphore(4);
    private static final String PERMIT = RequestLimits.class.getName();

    @Value("${app.auth-per-minute:30}")
    private int authLimit;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    synchronized boolean allow(String key, int limit, long now) {
        if (minute != now) {
            minute = now;
            requests.clear();
        }
        if (requests.size() >= 10000 && !requests.containsKey(key)) return false;
        return requests.merge(key, 1, Integer::sum) <= limit;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws java.io.IOException {
        String path = (String) request.getAttribute(
                org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (path == null) path = request.getServletPath();
        boolean auth = path.matches(".*/auth/(login|register|refresh)/?");
        boolean model = path.matches(".*/(quiz|final-quiz|ask|messages|tasks|message|analysis|recommendations|study-plan|summarize|upload)/?")
                || ("POST".equals(request.getMethod()) && path.endsWith("/materials"));
        if (!auth && !model) return true;

        String key = auth ? "auth-" + request.getRemoteAddr() : "ai-" + request.getRemoteUser();
        if (!allow(key, auth ? authLimit : 45, System.currentTimeMillis() / 60000)
                || (model && !models.tryAcquire())) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"status\":429,\"title\":\"Too many requests\"}");
            return false;
        }
        if (model) request.setAttribute(PERMIT, true);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        if (request.getAttribute(PERMIT) != null) {
            request.removeAttribute(PERMIT);
            models.release();
        }
    }
}
