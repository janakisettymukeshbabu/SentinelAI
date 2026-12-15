/**
 * Module 8 - SOC / Threat Operations: CRUD over persisted
 * {@code SecurityEvent} detections, status workflow, search/filter/
 * pagination, and analytics (KPI stats, hourly event volume, top threat
 * types).
 *
 * <p>The frontend's {@code SOCDashboardPage.tsx} has no dedicated
 * types.ts/service.ts - it renders inline, randomly-incrementing demo data
 * with no backing API. This module is the real, production-quality resource
 * a genuine detection source (SIEM/IDS/firewall webhook - out of scope to
 * build here) would populate; every statistic is computed live from
 * persisted {@code SecurityEvent} records, never fabricated. References the
 * Asset and Incident modules as plain decoupled string ids
 * ({@code target}, {@code relatedIncidentId}) - never queried directly.</p>
 */
package com.sentinelai.backend.soc;
