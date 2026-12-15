# SentinelAI

AI-powered Cybersecurity Risk Assessment, Incident Management, Threat Intelligence, and Compliance Platform built as a multi-application suite:

1. **`sentinelai-backend`** — Spring Boot REST API, RBAC/JWT + Google/Firebase authentication, MongoDB persistence, IOC threat intelligence, AI Security Copilot, and Expo push notifications.
2. **`sentinelai-frontend`** — React + TypeScript + Vite Enterprise Security Command Dashboard.
3. **`sentinelai-mobile-expo`** — React Native Expo mobile application for **Employees** (incident reporting, issue tracking, Google/MFA login) and **Issue Solvers** (assigned incidents, IOC investigations, remediation tasks, push notifications).

---

## Architecture Overview

```text
BOTH/
├── sentinelai-backend/       # Java / Spring Boot 3.5 (Maven, MongoDB, Spring Security)
├── sentinelai-frontend/      # React 18 / TypeScript / Vite / Tailwind CSS / Radix UI
├── sentinelai-mobile-expo/   # Expo SDK 57 / React Native / TypeScript / Expo Notifications
├── scripts/                  # Helper utility scripts
└── .gitignore                # Repository-wide secret & build artifact exclusions
```

### Core Modules & Capabilities

- **Authentication & RBAC (`auth`, `user`, `administration`):**
  - Stateless JWT access + refresh tokens (`jjwt`) with distributed rate limiting, token revocation on logout, role-based access control (`SUPER_ADMIN`, `ADMIN`, `SECURITY_ANALYST`, `SOC_ANALYST`, `ISSUE_SOLVER`, `EMPLOYEE`, `READ_ONLY`), and dedicated mobile portal endpoints (`/api/v1/auth/employee/login`, `/api/v1/auth/solver/login`, `/api/v1/auth/firebase`).
  - Firebase ID Token & Google OAuth verification (with configurable employee self-registration & allowed-domain policies) plus Firebase TOTP MFA support.
- **Incident Management & Collaboration (`incident`):**
  - End-to-end incident creation, assignment, severity/status lifecycle transitions, investigation notes, audit history, and authenticated reporter/assignee identity tracking.
- **Threat Intelligence & IOC Investigation (`ioc`):**
  - URL validation, normalization, and scanning via **urlscan.io** with Caffeine caching, bounded retry/rate-limit handling, and explainable risk scoring (`SAFE`, `MALICIOUS`, `SUSPICIOUS`, `INCONCLUSIVE`).
- **AI Security Copilot (`ai`):**
  - Backend-proxied **NVIDIA NIM** chat completions integration with conversation-history sanitization, retry handling, platform-data context fallback, and prompt-injection / authorization safeguards.
- **Security Operations, Governance & Compliance (`asset`, `vulnerability`, `remediation`, `risk`, `governance`, `compliance`, `audit`, `soc`, `reporting`, `dashboard`, `health`):**
  - Asset inventory, vulnerability-to-remediation task workflows, policy management, compliance gap assessments, risk register, SOC monitoring, audit logging, and executive reporting.
- **Push Notifications (`notification`):**
  - Expo Push API integration (`ExpoPushNotificationService`) with delivery ticket/receipt handling and invalid token cleanup.

---

## Tech Stack

| Component | Stack |
|---|---|
| **Backend** | Java 26 (`pom.xml`), Spring Boot 3.5.16, Spring Security, Spring Data MongoDB, Nimbus JOSE+JWT, Firebase Admin SDK, `jjwt` 0.12.6, Caffeine, MapStruct, Lombok, springdoc-openapi, Spring Boot Actuator |
| **Web Frontend** | React 18, TypeScript, Vite 5, Tailwind CSS, Radix UI, React Router v6, TanStack React Query, Axios, Recharts, Firebase Auth |
| **Mobile App** | React Native 0.86, Expo SDK 57, TypeScript, React Navigation v7, Axios, `expo-secure-store`, `expo-notifications`, Firebase Auth |
| **Containers** | Multi-stage Dockerfiles (`sentinelai-backend/Dockerfile` targeting Java 21 JRE Alpine; `sentinelai-frontend/Dockerfile` building static assets served by NGINX) and Expo EAS (`eas.json`) |

---

## Prerequisites

- **JDK 21+** (project `<java.version>26</java.version>` in `sentinelai-backend/pom.xml`) and Maven / included Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Node.js 20+** and `npm`
- **MongoDB 7+** (local instance or MongoDB Atlas cluster)
- *(Optional external keys)* NVIDIA NIM API key, urlscan.io API key, Firebase project credentials

---

## Local Setup & Running

