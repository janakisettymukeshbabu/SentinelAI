/**
 * Inbound request bodies for incident create/update/status-transition/
 * assignment and the list-endpoint filter parameters, validated with Bean
 * Validation (including the shared {@code @ValidEnum} constraint from
 * Module 0's {@code common.annotation} - except on {@code IncidentFilterRequest},
 * which intentionally allows the frontend's {@code "all"} sentinel value; see
 * that class's Javadoc).
 */
package com.sentinelai.backend.incident.dto.request;
