/**
 * Module 7 - Dashboard: read-only, cross-module aggregation endpoints for
 * the executive overview screen (KPIs, monthly trend, severity
 * distribution, compliance-by-framework, security health score, recent
 * activity feed).
 *
 * <p>This module owns no entity/collection of its own - every number is
 * computed live from Modules 1-6's existing repositories/services. Where the
 * frontend mock implies data this platform has no real source for yet
 * (blocked-threat counts, IAM/cloud/threat-intel health categories), the
 * corresponding value is either omitted (if optional on the frontend type)
 * or replaced with an equivalent, honestly-computed metric from data this
 * platform actually has - never fabricated. See each DTO's Javadoc for the
 * specific reasoning.</p>
 */
package com.sentinelai.backend.dashboard;
