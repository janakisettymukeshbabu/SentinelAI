/**
 * Inbound request bodies for compliance control/gap create/update/status-
 * transition, framework next-audit updates, and the list-endpoint filter
 * parameters, validated with Bean Validation (including the shared
 * {@code @ValidEnum} constraint - except on the filter DTOs, which
 * intentionally allow the frontend's {@code "all"} sentinel value).
 */
package com.sentinelai.backend.compliance.dto.request;
