/**
 * Mongo repositories for {@code RefreshToken} and {@code PasswordResetToken}.
 * Plain {@code MongoRepository}, not the Module 0 {@code BaseRepository} -
 * these documents aren't {@code BaseEntity}s (see their Javadoc for why).
 */
package com.sentinelai.backend.auth.repository;
