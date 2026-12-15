import os
import subprocess
import shutil

html_content = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>SentinelAI vs. 2018 IJERT Research Paper: Comprehensive Comparative Analysis</title>
<style>
  @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&family=Merriweather:ital,wght@0,300;0,400;0,700;1,300&display=swap');

  @page {
    size: A4;
    margin: 16mm 14mm 16mm 14mm;
    @bottom-right {
      content: "Page " counter(page);
      font-family: 'Inter', sans-serif;
      font-size: 8pt;
      color: #64748b;
    }
    @top-left {
      content: "SentinelAI Architectural Evolution & Comparative Analysis";
      font-family: 'Inter', sans-serif;
      font-size: 8pt;
      color: #94a3b8;
      font-weight: 500;
    }
  }

  * { box-sizing: border-box; }

  body {
    font-family: 'Merriweather', serif;
    font-size: 9pt;
    line-height: 1.55;
    color: #1e293b;
    background: #ffffff;
    margin: 0;
    padding: 0;
  }

  h1, h2, h3, h4, h5, h6 {
    font-family: 'Inter', sans-serif;
    color: #0f172a;
    font-weight: 700;
    margin-top: 1.2em;
    margin-bottom: 0.35em;
    page-break-after: avoid;
  }

  h1.doc-title {
    font-size: 19pt;
    font-weight: 800;
    text-align: center;
    line-height: 1.2;
    color: #0f172a;
    margin-top: 0;
    margin-bottom: 4px;
    letter-spacing: -0.02em;
  }

  .doc-subtitle {
    font-family: 'Inter', sans-serif;
    font-size: 10.5pt;
    font-weight: 500;
    text-align: center;
    color: #0284c7;
    margin-bottom: 14px;
    line-height: 1.35;
  }

  .meta-banner {
    font-family: 'Inter', sans-serif;
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 10px 14px;
    margin-bottom: 16px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
    font-size: 8pt;
    page-break-inside: avoid;
  }

  .meta-banner strong {
    color: #0f172a;
  }

  .badge {
    display: inline-block;
    padding: 2px 7px;
    border-radius: 4px;
    font-size: 7.5pt;
    font-weight: 600;
    font-family: 'Inter', sans-serif;
    text-transform: uppercase;
  }

  .badge-old {
    background: #fee2e2;
    color: #991b1b;
    border: 1px solid #f87171;
  }

  .badge-new {
    background: #dcfce7;
    color: #166534;
    border: 1px solid #4ade80;
  }

  p {
    margin-top: 0;
    margin-bottom: 0.75em;
    text-align: justify;
  }

  ul, ol {
    margin-top: 0;
    margin-bottom: 0.75em;
    padding-left: 20px;
  }

  li {
    margin-bottom: 3px;
  }

  table {
    width: 100%;
    border-collapse: collapse;
    margin: 12px 0;
    font-family: 'Inter', sans-serif;
    font-size: 8pt;
    page-break-inside: avoid;
  }

  th, td {
    border: 1px solid #cbd5e1;
    padding: 6px 9px;
    text-align: left;
    vertical-align: top;
  }

  th {
    background: #0f172a;
    color: #f8fafc;
    font-weight: 600;
  }

  tr:nth-child(even) {
    background: #f8fafc;
  }

  .callout {
    background: #f0f9ff;
    border-left: 4px solid #0284c7;
    padding: 9px 12px;
    margin: 12px 0;
    font-size: 8.5pt;
    border-radius: 0 6px 6px 0;
    page-break-inside: avoid;
  }

  .callout-title {
    font-family: 'Inter', sans-serif;
    font-weight: 700;
    color: #0369a1;
    margin-bottom: 3px;
    font-size: 8.5pt;
  }

  .callout-warning {
    background: #fffbeb;
    border-left: 4px solid #d97706;
  }
  .callout-warning .callout-title {
    color: #b45309;
  }

  .flow-box {
    background: #f1f5f9;
    border: 1px solid #cbd5e1;
    border-radius: 8px;
    padding: 10px;
    margin: 12px 0;
    font-family: 'JetBrains Mono', monospace;
    font-size: 7.5pt;
    line-height: 1.45;
    page-break-inside: avoid;
  }

  .arch-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
    margin: 12px 0;
    page-break-inside: avoid;
  }

  .arch-card {
    border: 1px solid #cbd5e1;
    border-radius: 6px;
    padding: 10px;
    background: #fafafa;
    font-family: 'Inter', sans-serif;
    font-size: 7.5pt;
  }

  .arch-card h4 {
    margin-top: 0;
    margin-bottom: 6px;
    font-size: 8.5pt;
  }

  .arch-card-old {
    border-top: 3px solid #ef4444;
  }

  .arch-card-new {
    border-top: 3px solid #10b981;
  }

  .section-block {
    page-break-inside: avoid;
    margin-bottom: 12px;
  }
