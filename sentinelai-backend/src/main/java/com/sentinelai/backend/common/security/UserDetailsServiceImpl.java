package com.sentinelai.backend.common.security;

import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Backs the {@code DaoAuthenticationProvider} registered in
 * {@code SecurityConfig}. {@code username} here is the user's email address
 * (what {@code AuthServiceImpl} passes to {@code AuthenticationManager} at
 * login) - the returned {@link UserPrincipal} itself reports its
 * {@code getUsername()} as the user's id; see {@link UserPrincipal} for why.
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailLowerAndDeletedFalse(normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("No user found for email: " + email));
        return new UserPrincipal(user, Instant.now());
    }

    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
