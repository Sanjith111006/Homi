package com.homi.common.security;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;

/** Spring Security authentication whose principal is the {@link HouseholdContext}. */
public final class HomiAuthentication extends AbstractAuthenticationToken {

    private final transient HouseholdContext context;

    public HomiAuthentication(HouseholdContext context) {
        super(List.of());
        this.context = context;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public HouseholdContext getPrincipal() {
        return context;
    }
}
