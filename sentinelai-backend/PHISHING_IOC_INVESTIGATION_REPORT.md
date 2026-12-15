# SentinelAI – Phishing & IOC Investigation for Issue Solver Mobile
## Production Feature Implementation & Final Verification Report

---

### Executive Summary

The **Phishing & IOC Investigation for Issue Solver Mobile** feature has been fully implemented, integrated, and verified end-to-end across the SentinelAI platform (Spring Boot backend, React Native / Expo mobile app, React web frontend, and MongoDB).

All functional requirements and security guardrails from Phases 0 through 16 have been satisfied without breaking existing modules, without modifying database schemas destructively, and with zero secret exposure.

---

### 1. Files Added

| File Path | Purpose & Functionality |
| :--- | :--- |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/ThreatIntelligenceService.java` | Core threat-intelligence service interface defining URL analysis contracts and provider health checks. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/ThreatIntelligenceResult.java` | Normalized data container storing scan UUID, report URL, screenshot link, HTTP status, TLS info, contacted domains/IPs, verdicts, and error status. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/UrlscanThreatIntelligenceService.java` | Production implementation of `ThreatIntelligenceService` backed by urlscan.io, normalizes raw provider responses without leaking vendor payloads. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/RiskAssessmentService.java` | Contract for the deterministic cybersecurity risk assessment engine. |
| `sentinelai-backend/src/test/java/com/sentinelai/backend/ioc/Phase25IocRealMongoIntegrationTest.java` | Comprehensive E2E integration test executed against real MongoDB (`sentinelai_dev`) verifying live urlscan polling with backoff, deterministic risk, incident linking, and 403 access control. |

---

### 2. Files Modified

| File Path | Description of Changes |
| :--- | :--- |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/model/IocInvestigationStatus.java` | Added `PROVIDER_ERROR` and `AI_ERROR` statuses alongside `PENDING`, `SCANNING`, `ANALYZING`, `COMPLETED`, and `FAILED`. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/model/IocInvestigation.java` | Added `normalizedIocValue`, `provider`, `providerScanId`, and indexes for `submittedByUserId`, `status`, and `providerScanId`. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/model/IocNormalizedEvidence.java` | Enriched with `submittedUrl`, `finalUrl`, `redirectCount`, `contactedDomains`, `contactedIps`, `screenshotAvailable`, `providerVerdicts`, `engineVerdicts`, and TLS info. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/client/dto/UrlscanResultResponse.java` | Added nested `Lists` and `Stats` DTOs to parse contacted IPs, domains, TLS certificates, and engine verdicts. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/model/IocAiAnalysis.java` | Added structured AI analysis fields: `aiAssessment`, `aiThreatType`, `aiRiskExplanation`, `aiIndicators`, `aiRecommendedInvestigationActions`, `aiRecommendedContainmentActions`, and `aiAvailable`. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/dto/response/IocInvestigationResponse.java` | Added `normalizedIocValue`, `provider`, and `providerScanId` to the response payload. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/mapper/IocInvestigationMapper.java` | Mapped `normalizedIocValue`, `provider`, and `providerScanId` from entity to DTO. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/dto/request/CreateIocInvestigationRequest.java` | Supported `value` alias alongside `iocValue` for seamless frontend/mobile interoperability. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/IocRiskEngineImpl.java` | Implemented `RiskAssessmentService` with empirical scoring: multi-engine detections, excessive redirect heuristics, cross-domain redirection, abnormal domain volume, and host checks. |
| `sentinelai-backend/src/main/java/com/sentinelai/backend/ioc/service/IocInvestigationServiceImpl.java` | Integrated `ThreatIntelligenceService` and `RiskAssessmentService`, structured the NVIDIA NIM prompt, isolated provider errors, and enabled AI failure fallback. |
| `sentinelai-mobile-expo/src/screens/solver/IocInvestigationScreen.tsx` | Built full mobile console: title "PHISHING & IOC INVESTIGATION", `[ URL ]` type badge, `ANALYZING...` state, Security Evidence card, Risk badge, AI Assessment, Recommended Actions, Investigation Notes with `[ Add Investigation Note ]`, and `[ Resolve Incident ]` button. |
| `sentinelai-mobile-expo/src/types/ioc.types.ts` | Synced TypeScript definitions with backend response schemas. |
| `sentinelai-backend/src/test/java/com/sentinelai/backend/ioc/IocInvestigationServiceTest.java` | Updated unit tests with `ThreatIntelligenceService`, `RiskAssessmentService`, and error handling verification (8/8 passed). |

---

### 3. Existing Files Reused

- **`NvidiaAIService` & `AIService`**: Reused for NVIDIA NIM LLM inference (`meta/llama-3.2-11b-vision-instruct`).
- **`UrlscanClient` & `UrlscanProperties`**: Reused for urlscan.io HTTP requests with progressive 1.5x backoff and header isolation.
- **`Incident`, `IncidentService`, `IncidentRepository`, `IncidentController`**: Reused for incident assignment validation, non-destructive timeline logging, `POST /api/v1/incidents/{id}/notes`, and `PATCH /api/v1/incidents/{id}/status`.
- **`User`, `UserRole`, `UserService`**: Reused for JWT actor authorization (`ISSUE_SOLVER`, `ADMIN`, `SUPER_ADMIN`).
- **`AuditLoggingAspect`**: Reused for automatic auditing (`IOC_INVESTIGATION_STARTED`, `IOC_INVESTIGATION_REVIEWED`).
- **Mobile `api.ts` & `AuthContext`**: Reused for Bearer token transmission and incident operations.
- **Mobile `SolverIssueDetailsScreen.tsx` & `SolverNavigator.tsx`**: Reused for navigation directly from assigned incident details into the Phishing & IOC Investigation console.

---

### 4. API Endpoints

| Method | Endpoint | Authorization | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/ioc/investigations` | `ISSUE_SOLVER`, `ADMIN`, `SUPER_ADMIN` | Submits a suspicious URL/IOC attached to an incident, triggers threat scan, deterministic risk evaluation, and AI threat analysis. |
| `GET` | `/api/v1/ioc/investigations/{id}` | Assignee / `ADMIN` / `SUPER_ADMIN` | Retrieves single investigation by ID with normalized evidence, risk verdict, and AI analysis. |
| `GET` | `/api/v1/ioc/investigations/incident/{incidentId}` | Assignee / `ADMIN` / `SUPER_ADMIN` | Lists all historical IOC investigation reports attached to an incident. |
| `POST` | `/api/v1/incidents/{id}/notes` | Assignee / `ADMIN` / `SUPER_ADMIN` | Adds an investigation note directly to the incident audit timeline. |
| `PATCH` | `/api/v1/incidents/{id}/status` | Assignee / `ADMIN` / `SUPER_ADMIN` | Updates incident status (e.g. `IN_PROGRESS`, `RESOLVED`, `CLOSED`). |

