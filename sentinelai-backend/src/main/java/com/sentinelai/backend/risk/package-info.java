/**
 * Module 5 - Risk Management: CRUD, status transitions, search/filter/
 * pagination, statistics, and the 5x5 likelihood/impact risk matrix for the
 * enterprise risk register.
 *
 * <p>Package-by-feature, mirroring the Asset/Incident/Vulnerability modules'
 * layout. References Asset ids as plain strings (Module 2 is never queried
 * or depended upon). {@code riskScore} is always server-computed as
 * {@code likelihood * impact}; {@code level} defaults from that score via
 * standard thresholds unless explicitly supplied.</p>
 */
package com.sentinelai.backend.risk;
