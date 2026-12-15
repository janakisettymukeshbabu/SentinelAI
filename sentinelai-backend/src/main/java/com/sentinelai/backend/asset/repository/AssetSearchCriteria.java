package com.sentinelai.backend.asset.repository;

/**
 * Optional filter parameters for {@link AssetRepositoryCustom#search}. Any
 * {@code null}/blank field is simply omitted from the built query - this is
 * a plain carrier, not a validated DTO (validation happens on the
 * controller's request parameters, if ever needed).
 */
public record AssetSearchCriteria(
        String type,
        String status,
        String criticality,
        String search
) {

    public static AssetSearchCriteria of(String type, String status, String criticality, String search) {
        return new AssetSearchCriteria(
                blankToNull(type),
                blankToNull(status),
                blankToNull(criticality),
                blankToNull(search)
        );
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank() || "all".equalsIgnoreCase(value)) ? null : value;
    }
}
