package com.homi.common.web;

import com.homi.common.security.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Client IP for rate limiting. Only the hosting platform's trusted header is used; a
 * client-supplied {@code X-Forwarded-For} is ignored unless the platform sets it (API.md §12.1).
 */
@Component
public class ClientIpResolver {

    private final String trustedHeader;

    public ClientIpResolver(SecurityProperties properties) {
        this.trustedHeader = properties.trustedProxyHeader();
    }

    public String resolve(HttpServletRequest request) {
        if (trustedHeader != null && !trustedHeader.isBlank()) {
            String value = request.getHeader(trustedHeader);
            if (value != null && !value.isBlank()) {
                return value.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