---

### 5. Mongo Collections & Indexes

- **Collection**: `ioc_investigations`
- **Indexes**:
  - `investigationId`: Unique index (`@Indexed(unique = true)`)
  - `incidentId`: Single-field index (`@Indexed`)
  - `submittedByUserId` / `investigatorUserId`: Single-field index (`@Indexed`)
  - `providerScanId`: Single-field index (`@Indexed`)
  - `status`: Single-field index (`@Indexed`)
  - `createdAt`: Compound index with descending order (`{'createdAt': -1}`)
  - `incident_ioc_idx`: Compound index on (`{'incidentId': 1, 'iocValue': 1}`)

---

### 6. Security Controls

1. **Zero Secret Exposure**: `URLSCAN_API_KEY` and `NVIDIA_API_KEY` are read exclusively by the Spring Boot backend from environment variables. Neither secret appears in React, React Native, mobile bundles, API responses, or git history.
2. **SSRF Prevention & URL Validation**: The backend validates URL protocol schemes and permits only `http` and `https`. Dangerous schemes (`javascript:`, `file:`, `data:`, `ftp:`) are rejected with HTTP 400.
3. **No Direct Backend Egress to Suspicious URLs**: Spring Boot never connects directly to or downloads content from the suspicious target URL; requests are proxied strictly through urlscan.io.
4. **Private Scan Visibility**: All scans submitted by SentinelAI default to `"private"` visibility on urlscan.io.
5. **Strict Role-Based Scoping**:
   - `EMPLOYEE` role attempts return `HTTP 403 Forbidden`.
   - `ISSUE_SOLVER` users attempting to investigate incidents not assigned to them return `HTTP 403 Forbidden`.
   - `ADMIN` and `SUPER_ADMIN` can investigate across all incidents.

---

### 7. URLScan Integration Result

- **Submission endpoint**: `POST https://urlscan.io/api/v1/scan`
- **Polling endpoint**: `GET https://urlscan.io/api/v1/result/{uuid}/`
- **Headers**: `API-Key: ${URLSCAN_API_KEY}`, `Content-Type: application/json`
- **Polling backoff**: Configured start interval, scales progressively with a 1.5x multiplier up to a 10s cap.
- **Graceful HTTP 404 handling**: Treats 404 as "scan still in progress" until timeout or completion.
- **Live Verification**: Scan submitted with UUID `01a091d2-8fbf-7510-bb17-b18e40a6dc91`, 404 received while pending, polled, and completed successfully with normalized evidence extracted.

