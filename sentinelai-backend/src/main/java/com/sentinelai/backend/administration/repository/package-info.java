/**
 * {@code AdminUserRepository} - a plain {@code MongoTemplate}-backed class
 * (not a Spring Data repository interface) providing the filtered search and
 * per-role/status/MFA counts over the {@code "users"} collection that
 * Module 1's {@code UserRepository} doesn't expose, without adding methods
 * to that interface.
 */
package com.sentinelai.backend.administration.repository;
