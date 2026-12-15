/**
 * Module 10 - Reporting: synchronous executive report generation (with a
 * real, computed cross-module summary snapshot), search/filter/pagination,
 * and the analytics feeding {@code ExecutiveReportsPage.tsx}'s KPI tiles
 * and charts.
 *
 * <p>That page has no dedicated types.ts/service.ts - it renders inline
 * demo data (a static KPI array, a static risk-distribution donut, a static
 * report list). This module builds the real backing resources: every KPI,
 * chart series, and report summary is computed live from Modules 1-9's
 * existing repositories/services, reused directly rather than
 * re-implemented (e.g. {@code DashboardService.getHealthScore()},
 * {@code ComplianceFrameworkService.getStats()}).</p>
 */
package com.sentinelai.backend.reporting;