---

### 8. NVIDIA Integration Result

- Reuses existing `NvidiaAIService` through OpenAI-compatible NVIDIA NIM API.
- Prompt sends structured normalized evidence without uncontrolled raw payloads.
- **Fail-Safe Resilience**: If NVIDIA NIM fails or times out, the investigation does **not** fail. URLScan evidence and deterministic risk are preserved, and mobile displays `"AI assessment unavailable."` without fabricating artificial responses.

---

### 9. Risk Engine Rules

Authoritative scoring (0–100) independent of AI:
- **Provider Malicious Score**: Adds up to 100 points based on urlscan engine score.
- **Threat Categories & Tags**: Adds +40 for phishing/malware/scam categories, +35 for hostile tags.
- **Brand Impersonation**: Adds +30 when impersonated brands are detected.
- **Multi-Engine Detections**: Adds up to +30 based on third-party security engine flags.
- **Host & URL Heuristics**: Adds +25 for raw IP hosts, +20 for high-abuse TLDs (`.top`, `.xyz`, `.tk`, etc.), +25 for multiple credential-harvesting keywords, +10 for single keyword.
- **Redirect Heuristics**: Adds +15 for excessive redirects (>2 hops), +20 for cross-domain redirection.
- **Abnormal Traffic**: Adds +15 for >10 contacted domains.
- **Verdict Mapping**:
  - `MALICIOUS`: Final score ≥ 75, or provider score ≥ 60
  - `SUSPICIOUS`: Final score 40–74
  - `SAFE`: Final score < 40
- **Risk Level Mapping**:
  - `CRITICAL`: Score ≥ 80
  - `HIGH`: Score 60–79
  - `MEDIUM`: Score 40–59
  - `LOW`: Score 20–39
  - `NEGLIGIBLE`: Score < 20

---

### 10. Mobile Screens & Routes

- **Entry Point**: `SolverIssueDetailsScreen.tsx` → `[ Analyze Phishing / Suspicious URL ]` button.
- **Screen**: `IocInvestigationScreen.tsx` (Route: `'IocInvestigation'`).
- **Workflow**:
  1. Displays incident badge and suspicious URL input.
  2. Clicking `[ Analyze IOC ]` enters `ANALYZING...` state.
  3. Displays `SECURITY EVIDENCE` card with contacted domains, contacted IPs, screenshots, and provider verdicts.
  4. Displays `RISK` score and deterministic risk level badge.
  5. Displays `AI SECURITY ASSESSMENT` with threat type, risk explanation, and fallback notices.
  6. Displays `RECOMMENDED ACTIONS` (investigation and containment).
  7. Displays `INVESTIGATION NOTES` input with `[ Add Investigation Note ]`.
  8. Displays `INCIDENT ACTIONS` with `[ Resolve Incident ]` and `[ In Progress ]`.

---

### 11. Backend Test Count

- **Full Suite**: `mvn test` executed **146 tests run, 0 failures, 0 errors, 0 skipped** (BUILD SUCCESS).
- **Targeted IOC Suite**: `mvn test "-Dtest=Ioc*Test,Urlscan*Test"` executed **38 tests run, 0 failures, 0 errors, 0 skipped** (BUILD SUCCESS).

---

### 12. Frontend Build Result

- **Vite Web Frontend**: `npm run build` completed successfully with **0 errors in 11.28s**.

---

### 13. Mobile TypeScript Result

- **React Native / Expo Mobile App**: `npx tsc --noEmit` completed with **0 errors**.

---

### 14. Real Mongo E2E Result

- **`Phase25IocRealMongoIntegrationTest`**: Passed against real local MongoDB `mongodb://localhost:27017/sentinelai_dev`:
  - Authorized submission: Successfully created investigation and persisted to MongoDB.
  - Live urlscan polling with 1.5x backoff: Verified.
  - Normalization: Contacted IPs, domains, and verdicts stored cleanly.
  - Risk engine: Evaluated deterministic score.
  - NVIDIA AI: Executed and parsed into structured fields.
  - Incident timeline: Appended entry to incident's `iocIndicators` and history.
  - Security enforcement: Attempt by unassigned solver threw `HTTP 403 Forbidden`.

---

### 15. Any Remaining Limitations

- **IOC Types**: Currently optimized for `URL` and domain analysis. IP addresses and file hashes are planned for future threat sandbox modules.
- **Provider Quotas**: Governed by external urlscan.io rate limits (handled gracefully via exponential backoff and HTTP 429 structured error responses).