### 1. Backend (`sentinelai-backend`)

Copy the environment template and configure your local values:

```bash
cd sentinelai-backend
cp .env.example .env
```

Required environment variables (see [`sentinelai-backend/.env.example`](sentinelai-backend/.env.example) and [`application.yml`](sentinelai-backend/src/main/resources/application.yml)):

| Variable | Description |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` (default) or `prod` |
| `SERVER_PORT` | Backend HTTP port (default `8080`) |
| `MONGODB_URI` | MongoDB connection string (default `mongodb://localhost:27017/sentinelai_dev` in `dev`) |
| `JWT_SECRET` | Strong symmetric signing secret (**required** in `prod`) |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed frontend origins (no `*` in `prod`) |
| `NVIDIA_API_KEY` | NVIDIA NIM API key (keep backend-only) |
| `NVIDIA_API_BASE_URL` / `NVIDIA_API_MODEL` | NVIDIA NIM endpoint and model |
| `URLSCAN_API_KEY` | urlscan.io API key for IOC scans |
| `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY` | Firebase token verification credentials |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_ALLOWED_CLIENT_IDS` | Google OAuth2 credentials and allowed mobile/web client IDs |
| `EMPLOYEE_GOOGLE_SELF_REGISTRATION_ENABLED`, `EMPLOYEE_GOOGLE_ALLOWED_DOMAINS` | Controls Employee Google self-registration and permitted domains |
| `EXPO_ACCESS_TOKEN` | Optional Expo Push API access token for push delivery |
| `APP_BOOTSTRAP_ENABLED` | Set `true` only for one-time initial bootstrap with `BOOTSTRAP_*_EMAIL` / `BOOTSTRAP_*_PASSWORD` |

Run the backend:

```bash
# Using Maven Wrapper
./mvnw spring-boot:run

# Or build & run tests
./mvnw clean verify
```

Default endpoints when running locally:
- API Base: `http://localhost:8080`
- Health Check: `http://localhost:8080/actuator/health`
- Swagger UI (`dev`): `http://localhost:8080/swagger-ui.html`

---

### 2. Web Dashboard (`sentinelai-frontend`)

Copy the environment template and set the backend URL:

```bash
cd sentinelai-frontend
cp .env.example .env
```

Environment variable (see [`sentinelai-frontend/.env.example`](sentinelai-frontend/.env.example)):

```env
VITE_API_URL=http://localhost:8080
```

Install dependencies and start:

```bash
npm install
npm run dev        # Starts Vite dev server on http://localhost:5173
npm run build      # TypeScript check + production bundle in dist/
npm run lint       # ESLint check
```

---

### 3. Mobile App (`sentinelai-mobile-expo`)

Configure environment variables in `sentinelai-mobile-expo/.env` (git-ignored):

- `EXPO_PUBLIC_API_URL` — Set explicitly to your deployed HTTPS backend URL in production/preview builds (e.g., `https://api.your-domain.com`). In development (`__DEV__`), [`getApiUrl.ts`](sentinelai-mobile-expo/src/config/getApiUrl.ts) automatically detects the Metro host IP or falls back to `http://localhost:8080/api/v1`.
- `EXPO_PUBLIC_WEB_GOOGLE_CLIENT_ID`, `EXPO_PUBLIC_ANDROID_GOOGLE_CLIENT_ID`, `EXPO_PUBLIC_IOS_GOOGLE_CLIENT_ID` — Google OAuth client IDs used by Expo Google Sign-In.
- Android Firebase builds require your own `google-services.json` placed at `sentinelai-mobile-expo/google-services.json` (git-ignored).

Install dependencies and run:

```bash
cd sentinelai-mobile-expo
npm install
npx expo start
npx tsc --noEmit
npx expo-doctor
```

Build Android artifacts using [`eas.json`](sentinelai-mobile-expo/eas.json):

```bash
eas build --platform android --profile preview     # Internal APK
eas build --platform android --profile production  # Play Store AAB
```

---

## Security & Git Hygiene

- Never commit `.env`, `.env.*` (except `.env.example`), Firebase service-account JSONs, `google-services.json`, `GoogleService-Info.plist`, keystores (`*.jks`, `*.keystore`), private keys (`*.pem`, `*.key`), APKs/AABs (`*.apk`, `*.aab`), or local Spring profiles (`application-local.yml`).
- Production configuration (`SPRING_PROFILES_ACTIVE=prod` via [`application-prod.yml`](sentinelai-backend/src/main/resources/application-prod.yml)) disables Swagger UI/API docs, disables default account bootstrapping, and requires explicit `MONGODB_URI`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`.
