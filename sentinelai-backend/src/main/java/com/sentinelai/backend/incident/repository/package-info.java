/**
 * {@code IncidentRepository} (extending Module 0's {@code BaseRepository}
 * for soft-delete-aware CRUD, plus simple derived count queries) and the
 * {@code IncidentRepositoryCustom}/{@code Impl} fragment providing filtered/
 * paginated search and MTTR aggregation via {@code MongoTemplate}. Kept free
 * of any dependency on the DTO layer - see {@code IncidentRepositoryCustom}'s
 * Javadoc.
 */
package com.sentinelai.backend.incident.repository;