</style>
</head>
<body>

<h1 class="doc-title">Comprehensive Comparative Analysis Report</h1>
<div class="doc-subtitle">
  Evaluating the 2018 Academic Baseline against the 2026 Production SentinelAI Platform
</div>

<div class="meta-banner">
  <div>
    <strong>Baseline Reference Document (Older Academic Version):</strong><br>
    <em>"Cyber Security and Compliance Management through a Single Integrated Platform"</em><br>
    Published: <strong>IJERT Vol. 7 Issue 09, September-2018</strong> (ISSN: 2278-0181)<br>
    Authors: Mrinali P. Jagtap, Amit R. Pagar, Tushar B. Meshram (Symbiosis International Univ.)
  </div>
  <div>
    <strong>Production Implementation (New Enterprise Version):</strong><br>
    <em>"SentinelAI &ndash; Integrated Cyber GRC, Active Threat Intelligence &amp; Mobile Incident Platform"</em><br>
    Architecture: <strong>Spring Boot 3 (Java 21) + React 18 (Vite) + React Native / Expo</strong><br>
    Engines: <strong>urlscan.io Live Sandbox + Deterministic Risk Engine + NVIDIA NIM 70B LLM</strong>
  </div>
</div>

<div class="section-block">
  <h2>1. Executive Summary &amp; Core Problem Statement</h2>
  <p>
    Both the 2018 research paper and our new <strong>SentinelAI</strong> platform address the identical fundamental enterprise dilemma: 
    <strong>the fragmentation, exorbitant licensing costs, and operational friction of siloed cybersecurity systems</strong>. Historically, 
    organizations purchased disjointed tools from different vendors for compliance auditing, threat intelligence, vulnerability scanning, risk management, and incident reporting. 
    This fragmentation resulted in scattered data, extensive paper-driven questionnaires, delayed remediation, and left startups and mid-market organizations critically vulnerable.
  </p>
  <p>
    While the <strong>2018 paper proposed a high-level, conceptual 3-tier PHP prototype</strong> with offline machine learning scripts, 
    <strong>SentinelAI represents a generational, production-grade cloud-native engineering breakthrough</strong>. SentinelAI replaces theoretical ideas with an automated, 
    dual-persona (Employee + SOC Issue Solver) system featuring live sandbox execution, zero-knowledge threat triage, deterministic mathematical risk assessment, 
    large language model (LLM) explanation, and native mobile incident response.
  </p>
</div>

