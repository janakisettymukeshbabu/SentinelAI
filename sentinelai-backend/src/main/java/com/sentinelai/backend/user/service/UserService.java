package com.sentinelai.backend.user.service;

import com.sentinelai.backend.user.model.User;

import java.time.Instant;

/**
 * User account operations needed by the Auth module. Deliberately narrow in
 * Module 1 - full CRUD/administration (bulk listing, role management UI,
 * etc.) belongs to the future Administration module, which will extend this
 * interface rather than duplicate it.
 */
public interface UserService {

    User findByEmail(String email);

    User findById(String id);

    boolean existsByEmail(String email);

    User save(User user);

    void recordSuccessfulLogin(User user);

    void recordFailedLogin(User user);

    void updatePassword(User user, String newPasswordHash);

    boolean isLocked(User user, Instant now);

    User provisionOAuthUser(String email, String name, com.sentinelai.backend.auth.oauth2.AuthProvider provider, String providerId);

    java.util.List<User> findAdmins();
}
