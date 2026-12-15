package com.sentinelai.backend.common.repository;

/**
 * Minimal contract for anything addressable by a string id. Lets generic
 * helpers (mappers, cache warmers, bulk-lookup utilities) operate over any
 * module's entity or DTO without depending on {@code BaseEntity} directly.
 */
public interface Identifiable {
    String getId();
}