<div class="section-block">
  <h2>2. High-Level Architectural Comparison</h2>
  <div class="arch-grid">
    <div class="arch-card arch-card-old">
      <h4><span class="badge badge-old">Older Version (2018 Paper)</span> Monolithic 3-Tier PHP Stack</h4>
      <ul>
        <li><strong>Frontend:</strong> Static HTML/CSS accessed exclusively through a desktop browser.</li>
        <li><strong>Backend:</strong> Monolithic PHP scripts communicating directly with database files.</li>
        <li><strong>Data Layer:</strong> Relational SQL database holding questionnaire responses and risk logs.</li>
        <li><strong>Threat Model:</strong> Offline Naive Bayes / SVM script trained on a static 2016 CSV dataset (41k records).</li>
        <li><strong>Mobility:</strong> Non-existent; strictly confined to desktop workstations.</li>
        <li><strong>Security Posture:</strong> Hardcoded DB connection parameters, basic cookies, no API key isolation.</li>
      </ul>
    </div>

    <div class="arch-card arch-card-new">
      <h4><span class="badge badge-new">New Version (SentinelAI 2026)</span> Decoupled Cloud-Native Stack</h4>
      <ul>
        <li><strong>Web Frontend:</strong> React 18, TypeScript, Vite, TailwindCSS, Recharts, dark/light theme.</li>
        <li><strong>Backend Architecture:</strong> Spring Boot 3.x, Java 21, Spring Security with stateless JWT rotation.</li>
        <li><strong>Data Layer:</strong> MongoDB NoSQL with schema validation, compound indices, and audit timelines.</li>
        <li><strong>Threat Pipeline:</strong> Live <code>urlscan.io</code> sandbox + Deterministic Risk Engine + NVIDIA NIM LLM.</li>
        <li><strong>Field Mobility:</strong> React Native / Expo app for field Issue Solvers &amp; corporate Employees.</li>
        <li><strong>Security Posture:</strong> Strict zero-leakage backend secret isolation, Firebase Google OAuth 2.0.</li>
      </ul>
    </div>
  </div>

  <div class="flow-box">
<strong>INCIDENT &amp; THREAT INVESTIGATION PIPELINE COMPARISON:</strong><br><br>
[2018 Paper]: Suspicious URL &rarr; PHP Script &rarr; Offline SVM/Naive Bayes (32 Static Lexical Features) &rarr; Binary Safe/Phishing Output<br><br>
[SentinelAI]: Suspicious URL &rarr; Issue Solver Mobile &rarr; Spring Boot REST API (/api/v1/ioc/analyze)<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&boxur;&rarr; urlscan.io (Live Sandbox Execution: DOM, DNS, TLS, Redirections)<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&boxur;&rarr; Deterministic Risk Engine (Authoritative 0&ndash;100 Score &amp; Severity Level)<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&boxur;&rarr; NVIDIA NIM (Llama 3.1 70B: Technical Breakdown &amp; Remediation Steps)<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&boxur;&rarr; Auto-Generated Incident Audit Timeline Note &amp; Field Remediation Update
  </div>
</div>

<div class="section-block">
  <h2>3. Domain-by-Domain Architectural Differentiation</h2>

  <h3>A. Threat Detection &amp; Phishing / IOC Investigation</h3>
  <p>
    The threat investigation domain represents the most decisive technological advancement:
  </p>
  <ul>
    <li>
      <strong>2018 Paper (Lexical Static Classification):</strong> Relied on an offline dataset of 41,000 URLs trained using Naive Bayes and Support Vector Machines (SVM) on 32 syntactic string features (e.g. counting the number of dots, hyphens, URL length, or raw IP hosts).<br>
      <em>Inherent Failure Mode:</em> Completely ineffective against modern attacks. It cannot detect zero-day phishing hosted on legitimate CDNs (Azure, AWS S3, Google Firebase), cannot trace multi-stage HTTP redirects, cannot detect cloaked login forms, and has zero insight into SSL/TLS validity or autonomous system numbers (ASNs).
    </li>
    <li>
      <strong>SentinelAI (Live Multi-Tier Threat Intelligence):</strong> Employs a defense-in-depth pipeline:
      <ol>
        <li><strong>Active Sandbox Scanning (urlscan.io API):</strong> Submits suspicious URLs to a live headless browser sandbox that captures DOM snapshots, intercepts network payloads, maps DNS chains, records contacting IPs, and evaluates TLS certificate authenticity.</li>
        <li><strong>Authoritative Deterministic Risk Engine:</strong> Eliminates hallucination risks by computing an authoritative 0&ndash;100 score based on mathematical security heuristics (verdict flags, suspicious TLDs, IP reputation, form inputs).</li>
        <li><strong>NVIDIA NIM Generative AI (LLM):</strong> Converts normalized telemetry into natural language SOC executive summaries, technical impact explanations, and prioritized remediation playbooks.</li>
        <li><strong>Graceful Resilient Fallback:</strong> If third-party AI APIs become unreachable, SentinelAI automatically falls back to deterministic rule-based analysis, ensuring 100% operational continuity.</li>
      </ol>
    </li>
  </ul>
