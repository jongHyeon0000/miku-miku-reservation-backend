package com.jong.mikumikureservationbackend.common.security;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class AuthUser implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String loginId;
    private String passwordHash;
    private final List<GrantedAuthority> authorities;

    // hasRole("ADMIN")은 "ROLE_" 접두사가 붙은 권한만 찾는다 (users.role = ADMIN → ROLE_ADMIN)
    public AuthUser(Long userId, String loginId, String passwordHash, String role) {
        this.userId = userId;
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.authorities = Collections.<GrantedAuthority>singletonList(new SimpleGrantedAuthority("ROLE_" + role));
    }

    public Long getUserId() {
        return userId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return loginId;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
