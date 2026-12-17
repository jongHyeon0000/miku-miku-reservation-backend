package com.jong.mikumikureservationbackend.config.security;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.common.security.AuthUser;
import com.jong.mikumikureservationbackend.common.security.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityCurrentUser implements CurrentUser {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    @Override
    public Long getId() {
        return getAuthUser().getUserId();
    }

    @Override
    public boolean isAdmin() {
        for (GrantedAuthority authority : getAuthUser().getAuthorities()) {
            if (ROLE_ADMIN.equals(authority.getAuthority())) {
                return true;
            }
        }

        return false;
    }

    private AuthUser getAuthUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser)) {
            throw new BusinessException(GlobalExceptionCode.UNAUTHORIZED);
        }

        return (AuthUser) authentication.getPrincipal();
    }
}
