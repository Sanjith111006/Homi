package com.homi.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

/**
 * One line per API request: method, path template, status, duration and user ID (API.md §14.1); the
 * request ID comes from the logging context. Never the real path, query string, headers or body.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RequestLogFilter extends OncePerRequestFilter {

    /** Request attribute with the authenticated user's ID, set by the authentication filter. */
    public static final String USER_ID_ATTRIBUTE = RequestLogFilter.class.getName() + ".userId";
    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long started = System.nanoTime();
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            Object template = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            Object userId = request.getAttribute(USER_ID_ATTRIBUTE);
            log.info("{} {} -> {} in {} ms (user {})", request.getMethod(),
                    template == null ? "(no endpoint reached)" : template,
                    completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started), userId == null ? "-" : userId);
        }
    }
}
