/**
 * {@code SecurityEventRepository} (extending Module 0's {@code BaseRepository}
 * plus simple derived count queries) and the
 * {@code SecurityEventRepositoryCustom}/{@code Impl} fragment providing
 * filtered/paginated search, hourly bucketing, top-threat-type, and
 * resolution-time aggregations via {@code MongoTemplate}.
 */
package com.sentinelai.backend.soc.repository;
