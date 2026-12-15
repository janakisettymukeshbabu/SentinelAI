package com.sentinelai.backend.user.service;

import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.auth.oauth2.AuthProvider;
import com.sentinelai.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Default {@link UserService} implementation.
 *
 * <p>Lockout thresholds are read via {@code @Value} with inline defaults so
 * this module works out of the box without requiring any new keys in
 * {@code application.yml} (Module 0's resource files are left untouched);
 * an operator can still override them later by adding
 * {@code app.security.lockout.*} to their environment/yml.</p>
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Value("${app.security.lockout.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lockout.duration-ms:900000}") // 15 minutes
    private long lockoutDurationMs;

    @Override
    public User findByEmail(String email) {
        return userRepository.findByEmailLowerAndDeletedFalse(normalize(email))
                .orElseThrow(() -> ResourceNotFoundException.of("User", email));
    }

    @Override
    public User findById(String id) {
        return userRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmailLowerAndDeletedFalse(normalize(email));
    }

    @Override
    public User save(User user) {
        return userRepository.save(user);
    }

    @Override
    public void recordSuccessfulLogin(User user) {
        user.setLastLogin(Instant.now());
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    @Override
    public void recordFailedLogin(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= maxFailedAttempts) {
            user.setLockedUntil(Instant.now().plusMillis(lockoutDurationMs));
        }
        userRepository.save(user);
    }

    @Override
    public void updatePassword(User user, String newPasswordHash) {
        user.setPasswordHash(newPasswordHash);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    @Override
    public boolean isLocked(User user, Instant now) {
        return user.getStatus() == UserStatus.LOCKED
                || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now));
    }

    @Override
    public User provisionOAuthUser(String email, String name, AuthProvider provider, String providerId) {
        User user = new User();
        user.setEmail(normalize(email));
        user.setName(name);
        user.setProvider(provider);
        user.setProviderId(providerId);
        user.setRole(UserRole.READ_ONLY);
        user.setPermissions(RoleDefaults.forRole(UserRole.READ_ONLY));
        user.setStatus(UserStatus.ACTIVE);
        return userRepository.save(user);
    }

    @Override
    public java.util.List<User> findAdmins() {
        return userRepository.findByRoleInAndDeletedFalse(
                java.util.List.of(UserRole.ADMIN, UserRole.SUPER_ADMIN));
    }

    private String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
