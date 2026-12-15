/**
 * {@code DashboardRepository} - the one piece of this module that talks to
 * MongoDB directly (via {@code MongoTemplate}), for month-bucketed counts
 * that Spring Data derived queries can't express. Not a Spring Data
 * repository interface, since Dashboard has no entity of its own.
 */
package com.sentinelai.backend.dashboard.repository;
