/**
 * Module 11 - Administration: admin-provisioned user account management
 * (CRUD, status/password administration, search/filter/pagination,
 * statistics) over Module 1's {@code User} entity.
 *
 * <p>There is no self-registration anywhere in this platform - accounts are
 * created and managed here, an enterprise B2B convention. This module reads
 * and writes {@code User} exclusively through Module 1's existing
 * {@code UserService} (for lookups/saves/password updates) and reuses
 * {@code RefreshTokenService} (Auth) for session revocation on password
 * reset - no Module 1 file was modified. Filtered search/counts that
 * {@code UserRepository} doesn't expose are served by this module's own
 * {@code AdminUserRepository}, which queries the shared {@code "users"}
 * collection directly via {@code MongoTemplate} - the same cross-cutting
 * pattern {@code DashboardRepository} (Module 7) already established.</p>
 */
package com.sentinelai.backend.administration;
