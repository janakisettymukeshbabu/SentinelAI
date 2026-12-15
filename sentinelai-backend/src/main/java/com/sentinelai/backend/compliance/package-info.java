/**
 * Module 6 - Compliance Management: compliance controls (with embedded
 * evidence), compliance gaps, and per-framework summaries/statistics across
 * the 8 supported frameworks (ISO27001, SOC2, NIST, GDPR, PCI_DSS, HIPAA,
 * CIS, CMMC).
 *
 * <p>Package-by-feature, mirroring the Asset/Incident/Vulnerability/Risk
 * modules' layout. {@code ComplianceFrameworkSummary} is never itself
 * persisted - it is computed live from {@code ComplianceControl} documents
 * on every request (see {@code ComplianceFrameworkServiceImpl}), so it can
 * never go stale.</p>
 */
package com.sentinelai.backend.compliance;
