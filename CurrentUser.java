package com.gatepass.security;

import com.gatepass.exception.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * The ONLY place that decides "who is calling". The id always comes from the verified JWT,
 * never from a request body, query string or URL. That is what makes tickets user-scoped.
 */
public final class CurrentUser {

    private CurrentUser() {}

    public static Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw ApiException.unauthorized("Please sign in to continue.");
        }
        return id;
    }
}
