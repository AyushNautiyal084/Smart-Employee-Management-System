package com.thdc.sems.infrastructure.security;

import com.thdc.sems.domain.user.model.User;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Custom UserDetails implementation providing additional user information.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Getter
public class CustomUserDetails implements UserDetails {

    private final User user;
    private final Collection<SimpleGrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.user = user;
        this.authorities = user.getRoles().stream()
            .flatMap(role -> role.getPermissions().stream())
            .map(permission -> new SimpleGrantedAuthority(permission.getName()))
            .collect(Collectors.toSet());

        // Add roles as authorities
        user.getRoles().forEach(role ->
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName())));
    }

    @Override
    public Collection<SimpleGrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return user.getAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return user.getAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return user.getCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return user.getEnabled();
    }

    public Long getUserId() {
        return user.getId();
    }

    public Long getEmployeeId() {
        return user.getEmployeeId();
    }

    public String getEmail() {
        return user.getEmail();
    }

    public boolean hasPermission(String permissionName) {
        return authorities.stream()
            .anyMatch(auth -> auth.getAuthority().equals(permissionName));
    }

    public boolean hasRole(String roleName) {
        return authorities.stream()
            .anyMatch(auth -> auth.getAuthority().equals("ROLE_" + roleName));
    }
}
