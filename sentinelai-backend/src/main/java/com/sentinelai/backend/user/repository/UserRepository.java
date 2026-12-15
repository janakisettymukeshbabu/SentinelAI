package com.sentinelai.backend.user.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.user.model.User;

import java.util.Optional;

public interface UserRepository extends BaseRepository<User> {

    Optional<User> findByEmailLowerAndDeletedFalse(String emailLower);

    boolean existsByEmailLowerAndDeletedFalse(String emailLower);

    boolean existsByEmailLower(String emailLower);

    java.util.List<User> findByRoleInAndDeletedFalse(java.util.Collection<com.sentinelai.backend.user.model.UserRole> roles);
}
