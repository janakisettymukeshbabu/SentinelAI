/**
 * {@code AuditLogRepository} (plain {@code MongoRepository}, not
 * {@code BaseRepository} - {@code AuditLog} isn't a {@code BaseEntity})
 * composed with the {@code AuditLogRepositoryCustom}/{@code Impl} fragment
 * providing filtered/paginated search and distinct-active-user counting via
 * {@code MongoTemplate}.
 */
package com.sentinelai.backend.audit.repository;