</div>

<div class="section-block">
  <h3>B. Field Mobility &amp; Incident Operations</h3>
  <ul>
    <li>
      <strong>2018 Paper (Zero Mobile Accessibility):</strong> Desktop-only browser interface. On-call responders had to access a physical PC to view alerts. There was no role separation or field notification system.
    </li>
    <li>
      <strong>SentinelAI (Dual-Persona Mobile Application):</strong> Native <strong>React Native / Expo</strong> mobile app built for field speed:
      <ul>
        <li><strong>Employee Persona:</strong> One-tap Google OAuth 2.0 sign-in enabling instant submission of phishing emails and URLs with camera attachments directly from smartphones.</li>
        <li><strong>Issue Solver Persona:</strong> Role-based dispatch dashboard where engineers inspect assigned incidents, trigger on-demand IOC investigations, receive AI explanations, and update incident statuses (<code>IN_PROGRESS</code> &rarr; <code>RESOLVED</code>) directly in the field.</li>
      </ul>
    </li>
  </ul>
</div>

<div class="section-block">
  <h3>C. Regulatory Compliance &amp; Audit Governance</h3>
  <ul>
    <li>
      <strong>2018 Paper (Static 2-Framework Questionnaire):</strong> Supported only <strong>ISO 27001</strong> and <strong>PCI DSS</strong>. Auditors manually checked static HTML checkboxes; output was a basic static pie chart showing compliance percentages alongside generic recommendations.
    </li>
    <li>
      <strong>SentinelAI (Enterprise Multi-Standard GRC Engine):</strong> Provides continuous compliance assessment across <strong>ISO 27001, SOC 2, NIST CSF, GDPR, HIPAA, and PCI-DSS</strong>. Incorporates continuous control health scoring, dynamic gap assessments, evidence attachment archives, and automated executive PDF audit reports.
    </li>
  </ul>
</div>

<div class="section-block">
  <h3>D. Vulnerability Assessment &amp; Lifecycle Management</h3>
  <ul>
    <li>
      <strong>2018 Paper (Ad-Hoc Single URL Scanner):</strong> Fired a basic open-source web penetration script against a test URL (<em>demo.testfire.net</em>) and printed a static text list of high/medium/low findings without assignment or tracking.
    </li>
    <li>
      <strong>SentinelAI (Enterprise CVE/CVSS Lifecycle):</strong> Integrates full vulnerability management: asset inventory linking (cloud servers, databases, endpoints), <strong>CVSS v3.1</strong> mathematical scoring, remediation task delegation to solvers, SLA countdowns, and stateful lifecycle tracking (<code>OPEN</code> &rarr; <code>IN_PROGRESS</code> &rarr; <code>RESOLVED</code>).
    </li>
  </ul>
</div>

<div class="section-block">
  <h3>E. Risk Governance &amp; Quantitative Scoring</h3>
  <ul>
    <li>
      <strong>2018 Paper (Qualitative 3x3 Grid):</strong> Evaluated risk via a rudimentary 3x3 matrix (Likelihood &times; Severity) categorized into 5 static buckets (Management, Employee, Customer, Financial, External) with no mitigation workflows.
    </li>
    <li>
      <strong>SentinelAI (Quantitative Enterprise Risk Register):</strong> Calculates <strong>Risk Priority Numbers (RPN)</strong>, supports formal treatment strategies (<strong>Mitigate, Transfer, Avoid, Accept</strong>), maps risk owners, and generates interactive risk heatmaps for executive review.
    </li>
  </ul>
