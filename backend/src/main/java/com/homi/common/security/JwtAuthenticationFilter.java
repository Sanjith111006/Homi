package com.homi.common.security;

import com.homi.common.error.ErrorCode;
import com.homi.common.error.ProblemResponses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Layers 1 and 2 of ARCHITECTURE.md §9.4: validates the bearer token, loads the user and their
 * membership into a {@link HouseholdContext}, then applies the household gate
 * ({@code 403 HOUSEHOLD_REQUIRED}) to MEMBER-level endpoints (API.md §4.1).
 *
 * <p>An invalid token does not fail the request here; it is left unauthenticated and the reason is
 * stored for the entry point, so public endpoints keep working.
 */
class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Request attribute read by the entry point to choose {@code TOKEN_EXPIRED} or {@code UNAUTHENTICATED}. */
    static final String FAILURE_ATTRIBUTE = JwtAuthenticationFilter.class.getName() + ".failure";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserAccountLookup users;
    private final MembershipLookup memberships;
    private final ProblemResponses problems;

    JwtAuthenticationFilter(JwtService jwtService, UserAccountLookup users, MembershipLookup memberships,
                            ProblemResponses problems) {
        this.jwtService = jwtService;
        this.users = users;
        this.memberships = memberships;
        this.problems = problems;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ApiPaths.isApi(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            chain.doFilter(request, response);
            return;
        }
        JwtService.Verification verification = jwtService.verify(header.substring(BEARER_PREFIX.length()).trim());
        if (verification.status() != JwtService.Verification.Status.VALID) {
            request.setAttribute(FAILURE_ATTRIBUTE, verification.status() == JwtService.Verification.Status.EXPIRED
                    ? ErrorCode.TOKEN_EXPIRED : ErrorCode.UNAUTHENTICATED);
            chain.doFilter(request, response);
            return;
        }
        UUID userId = verification.userId();
        if (!users.exists(userId)) {
            request.setAttribute(FAILURE_ATTRIBUTE, ErrorCode.UNAUTHENTICATED);
            chain.doFilter(request, response);
            return;
        }
        HouseholdContext context = memberships.findMembership(userId)
                .map(membership -> HouseholdContext.member(userId, membership.householdId(), membership.role()))
                .orElseGet(() -> HouseholdContext.withoutHousehold(userId));
        if (!context.hasHousehold() && ApiPaths.requiresHousehold(request)) {
            problems.write(ErrorCode.HOUSEHOLD_REQUIRED, null, request, response);
            return;
        }
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(new HomiAuthentication(context));
        SecurityContextHolder.setContext(securityContext);
        chain.doFilter(request, response);
    }
}
