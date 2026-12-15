import os
import subprocess

html_content = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>SentinelAI - Technical Specification & Architecture Report</title>
<style>
  @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&family=Merriweather:ital,wght@0,300;0,400;0,700;1,300&display=swap');

  @page {
    size: A4;
    margin: 20mm 15mm 20mm 15mm;
    @bottom-right {
      content: counter(page);
      font-family: 'Inter', sans-serif;
      font-size: 9pt;
      color: #64748b;
    }
    @top-right {
      content: "SentinelAI Technical Report";
      font-family: 'Inter', sans-serif;
      font-size: 8pt;
      color: #94a3b8;
    }
  }

  * {
    box-sizing: border-box;
  }

  body {
    font-family: 'Merriweather', serif;
    font-size: 10pt;
    line-height: 1.6;
    color: #1e293b;
    background: #ffffff;
    margin: 0;
    padding: 0;
  }

  h1, h2, h3, h4, h5, h6 {
    font-family: 'Inter', sans-serif;
    color: #0f172a;
    font-weight: 700;
    margin-top: 1.5em;
    margin-bottom: 0.5em;
    page-break-after: avoid;
  }

  h1.doc-title {
    font-size: 22pt;
    font-weight: 800;
    text-align: center;
    line-height: 1.25;
    color: #0f172a;
    margin-top: 0;
    margin-bottom: 6px;
    letter-spacing: -0.02em;
  }

  .doc-subtitle {
    font-family: 'Inter', sans-serif;
    font-size: 11pt;
    text-align: center;
    color: #0284c7;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.08em;
    margin-bottom: 20px;
  }

  .authors-bar {
    font-family: 'Inter', sans-serif;
    font-size: 9.5pt;
    text-align: center;
    color: #475569;
    border-top: 1px solid #e2e8f0;
    border-bottom: 1px solid #e2e8f0;
    padding: 10px 0;
    margin-bottom: 24px;
  }

  .abstract-box {
    background: #f8fafc;
    border-left: 4px solid #0284c7;
    padding: 14px 18px;
    margin-bottom: 24px;
    font-size: 9.5pt;
    line-height: 1.55;
    border-radius: 0 6px 6px 0;
  }

  .abstract-title {
    font-family: 'Inter', sans-serif;
    font-weight: 700;
    color: #0369a1;
    text-transform: uppercase;
    font-size: 8.5pt;
    letter-spacing: 0.06em;
    margin-bottom: 4px;
  }

  h2 {
    font-size: 14pt;
    border-bottom: 1.5px solid #cbd5e1;
    padding-bottom: 4px;
    margin-top: 24px;
    color: #0f172a;
  }

  h3 {
    font-size: 11.5pt;
    color: #1e293b;
    margin-top: 16px;
  }

  p {
    margin: 0 0 10px 0;
    text-align: justify;
  }

  table {
    width: 100%;
    border-collapse: collapse;
    margin: 14px 0 20px 0;
    font-family: 'Inter', sans-serif;
    font-size: 8.5pt;
    page-break-inside: avoid;
  }

  th {
    background-color: #0f172a;
    color: #ffffff;
    font-weight: 600;
    text-align: left;
    padding: 8px 10px;
    border: 1px solid #0f172a;
  }

  td {
    padding: 7px 10px;
    border: 1px solid #cbd5e1;
    vertical-align: top;
  }

  tr:nth-child(even) {
    background-color: #f8fafc;
  }

  code, pre {
    font-family: 'JetBrains Mono', monospace;
  }

  code {
    background: #f1f5f9;
    color: #0f172a;
    padding: 2px 4px;
    border-radius: 4px;
    font-size: 8.5pt;
  }

  pre {
    background: #0f172a;
    color: #e2e8f0;
    padding: 12px 14px;
    border-radius: 6px;
    font-size: 8pt;
    overflow-x: auto;
    page-break-inside: avoid;
    line-height: 1.45;
  }

  .formula-box {
    background: #ffffff;
    border: 1px solid #cbd5e1;
    border-left: 3px solid #10b981;
    padding: 10px 14px;
    margin: 12px 0;
    font-family: 'Cambria Math', 'Times New Roman', serif;
    font-size: 10pt;
    border-radius: 4px;
    page-break-inside: avoid;
  }

  .formula-title {
    font-family: 'Inter', sans-serif;
    font-weight: 600;
    font-size: 8.5pt;
    color: #047857;
    margin-bottom: 4px;
    text-transform: uppercase;
    letter-spacing: 0.04em;
  }

  .diagram-container {
    margin: 16px 0 20px 0;
    padding: 12px;
    background: #ffffff;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    text-align: center;
    page-break-inside: avoid;
  }

  .diagram-title {
    font-family: 'Inter', sans-serif;
    font-size: 8.5pt;
    font-weight: 600;
    color: #475569;
    margin-top: 8px;
  }

  .badge {
    display: inline-block;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 7.5pt;
    font-family: 'Inter', sans-serif;
    font-weight: 600;
  }
  .badge-critical { background: #fee2e2; color: #b91c1c; border: 1px solid #f87171; }
  .badge-high { background: #ffedd5; color: #c2410c; border: 1px solid #fb923c; }
  .badge-medium { background: #fef9c3; color: #854d0e; border: 1px solid #facc15; }
  .badge-low { background: #dcfce7; color: #15803d; border: 1px solid #4ade80; }

  .page-break {
    page-break-before: always;
  }

  .callout-box {
    background: #eff6ff;
    border: 1px solid #bfdbfe;
    border-left: 4px solid #3b82f6;
    padding: 10px 14px;
    border-radius: 0 4px 4px 0;
    font-size: 9pt;
    margin: 12px 0;
    font-family: 'Inter', sans-serif;
  }
</style>
</head>
<body>

<h1 class="doc-title">SentinelAI: Technical Architecture, Operational Workflows & Algorithmic Foundations</h1>
<div class="doc-subtitle">Integrated Enterprise Cybersecurity, Automated Threat Intelligence & Multi-Standard GRC Platform</div>

<div class="authors-bar">
  <strong>Engineering & Security Research Group</strong> &bull; SentinelAI Platform Technical Whitepaper &bull; Release 2.5 (2026)
</div>

<div class="abstract-box">
  <div class="abstract-title">Abstract</div>
  Modern organizations grapple with disjointed security tooling, manual compliance verification, and slow incident triage. <strong>SentinelAI</strong> bridges this operational chasm by unifying <strong>Enterprise Risk Management (GRC)</strong>, <strong>Vulnerability Evaluation (OWASP/CVSS v3.1)</strong>, <strong>Multi-Standard Compliance Auditing (ISO 27001, PCI-DSS v4.0, SOC 2)</strong>, <strong>Automated Phishing & IOC Threat Investigation</strong>, and <strong>SOC Closed-Loop Remediation</strong> into a single cloud-native ecosystem. Incorporating a hybrid analysis model, SentinelAI marries deterministic multi-factor heuristics with sandboxed external reconnaissance (<strong>urlscan.io</strong>) and a specialized cybersecurity LLM (<strong>NVIDIA NIM</strong> / <code>meta/llama-3.2-11b-vision-instruct</code>). Strict architectural boundaries guarantee zero secret exposure, prevent Server-Side Request Forgery (SSRF), and enforce Insecure Direct Object Reference (IDOR) protection across Web and Mobile (React Native / Expo) interfaces.
</div>

<h2>I. System Architecture & Tech Stack</h2>
<p>
  The architecture of SentinelAI is designed around modularity, low-latency asynchronous processing, and zero-trust resource scoping. Built atop <strong>Spring Boot 3.3.5</strong> and <strong>Java 21 LTS</strong>, the backend coordinates stateless JWT authentication, MongoDB document persistence, AOP audit logging, and isolated client communication with external threat sensors.
</p>

<div class="diagram-container">
  <svg width="100%" height="240" viewBox="0 0 820 240" xmlns="http://www.w3.org/2000/svg">
    <!-- Presentation Tier -->
    <rect x="10" y="20" width="180" height="200" rx="6" fill="#f8fafc" stroke="#0284c7" stroke-width="2"/>
    <text x="100" y="42" font-family="Inter" font-size="11" font-weight="700" fill="#0369a1" text-anchor="middle">PRESENTATION TIER</text>
    <rect x="25" y="60" width="150" height="65" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="100" y="85" font-family="Inter" font-size="9.5" font-weight="600" fill="#0f172a" text-anchor="middle">Web Application</text>
    <text x="100" y="105" font-family="Inter" font-size="8" fill="#64748b" text-anchor="middle">React 18 &bull; Vite &bull; TS</text>
    <rect x="25" y="140" width="150" height="65" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="100" y="165" font-family="Inter" font-size="9.5" font-weight="600" fill="#0f172a" text-anchor="middle">Mobile Console</text>
    <text x="100" y="185" font-family="Inter" font-size="8" fill="#64748b" text-anchor="middle">React Native &bull; Expo</text>

    <!-- Arrow to Backend -->
    <line x1="190" y1="120" x2="250" y2="120" stroke="#0284c7" stroke-width="2" marker-end="url(#arrow)"/>
    <text x="220" y="112" font-family="Inter" font-size="7.5" fill="#0284c7" text-anchor="middle">HTTPS/JWT</text>

    <!-- Backend Core -->
    <rect x="250" y="10" width="310" height="220" rx="6" fill="#f0fdf4" stroke="#16a34a" stroke-width="2"/>
    <text x="405" y="32" font-family="Inter" font-size="11" font-weight="700" fill="#15803d" text-anchor="middle">SPRING BOOT 3.3.5 APPLICATION CORE</text>
    
    <rect x="265" y="45" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="332" y="66" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Incident & SOC Engine</text>

    <rect x="410" y="45" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="477" y="66" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Deterministic Risk Engine</text>

    <rect x="265" y="90" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="332" y="111" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Compliance (ISO/PCI)</text>

    <rect x="410" y="90" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="477" y="111" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">ThreatIntel & Backoff</text>

    <rect x="265" y="135" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="332" y="156" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Vulnerability & OWASP</text>

    <rect x="410" y="135" width="135" height="35" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="477" y="156" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">NvidiaAIService Client</text>

    <rect x="265" y="180" width="280" height="38" rx="4" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="405" y="196" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Security, RBAC, IDOR Protection & AuditLoggingAspect</text>
    <text x="405" y="209" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">Zero-Secret Exposure &bull; Schemes Validation</text>

    <!-- Arrows to Persistence and Cloud -->
    <line x1="560" y1="70" x2="620" y2="70" stroke="#16a34a" stroke-width="2"/>
    <line x1="560" y1="170" x2="620" y2="170" stroke="#16a34a" stroke-width="2"/>

    <!-- External & DB -->
    <rect x="620" y="20" width="190" height="90" rx="6" fill="#fef2f2" stroke="#dc2626" stroke-width="2"/>
    <text x="715" y="42" font-family="Inter" font-size="10.5" font-weight="700" fill="#b91c1c" text-anchor="middle">EXTERNAL CLOUD APIS</text>
    <text x="715" y="65" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">urlscan.io (Private Scan)</text>
    <text x="715" y="85" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">NVIDIA NIM (Llama 3.2 Vision)</text>
    <text x="715" y="100" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">FCM & Expo Push Gateways</text>

    <rect x="620" y="130" width="190" height="90" rx="6" fill="#f8fafc" stroke="#475569" stroke-width="2"/>
    <text x="715" y="152" font-family="Inter" font-size="10.5" font-weight="700" fill="#334155" text-anchor="middle">MONGODB PERSISTENCE</text>
    <text x="715" y="175" font-family="Inter" font-size="8" font-weight="600" fill="#0f172a" text-anchor="middle">Database: sentinelai_dev</text>
    <text x="715" y="195" font-family="Inter" font-size="7.5" fill="#64748b" text-anchor="middle">20+ Indexed Collections</text>
    <text x="715" y="208" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">Compound Indexes for SLA & MTTR</text>
  </svg>
  <div class="diagram-title">Fig 1. SentinelAI End-to-End Enterprise Architecture</div>
</div>

<table>
  <thead>
    <tr>
      <th>Layer</th>
      <th>Technologies Employed</th>
      <th>Key Architectural Responsibilities</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Backend Engine</strong></td>
      <td>Java 21 LTS, Spring Boot 3.3.5, Spring Security 6, Spring Data MongoDB, Lombok, MapStruct</td>
      <td>REST APIs, stateless JWT verification, deterministic risk calculation, exponential backoff poller, transaction boundaries, AOP audit logging.</td>
    </tr>
    <tr>
      <td><strong>Database</strong></td>
      <td>MongoDB 7.0+ (<code>sentinelai_dev</code>)</td>
      <td>Document persistence with compound indexes (<code>status, severity</code>, <code>createdAt</code>, <code>assigneeId</code>). Soft deletion via <code>BaseEntity</code>.</td>
    </tr>
    <tr>
      <td><strong>Web App</strong></td>
      <td>React 18, Vite, TypeScript, TailwindCSS, Recharts, Lucide Icons</td>
      <td>Enterprise desktop dashboard: GRC risk matrix, compliance gap visualization, incident dispatching, SOC monitoring, and user management.</td>
    </tr>
    <tr>
      <td><strong>Mobile Console</strong></td>
      <td>React Native, Expo (SDK 51), TypeScript, Axios</td>
      <td>Native solver console: Assigned incident queue, live IOC URL threat scanning, evidence card rendering, solver notes, and status updates.</td>
    </tr>
    <tr>
      <td><strong>Threat Sensor</strong></td>
      <td>urlscan.io REST API v1</td>
      <td>Sandboxed headless URL scanning, HTTP response capture, contacted domains/IPs, screenshot generation, and threat verdict extraction.</td>
    </tr>
    <tr>
      <td><strong>Cyber AI Core</strong></td>
      <td>NVIDIA NIM API (<code>meta/llama-3.2-11b-vision-instruct</code>)</td>
      <td>Evidence interpretation, threat classification, key indicator identification, and concrete investigation/containment recommendations.</td>
    </tr>
  </tbody>
</table>

<div class="page-break"></div>

<h2>II. Services Offered by the System</h2>
<p>
  Similar to comprehensive security frameworks, SentinelAI organizes cyber defense operations into five interconnected service domains, as shown in Fig. 2 below:
</p>

<div class="diagram-container">
  <svg width="100%" height="220" viewBox="0 0 800 220" xmlns="http://www.w3.org/2000/svg">
    <!-- Root -->
    <rect x="275" y="10" width="250" height="34" rx="4" fill="#0f172a" stroke="#0284c7" stroke-width="2"/>
    <text x="400" y="32" font-family="Inter" font-size="9" font-weight="700" fill="#ffffff" text-anchor="middle">SentinelAI: Unified Security & Compliance Platform</text>

    <!-- Branching lines -->
    <path d="M400 44 L400 65 M100 65 L700 65 M100 65 L100 85 M250 65 L250 85 M400 65 L400 85 M550 65 L550 85 M700 65 L700 85" stroke="#64748b" stroke-width="1.5" fill="none"/>

    <!-- 5 Service Boxes -->
    <rect x="25" y="85" width="150" height="38" rx="4" fill="#eff6ff" stroke="#3b82f6"/>
    <text x="100" y="102" font-family="Inter" font-size="8" font-weight="700" fill="#1d4ed8" text-anchor="middle">1. Risk Management</text>
    <text x="100" y="115" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">5x5 GRC Matrix & Impact</text>

    <rect x="175" y="85" width="150" height="38" rx="4" fill="#f0fdf4" stroke="#22c55e"/>
    <text x="250" y="102" font-family="Inter" font-size="8" font-weight="700" fill="#15803d" text-anchor="middle">2. Compliance Auditing</text>
    <text x="250" y="115" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">ISO 27001 & PCI-DSS v4.0</text>

    <rect x="325" y="85" width="150" height="38" rx="4" fill="#fefce8" stroke="#eab308"/>
    <text x="400" y="102" font-family="Inter" font-size="8" font-weight="700" fill="#854d0e" text-anchor="middle">3. Vulnerability Mgmt</text>
    <text x="400" y="115" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">OWASP Top 10 & CVSS</text>

    <rect x="475" y="85" width="150" height="38" rx="4" fill="#fef2f2" stroke="#ef4444"/>
    <text x="550" y="102" font-family="Inter" font-size="8" font-weight="700" fill="#b91c1c" text-anchor="middle">4. Threat & IOC Detection</text>
    <text x="550" y="115" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">urlscan.io + Risk Engine</text>

    <rect x="625" y="85" width="150" height="38" rx="4" fill="#faf5ff" stroke="#a855f7"/>
    <text x="700" y="102" font-family="Inter" font-size="8" font-weight="700" fill="#7e22ce" text-anchor="middle">5. SOC Remediation</text>
    <text x="700" y="115" font-family="Inter" font-size="7" fill="#64748b" text-anchor="middle">Closed-Loop Solver Sync</text>

    <!-- Sub-feature drops -->
    <path d="M100 123 L100 145 M250 123 L250 145 M400 123 L400 145 M550 123 L550 145 M700 123 L700 145" stroke="#94a3b8" stroke-width="1.5" fill="none"/>

    <rect x="25" y="145" width="150" height="55" rx="3" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="100" y="162" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Likelihood &times; Impact Model</text>
    <text x="100" y="177" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Inherent / Residual Risk</text>
    <text x="100" y="192" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; 5 Enterprise Risk Categories</text>

    <rect x="175" y="145" width="150" height="55" rx="3" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="250" y="162" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; 93 ISO 27001 Controls</text>
    <text x="250" y="177" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; PCI-DSS Cardholder Data</text>
    <text x="250" y="192" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Automated Gap Detection</text>

    <rect x="325" y="145" width="150" height="55" rx="3" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="400" y="162" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; CVSS v3.1 Quantitative</text>
    <text x="400" y="177" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Affected Asset Linking</text>
    <text x="400" y="192" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; CVE & Exploit Tracking</text>

    <rect x="475" y="145" width="150" height="55" rx="3" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="550" y="162" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Sandboxed Deep Scan</text>
    <text x="550" y="177" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; 0-100 Heuristic Engine</text>
    <text x="550" y="192" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; NVIDIA AI Interpretation</text>

    <rect x="625" y="145" width="150" height="55" rx="3" fill="#ffffff" stroke="#cbd5e1"/>
    <text x="700" y="162" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Mobile Solver Assignment</text>
    <text x="700" y="177" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Real-Time Push Alerts</text>
    <text x="700" y="192" font-family="Inter" font-size="7.5" fill="#334155" text-anchor="middle">&bull; Automated MTTR Metrics</text>
  </svg>
  <div class="diagram-title">Fig 2. Hierarchical Breakdown of Core SentinelAI Services</div>
</div>

<h3>1. Risk Management (GRC)</h3>
<p>
  Risks are evaluated across five distinct organizational dimensions: <em>Management</em>, <em>Employee</em>, <em>Customer/Data</em>, <em>Financial</em>, and <em>External Threat</em>. The system computes both <strong>Inherent Risk</strong> (raw exposure before mitigation) and <strong>Residual Risk</strong> (retained risk after implementing technical and administrative safeguards). A real-time 5&times;5 matrix visually partitions risks into <code>LOW</code>, <code>MEDIUM</code>, <code>HIGH</code>, and <code>CRITICAL</code>.
</p>

<h3>2. Compliance Auditing & Regulatory Governance</h3>
<p>
  SentinelAI provides automated audit questionnaires and technical control checks for <strong>ISO/IEC 27001:2022</strong> (Annex A controls) and <strong>PCI-DSS v4.0</strong>. Control states are classified into <code>COMPLIANT</code>, <code>PARTIALLY_COMPLIANT</code>, and <code>NON_COMPLIANT</code>. When a control fails, a synchronized <em>Remediation Task</em> is automatically generated and assigned to the relevant infrastructure owner.
</p>

<h3>3. Vulnerability Management</h3>
<p>
  Identified flaws are structured according to the <strong>OWASP Top 10</strong> and standard Common Weakness Enumeration (CWE) hierarchies. Each vulnerability is scored via the Common Vulnerability Scoring System (<strong>CVSS v3.1</strong>), mapping metrics like Attack Vector (AV), Attack Complexity (AC), Privileges Required (PR), and Impact metrics (Confidentiality, Integrity, Availability). Flaws are bound directly to registered Assets.
</p>

<h3>4. Automated Phishing & IOC Threat Investigation</h3>
<p>
  A dedicated reconnaissance and analysis pipeline evaluates suspicious URLs, phishing links, and IP indicators. The Spring Boot backend securely submits targets to <strong>urlscan.io</strong> with private scan visibility, monitors completion via progressive backoff, normalizes evidence (HTTP status, contacted IPs, TLS certificates, redirects), and submits structured data to a deterministic scoring engine and <strong>NVIDIA NIM</strong>.
</p>

<h3>5. SOC Incident Response & Closed-Loop Remediation</h3>
<p>
  Incident management follows a formal state transition machine: <code>OPEN &rarr; ASSIGNED &rarr; IN_PROGRESS &rarr; RESOLVED &rarr; CLOSED</code>. The system automatically computes MTTR metrics and generates an immutable audit timeline. Assigned Issue Solvers receive real-time push alerts on their mobile devices and can resolve incidents directly from the field.
</p>

<div class="page-break"></div>

<h2>III. Working Process of the Proposed System</h2>
<p>
  The operational lifecycle follows a coordinated 7-step process connecting employees, SOC administrators, mobile issue solvers, backend micro-services, and external intelligence providers.
</p>

<div class="diagram-container">
  <svg width="100%" height="280" viewBox="0 0 800 280" xmlns="http://www.w3.org/2000/svg">
    <!-- Step 1 -->
    <circle cx="60" cy="50" r="18" fill="#0284c7"/>
    <text x="60" y="55" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">1</text>
    <rect x="90" y="32" width="280" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="100" y="47" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">1. Threat Detection & Ingestion</text>
    <text x="100" y="60" font-family="Inter" font-size="7.5" fill="#64748b">Employee reports URL &bull; Status set to OPEN &bull; INC ID created</text>

    <!-- Step 2 -->
    <circle cx="60" cy="110" r="18" fill="#0284c7"/>
    <text x="60" y="115" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">2</text>
    <rect x="90" y="92" width="280" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="100" y="107" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">2. Admin Triage & Solver Assignment</text>
    <text x="100" y="120" font-family="Inter" font-size="7.5" fill="#64748b">Admin assigns solver &bull; FCM push alert sent to mobile</text>

    <!-- Step 3 -->
    <circle cx="60" cy="170" r="18" fill="#0284c7"/>
    <text x="60" y="175" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">3</text>
    <rect x="90" y="152" width="280" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="100" y="167" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">3. Mobile Mobilization & IDOR Check</text>
    <text x="100" y="180" font-family="Inter" font-size="7.5" fill="#64748b">Solver opens case &bull; Backend verifies IDOR ownership</text>

    <!-- Step 4 -->
    <circle cx="60" cy="230" r="18" fill="#0284c7"/>
    <text x="60" y="235" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">4</text>
    <rect x="90" y="212" width="280" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="100" y="227" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">4. Sandboxed urlscan.io Submission</text>
    <text x="100" y="240" font-family="Inter" font-size="7.5" fill="#64748b">URL scheme validated (SSRF prevention) &bull; Scan UUID returned</text>

    <!-- Step 5 -->
    <circle cx="450" cy="50" r="18" fill="#16a34a"/>
    <text x="450" y="55" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">5</text>
    <rect x="480" y="32" width="290" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="490" y="47" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">5. Bounded Polling & Normalization</text>
    <text x="490" y="60" font-family="Inter" font-size="7.5" fill="#64748b">1.5x exponential backoff &bull; Extracts IPs, TLS, domains, redirects</text>

    <!-- Step 6 -->
    <circle cx="450" cy="110" r="18" fill="#16a34a"/>
    <text x="450" y="115" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">6</text>
    <rect x="480" y="92" width="290" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="490" y="107" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">6. Deterministic Risk Engine & AI Seam</text>
    <text x="490" y="120" font-family="Inter" font-size="7.5" fill="#64748b">0-100 mathematical risk score &bull; NVIDIA NIM explains evidence</text>

    <!-- Step 7 -->
    <circle cx="450" cy="170" r="18" fill="#16a34a"/>
    <text x="450" y="175" font-family="Inter" font-size="11" font-weight="700" fill="#ffffff" text-anchor="middle">7</text>
    <rect x="480" y="152" width="290" height="36" rx="4" fill="#f8fafc" stroke="#cbd5e1"/>
    <text x="490" y="167" font-family="Inter" font-size="8.5" font-weight="600" fill="#0f172a">7. Closed-Loop Mobile Resolution</text>
    <text x="490" y="180" font-family="Inter" font-size="7.5" fill="#64748b">Solver reviews report, adds notes, marks RESOLVED &bull; MTTR logged</text>

    <!-- Connectors -->
    <path d="M230 68 L230 92 M230 128 L230 152 M230 188 L230 212" stroke="#94a3b8" stroke-width="1.5" stroke-dasharray="2,2"/>
    <path d="M370 230 L410 230 L410 50 L440 50" stroke="#0284c7" stroke-width="1.5" fill="none"/>
    <path d="M625 68 L625 92 M625 128 L625 152" stroke="#94a3b8" stroke-width="1.5" stroke-dasharray="2,2"/>
  </svg>
  <div class="diagram-title">Fig 3. Step-by-Step Working Process Flow of SentinelAI</div>
</div>

<div class="callout-box">
  <strong>Key Architecture Rule: Eyes, Judge, and Brain</strong><br>
  &bull; <strong>urlscan.io (Eyes &bull; 👁️)</strong>: Discovers factual evidence (redirects, final destination, contacted IPs, screenshot).<br>
  &bull; <strong>Risk Engine (Judge &bull; ⚖️)</strong>: Authoritatively calculates the numerical 0–100 score and risk level (LOW/MED/HIGH/CRITICAL).<br>
  &bull; <strong>NVIDIA NIM (Brain &bull; 🧠)</strong>: Explains the evidence like a human security analyst and suggests containment actions.
</div>

<h2>IV. Core Algorithms & Mathematical Formulations</h2>

<h3>1. Deterministic IOC Threat Scoring Algorithm</h3>
<p>
  To prevent non-deterministic machine learning hallucinations from corrupting threat classifications, SentinelAI utilizes a multi-factor additive mathematical scoring function:
</p>

<div class="formula-box">
  <div class="formula-title">Equation 1: Deterministic Threat Score Formula</div>
  $$S_{\text{IOC}} = \min\left(100, \; w_p \cdot S_{\text{provider}} + \sum_{i=1}^{n} H_i\right)$$
</div>

<p>Where $S_{\text{provider}} \in [0, 100]$ is the raw provider engine score ($w_p = 1.0$), and $H_i$ denotes heuristic penalties:</p>

<table>
  <thead>
    <tr>
      <th>Heuristic Factor ($H_i$)</th>
      <th>Penalty Weight</th>
      <th>Trigger Condition & Security Rationale</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td>$H_{\text{category}}$</td>
      <td><strong>+40</strong></td>
      <td>Target explicitly categorized under phishing, malware distribution, or active scam.</td>
    </tr>
    <tr>
      <td>$H_{\text{tags}}$</td>
      <td><strong>+35</strong></td>
      <td>Hostile tags (e.g., <code>malicious</code>, <code>credential_stealer</code>, <code>exploit_kit</code>) detected.</td>
    </tr>
    <tr>
      <td>$H_{\text{brand}}$</td>
      <td><strong>+30</strong></td>
      <td>Impersonated corporate brand detected (e.g. Microsoft, Google, PayPal login imitation).</td>
    </tr>
    <tr>
      <td>$H_{\text{engines}}$</td>
      <td><strong>Up to +30</strong></td>
      <td>Additive $+10$ points per flagged third-party threat detection engine (capped at 30).</td>
    </tr>
    <tr>
      <td>$H_{\text{ip\_host}}$</td>
      <td><strong>+25</strong></td>
      <td>Target URL utilizes a raw IPv4/IPv6 address instead of an authenticated domain name.</td>
    </tr>
    <tr>
      <td>$H_{\text{abuse\_tld}}$</td>
      <td><strong>+20</strong></td>
      <td>Domain registered on statistically high-abuse TLDs (e.g., <code>.top</code>, <code>.xyz</code>, <code>.tk</code>, <code>.cc</code>).</td>
    </tr>
    <tr>
      <td>$H_{\text{keywords}}$</td>
      <td><strong>+10 / +25</strong></td>
      <td>Credential-harvesting keywords present in path (1 keyword = $+10$; $\ge 2$ keywords = $+25$).</td>
    </tr>
    <tr>
      <td>$H_{\text{redirects}}$</td>
      <td><strong>+15</strong></td>
      <td>Excessive redirection chain (hop count $> 2$).</td>
    </tr>
    <tr>
      <td>$H_{\text{cross\_domain}}$</td>
      <td><strong>+20</strong></td>
      <td>Initial submitted domain differs from the final destination landing domain.</td>
    </tr>
    <tr>
      <td>$H_{\text{abnormal\_network}}$</td>
      <td><strong>+15</strong></td>
      <td>Abnormal network footprint (contacted external domains count $> 10$).</td>
    </tr>
  </tbody>
</table>

<div class="formula-box">
  <div class="formula-title">Equation 2: Verdict & Risk Level Mapping</div>
  $$\text{Verdict} = \begin{cases} 
  \text{MALICIOUS}, & S_{\text{IOC}} \ge 75 \;\lor\; S_{\text{provider}} \ge 60 \\
  \text{SUSPICIOUS}, & 40 \le S_{\text{IOC}} < 75 \\
  \text{SAFE}, & S_{\text{IOC}} < 40 
  \end{cases}
  \quad
  \text{Risk Level} = \begin{cases}
  \text{CRITICAL}, & S_{\text{IOC}} \ge 80 \\
  \text{HIGH}, & 60 \le S_{\text{IOC}} < 80 \\
  \text{MEDIUM}, & 40 \le S_{\text{IOC}} < 60 \\
  \text{LOW}, & 20 \le S_{\text{IOC}} < 40 \\
  \text{NEGLIGIBLE}, & S_{\text{IOC}} < 20
  \end{cases}$$
</div>

<div class="page-break"></div>

<h3>2. Progressive Exponential Backoff Algorithm for Polling</h3>
<p>
  When asynchronous threat scans are submitted, urlscan.io queues the URL in a sandboxed browser cluster. To avoid HTTP 429 rate limit penalties and optimize network utilization, SentinelAI applies bounded exponential backoff:
</p>

<div class="formula-box">
  <div class="formula-title">Equation 3: Bounded Exponential Backoff with Jitter</div>
  $$T_k = \min\left(T_{\max}, \; T_0 \cdot \gamma^k\right) + \delta_k$$
</div>
<p>
  Where $T_0 = 2000\text{ ms}$, $\gamma = 1.5$ (scaling factor), $T_{\max} = 10000\text{ ms}$, $\delta_k \sim \mathcal{U}(0, 250\text{ ms})$ (random uniform jitter), and maximum polling iterations $k \le 10$. If the provider returns HTTP 404, the poller treats the scan as &ldquo;in progress&rdquo; until timeout.
</p>

<h3>3. GRC 5&times;5 Risk Matrix & Residual Risk Calculation</h3>
<p>
  Enterprise risk is scored by combining ordinal Likelihood ($L \in [1, 5]$) and Impact ($I \in [1, 5]$):
</p>

<div class="formula-box">
  <div class="formula-title">Equation 4: Inherent and Residual Risk</div>
  $$R_{\text{inh}} = L \times I, \quad R_{\text{inh}} \in [1, 25]$$
  $$R_{\text{res}} = R_{\text{inh}} \cdot \left(1 - \eta_{\text{ctrl}}\right), \quad \eta_{\text{ctrl}} = \frac{1}{m} \sum_{j=1}^{m} w_j \cdot c_j$$
</div>
<p>
  Where $\eta_{\text{ctrl}} \in [0.0, 1.0]$ represents the aggregate operational efficacy of verified mitigating controls ($c_j$).
</p>

<h3>4. Quantitative Compliance Score Formulation</h3>
<p>
  For any standard $\mathcal{F} \in \{\text{ISO 27001}, \text{PCI-DSS v4.0}\}$, the global compliance index $C_{\mathcal{F}}$ is derived as:
</p>

<div class="formula-box">
  <div class="formula-title">Equation 5: Framework Compliance Percentage</div>
  $$C_{\mathcal{F}} = \frac{\sum_{i=1}^{N} \omega_i \cdot \phi(s_i)}{\sum_{i=1}^{N} \omega_i} \times 100\%$$
</div>
<p>
  Where $\omega_i \in [1, 3]$ represents control criticality, and $\phi(s_i)$ evaluates compliance: $1.0$ for <code>COMPLIANT</code>, $0.5$ for <code>PARTIALLY_COMPLIANT</code>, and $0.0$ for <code>NON_COMPLIANT</code>.
</p>

<h2>V. Experimental Verification & Test Results</h2>
<p>
  SentinelAI underwent exhaustive test suite execution across all platform components:
</p>

<table>
  <thead>
    <tr>
      <th>Verification Target</th>
      <th>Execution Command / Scope</th>
      <th>Verification Focus</th>
      <th>Result</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Backend Full Suite</strong></td>
      <td><code>mvn test</code></td>
      <td>156 automated test cases covering Auth, Incidents, Risks, Compliance, Remediations, SOC, and IOC</td>
      <td><strong>156 passed, 0 failures, 0 errors</strong><br><span class="badge badge-low">BUILD SUCCESS</span></td>
    </tr>
    <tr>
      <td><strong>Targeted IOC Suite</strong></td>
      <td><code>mvn test "-Dtest=Urlscan*Test"</code></td>
      <td>MockRestServiceServer tests: 404 in-progress, 410 gone, 429 rate limit, 500 error, URL scheme validation</td>
      <td><strong>13 passed, 0 failures, 0 errors</strong><br><span class="badge badge-low">BUILD SUCCESS</span></td>
    </tr>
    <tr>
      <td><strong>Real Mongo E2E Test</strong></td>
      <td><code>mvn test "-Dtest=Phase25IocRealMongoIntegrationTest"</code></td>
      <td>Live E2E test against <code>sentinelai_dev</code>: real solver login, incident assignment, live scan UUID, IDOR 403 checks</td>
      <td><strong>1 passed, 0 failures</strong><br><span class="badge badge-low">VERIFIED (Live urlscan & NVIDIA)</span></td>
    </tr>
    <tr>
      <td><strong>Mobile TypeScript Check</strong></td>
      <td><code>npx tsc --noEmit</code></td>
      <td>Type safety across React Native / Expo screens, navigators, and API models</td>
      <td><strong>0 errors</strong><br><span class="badge badge-low">CLEAN TYPECHECK</span></td>
    </tr>
    <tr>
      <td><strong>Web Production Build</strong></td>
      <td><code>npm run build</code></td>
      <td>Vite production bundle compilation, Rollup tree-shaking, and minification (3,103 modules)</td>
      <td><strong>0 errors (34.59s)</strong><br><span class="badge badge-low">DEPLOYMENT READY</span></td>
    </tr>
  </tbody>
</table>

<h2>VI. Comparative Analysis with Prior Work</h2>
<table>
  <thead>
    <tr>
      <th>Architectural Dimension</th>
      <th>Conventional Legacy Security Tools</th>
      <th>Prior Academic Reference (IJERT)</th>
      <th>SentinelAI Platform (Our Implementation)</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Platform Architecture</strong></td>
      <td>Siloed legacy tools (separate GRC, SIEM, and ticketing tools).</td>
      <td>PHP Application/Web server with MySQL database.</td>
      <td>Cloud-Native: Spring Boot 3.3 + MongoDB + React 18 + React Native Expo.</td>
    </tr>
    <tr>
      <td><strong>Threat Detection</strong></td>
      <td>Static signature-based blacklists.</td>
      <td>Naive Bayes classification on static 41,000 dataset.</td>
      <td>Live sandboxed scanning (urlscan.io) + 10-factor deterministic heuristics + NVIDIA NIM LLM.</td>
    </tr>
    <tr>
      <td><strong>AI Precedence</strong></td>
      <td>No AI or unconstrained hallucinating chatbot.</td>
      <td>Statistical Naive Bayes classifier.</td>
      <td>Hybrid: Deterministic engine sets authoritative risk; LLM explains evidence.</td>
    </tr>
    <tr>
      <td><strong>Mobile Availability</strong></td>
      <td>Desktop-only web dashboards.</td>
      <td>None (desktop browser only).</td>
      <td>Native iOS/Android App for Issue Solvers with biometrics and push alerts.</td>
    </tr>
    <tr>
      <td><strong>Security Controls</strong></td>
      <td>Basic session cookies.</td>
      <td>Basic database password checks.</td>
      <td>Stateless JWT, IDOR protection, SSRF isolation, AOP tamper-evident audit logs.</td>
    </tr>
  </tbody>
</table>

<h2>VII. Conclusion</h2>
<p>
  <strong>SentinelAI</strong> successfully establishes that enterprise risk assessment, regulatory compliance auditing, and active threat intelligence can be unified into an integrated, cloud-native architecture without sacrificing security boundaries. By strictly separating evidence collection (<strong>urlscan.io</strong>), authoritative mathematical judgment (<strong>Deterministic Risk Engine</strong>), and human-readable analysis (<strong>NVIDIA NIM</strong>), the platform delivers unprecedented visibility, operational agility, and closed-loop remediation across enterprise environments.
</p>

</body>
</html>
"""

output_html = r"C:\Users\janak\OneDrive\Desktop\BOTH\SentinelAI_Project_Documentation.html"
output_pdf_desktop = r"C:\Users\janak\OneDrive\Desktop\BOTH\SentinelAI_Project_Documentation.pdf"
output_pdf_backend = r"C:\Users\janak\OneDrive\Desktop\BOTH\sentinelai-backend\SentinelAI_Project_Documentation.pdf"

with open(output_html, "w", encoding="utf-8") as f:
    f.write(html_content)
print("Wrote HTML to:", output_html)

chrome_cmd = [
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    "--headless",
    "--disable-gpu",
    "--no-pdf-header-footer",
    f"--print-to-pdf={output_pdf_desktop}",
    output_html
]

print("Executing Chrome headless print-to-pdf...")
res = subprocess.run(chrome_cmd, capture_output=True, text=True)
print("Chrome exit code:", res.returncode)

if os.path.exists(output_pdf_desktop):
    size = os.path.getsize(output_pdf_desktop)
    print(f"Generated PDF successfully: {output_pdf_desktop} ({size} bytes)")
    import shutil
    shutil.copyfile(output_pdf_desktop, output_pdf_backend)
    print(f"Copied PDF to backend: {output_pdf_backend}")
else:
    print("PDF generation failed! Stderr:", res.stderr)
