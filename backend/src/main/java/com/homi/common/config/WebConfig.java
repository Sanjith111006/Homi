package com.homi.common.config;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.UnauthorizedException;
import com.homi.common.security.HomiAuthentication;
import com.homi.common.security.HouseholdContext;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * MVC configuration: the {@link HouseholdContext} controller parameter, and serving the React
 * build with a fallback to {@code index.html} for client-side routes (single deployable, AD1).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new HouseholdContextResolver());
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Vite puts a content hash in these names, so a file never changes and can be cached for good
        // (NFR-PERF-03). No index.html fallback: a file from an older deploy must be a 404, not HTML.
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
        // Food photos (ADR 0033): the names are not hashed, so a replaced photo shows within a day. No index.html
        // fallback either, so a missing photo is a 404 and the UI shows its icon.
        registry.addResourceHandler("/food/**")
                .addResourceLocations("classpath:/static/food/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic());
        // Everything else, above all index.html, keeps the no-store default so a deploy shows at once
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new SpaFallbackResolver());
    }

    /** Serves existing files; any other non-API path gets {@code index.html} so React Router can handle it. */
    private static final class SpaFallbackResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource requested = location.createRelative(resourcePath);
            if (requested.exists() && requested.isReadable()) {
                return requested;
            }
            if (resourcePath.startsWith("api/") || resourcePath.startsWith("actuator")) {
                return null;
            }
            Resource index = location.createRelative("index.html");
            return index.exists() && index.isReadable() ? index : null;
        }
    }

    private static final class HouseholdContextResolver implements HandlerMethodArgumentResolver {

        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return HouseholdContext.class.equals(parameter.getParameterType());
        }

        @Override
        public HouseholdContext resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                                NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof HomiAuthentication homi) {
                return homi.getPrincipal();
            }
            throw new UnauthorizedException(ErrorCode.UNAUTHENTICATED);
        }
    }
}
