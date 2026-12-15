/**
 * Inbound request bodies for security-event create/update/status-transition
 * and the list-endpoint filter parameters, validated with Bean Validation
 * (including the shared {@code @ValidEnum} constraint - except on
 * {@code SecurityEventFilterRequest}, which intentionally allows the
 * frontend's {@code "all"} sentinel value).
 */
package com.sentinelai.backend.soc.dto.request;