</div>

<div class="section-block">
  <h3>F. Policy Management &amp; SOC Dashboard</h3>
  <ul>
    <li>
      <strong>2018 Paper:</strong> <em>Completely omitted both modules.</em> Lacked policy versioning and operational triage consoles.
    </li>
    <li>
      <strong>SentinelAI:</strong>
      <ul>
        <li><strong>Policy Management:</strong> Centralized repository for company security policies with version control, review lifecycles, employee read-acknowledgment tracking, and direct mapping to compliance controls.</li>
        <li><strong>SOC Command Dashboard:</strong> Real-time security telemetry center featuring live incident streams, <strong>MITRE ATT&amp;CK</strong> technique categorization, automated triage, and analyst assignment.</li>
      </ul>
    </li>
  </ul>
</div>

<div class="section-block">
  <h2>4. Detailed Feature-by-Feature Matrix</h2>
  <table>
    <thead>
      <tr>
        <th style="width: 22%;">Dimension / Feature</th>
        <th style="width: 38%;">2018 Academic Paper (Older Baseline)</th>
        <th style="width: 40%;">SentinelAI Platform (2026 Production)</th>
      </tr>
    </thead>
    <tbody>
      <tr>
        <td><strong>Core Architecture</strong></td>
        <td>Monolithic PHP with direct DB query scripts.</td>
        <td>Spring Boot 3 (Java 21) REST micro-architecture, React 18 (Vite), React Native Expo, MongoDB NoSQL.</td>
      </tr>
      <tr>
        <td><strong>Threat Investigation</strong></td>
        <td>Offline ML (Naive Bayes / SVM) on 32 syntactic string features from a 2016 static dataset.</td>
        <td>Live Sandbox execution via <code>urlscan.io</code> inspecting DOM, network payloads, DNS, and TLS certificates.</td>
      </tr>
      <tr>
        <td><strong>Risk Scoring Engine</strong></td>
        <td>Basic binary threshold classification (Phishing vs. Safe).</td>
        <td>Algorithmic Deterministic Risk Engine computing authoritative 0&ndash;100 scores and 5 severity tiers.</td>
      </tr>
      <tr>
        <td><strong>AI Explainer Layer</strong></td>
        <td>Static word frequency probability table.</td>
        <td>NVIDIA NIM (Llama 3.1 70B) generating SOC analyst-level technical summaries and remediation playbooks.</td>
      </tr>
      <tr>
        <td><strong>High Availability</strong></td>
        <td>None. Script crash stops the system completely.</td>
        <td>Circuit-breaker architecture with automated deterministic rule fallback for 100% operational uptime.</td>
      </tr>
      <tr>
        <td><strong>Mobile Incident App</strong></td>
        <td>None. Confined strictly to desktop browsers.</td>
        <td>Dedicated React Native / Expo mobile app for Employee reporting and Issue Solver remediation.</td>
      </tr>
      <tr>
        <td><strong>Authentication Security</strong></td>
        <td>Basic PHP session cookies, unhashed/plain DB passwords.</td>
        <td>Stateless JWT with access/refresh rotation, Firebase Google OAuth 2.0, SecureStore encryption.</td>
      </tr>
      <tr>
        <td><strong>API Secret Protection</strong></td>
        <td>No external APIs; DB passwords stored in code.</td>
        <td>Zero-leakage architecture: all API keys strictly enclosed in backend environment variables.</td>
      </tr>
      <tr>
        <td><strong>Compliance Scope</strong></td>
        <td>2 static questionnaires (ISO 27001, PCI DSS).</td>
        <td>6 major frameworks (ISO 27001, SOC 2, NIST CSF, GDPR, HIPAA, PCI-DSS) with automated audit PDFs.</td>
      </tr>
      <tr>
        <td><strong>Vulnerability Lifecycle</strong></td>
        <td>Ad-hoc web penetration script on a single URL.</td>
        <td>Enterprise CVE/CVSS tracking, asset inventory linkage, solver task delegation, and SLA timers.</td>
      </tr>
      <tr>
        <td><strong>Risk Register</strong></td>
        <td>Static 3x3 qualitative matrix across 5 rigid categories.</td>
        <td>Quantitative RPN scoring, 4 formal treatment strategies (Mitigate/Transfer/Avoid/Accept), heatmaps.</td>
      </tr>
      <tr>
        <td><strong>Policy Management</strong></td>
        <td>Not implemented.</td>
        <td>Full policy lifecycle (Draft &rarr; Approval &rarr; Publish), versioning, employee tracking, control mapping.</td>
      </tr>
      <tr>
        <td><strong>SOC Dashboard</strong></td>
        <td>Not implemented.</td>
        <td>Real-time SOC operations center with live alerts, MITRE ATT&amp;CK tagging, and audit timelines.</td>
      </tr>
      <tr>
        <td><strong>Employee Awareness</strong></td>
        <td>Static FAQ script and basic rule-based GDPR bot.</td>
        <td>Integrated mobile reporting portal, automated awareness telemetry, and real-time security alerts.</td>
      </tr>
    </tbody>
  </table>
