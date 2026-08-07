package com.thdc.sems.infrastructure.security;

import com.thdc.sems.domain.user.model.User;
import com.thdc.sems.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Custom UserDetailsService implementation for Spring Security.
 * Loads user-specific data for authentication and authorization.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        if (!user.getEnabled()) {
            throw new UsernameNotFoundException("User account is disabled: " + username);
        }

        if (user.getDeleted()) {
            throw new UsernameNotFoundException("User account has been deleted: " + username);
        }

        return new CustomUserDetails(user);
    }
}