</div>

<div class="section-block">
  <h2>5. Security &amp; Key Governance Engineering</h2>
  <div class="callout callout-warning">
    <div class="callout-title">The Fundamental Vulnerability of the 2018 Design</div>
    In 2018-era web architectures, business logic, threat algorithms, and database credentials were frequently mingled in server scripts. A single unauthorized file read would expose the entire environment. Furthermore, static offline ML models could not adapt to rapidly shifting attacker infrastructure.
  </div>

  <p><strong>SentinelAI adheres to modern zero-trust enterprise security:</strong></p>
  <ul>
    <li>
      <strong>Zero Secret Leakage:</strong> External API keys (<code>URLSCAN_API_KEY</code>, <code>NVIDIA_API_KEY</code>) exist exclusively in backend <code>.env</code> configurations. They are never transmitted over REST payloads or bundled into React Native or Android APK artifacts.
    </li>
    <li>
      <strong>Separation of Judgment and Explanation:</strong> Artificial intelligence is decoupled from authoritative decision-making. The LLM is strictly used as an <em>explainer and synthesizer</em>. Authoritative risk scores and severities are calculated deterministically by Java algorithms, neutralizing prompt injection and AI hallucination risks.
    </li>
    <li>
      <strong>Cryptographic Session Security:</strong> Access tokens are short-lived, while refresh tokens are stored inside hardware-backed storage (Expo <code>SecureStore</code> on mobile devices).
    </li>
  </ul>
</div>

<div class="section-block">
  <h2>6. Conclusion</h2>
  <div class="callout">
    <div class="callout-title">Final Verdict &amp; Impact</div>
    The 2018 research paper made a valuable conceptual contribution by demonstrating the strategic need for an integrated cybersecurity management platform. 
    <strong>SentinelAI</strong> operationalizes that vision into an enterprise-ready, cloud-native ecosystem &mdash; combining live threat telemetry, 
    authoritative deterministic risk calculation, Generative AI explanation, and field mobility into a single unified defense solution.
  </div>
</div>

</body>
</html>
"""

output_html = r"C:\Users\janak\OneDrive\Desktop\BOTH\SentinelAI_vs_2018_Paper_Comparative_Analysis.html"
output_pdf_desktop = r"C:\Users\janak\OneDrive\Desktop\BOTH\SentinelAI_vs_2018_Paper_Comparative_Analysis.pdf"
output_pdf_backend = r"C:\Users\janak\OneDrive\Desktop\BOTH\sentinelai-backend\SentinelAI_vs_2018_Paper_Comparative_Analysis.pdf"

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
    shutil.copyfile(output_pdf_desktop, output_pdf_backend)
    print(f"Copied PDF to backend folder: {output_pdf_backend}")
else:
    print("PDF generation failed! Stderr:", res.stderr)
