import sys
import os
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, PageBreak, KeepTogether, HRFlowable
)
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.pdfgen import canvas

class NumberedCanvas(canvas.Canvas):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self._saved_page_states = []

    def showPage(self):
        self._saved_page_states.append(dict(self.__dict__))
        self._startPage()

    def save(self):
        num_pages = len(self._saved_page_states)
        for state in self._saved_page_states:
            self.__dict__.update(state)
            self.draw_page_decorations(num_pages)
            super().showPage()
        super().save()

    def draw_page_decorations(self, page_count):
        self.saveState()
        self.setFont("Helvetica", 8)
        self.setFillColor(colors.HexColor("#64748B"))

        # Header on pages 2 and later
        if self._pageNumber > 1:
            self.drawString(36, 806, "SentinelAI Vigilance System — Dashboard Sidebar Features & Sub-Features Guide")
            self.setStrokeColor(colors.HexColor("#E2E8F0"))
            self.setLineWidth(0.75)
            self.line(36, 798, 559, 798)

        # Footer on all pages
        self.setStrokeColor(colors.HexColor("#E2E8F0"))
        self.setLineWidth(0.75)
        self.line(36, 42, 559, 42)
        
        self.drawString(36, 30, "CONFIDENTIAL & PROPRIETARY — FOR INTERNAL SECURITY GOVERNANCE USE ONLY")
        page_str = f"Page {self._pageNumber} of {page_count}"
        self.drawRightString(559, 30, page_str)
        self.restoreState()


def build_pdf(filename="SentinelAI_Dashboard_Features_Guide.pdf"):
    doc = SimpleDocTemplate(
        filename,
        pagesize=A4,
        leftMargin=36,
        rightMargin=36,
        topMargin=48,
        bottomMargin=54
    )

    styles = getSampleStyleSheet()

    # Custom styles
    title_style = ParagraphStyle(
        'CoverTitle',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=24,
        leading=28,
        textColor=colors.HexColor('#0F172A'),
        spaceAfter=8
    )

    subtitle_style = ParagraphStyle(
        'CoverSubtitle',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=12,
        leading=16,
        textColor=colors.HexColor('#0284C7'),
        spaceAfter=14
    )

    meta_style = ParagraphStyle(
        'CoverMeta',
        parent=styles['Normal'],
        fontName='Helvetica',
        fontSize=9,
        leading=13,
        textColor=colors.HexColor('#475569')
    )

    h1_style = ParagraphStyle(
        'SectionH1',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=14,
        leading=18,
        textColor=colors.HexColor('#0F172A'),
        spaceBefore=14,
        spaceAfter=6,
        keepWithNext=True
    )

    h2_style = ParagraphStyle(
        'SectionH2',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=11,
        leading=15,
        textColor=colors.HexColor('#0284C7'),
        spaceBefore=10,
        spaceAfter=4,
        keepWithNext=True
    )

    body_style = ParagraphStyle(
        'BodyDark',
        parent=styles['Normal'],
        fontName='Helvetica',
        fontSize=9,
        leading=13,
        textColor=colors.HexColor('#334155'),
        spaceAfter=6
    )

    body_bold = ParagraphStyle(
        'BodyDarkBold',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=9,
        leading=13,
        textColor=colors.HexColor('#0F172A')
    )

    bullet_style = ParagraphStyle(
        'BulletItem',
        parent=styles['Normal'],
        fontName='Helvetica',
        fontSize=8.5,
        leading=12.5,
        textColor=colors.HexColor('#334155'),
        leftIndent=12,
        spaceAfter=3
    )

    table_header = ParagraphStyle(
        'TableHeader',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=8.5,
        leading=11,
        textColor=colors.white
    )

    table_cell = ParagraphStyle(
        'TableCell',
        parent=styles['Normal'],
        fontName='Helvetica',
        fontSize=8,
        leading=11,
        textColor=colors.HexColor('#1E293B')
    )

    table_cell_bold = ParagraphStyle(
        'TableCellBold',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=8,
        leading=11,
        textColor=colors.HexColor('#0F172A')
    )

    badge_style = ParagraphStyle(
        'Badge',
        parent=styles['Normal'],
        fontName='Helvetica-Bold',
        fontSize=7.5,
        leading=10,
        textColor=colors.HexColor('#0284C7')
    )

    story = []

    # =========================================================================
    # COVER / HEADER BANNER
    # =========================================================================
    banner_data = [
        [
            Paragraph("SENTINELAI VIGILANCE SYSTEM", ParagraphStyle('BannerPre', fontName='Helvetica-Bold', fontSize=9, textColor=colors.HexColor('#0284C7'), leading=11)),
            Paragraph("ENTERPRISE EDITION · v2.4.1-prod", ParagraphStyle('BannerSub', fontName='Helvetica-Bold', fontSize=8, textColor=colors.HexColor('#64748B'), alignment=2, leading=10))
        ]
    ]
    t_banner = Table(banner_data, colWidths=[300, 223])
    t_banner.setStyle(TableStyle([
        ('VALIGN', (0,0), (-1,-1), 'MIDDLE'),
        ('BOTTOMPADDING', (0,0), (-1,-1), 0),
        ('TOPPADDING', (0,0), (-1,-1), 0),
    ]))
    story.append(t_banner)
    story.append(Spacer(1, 6))
    story.append(HRFlowable(width="100%", thickness=1.5, color=colors.HexColor('#0284C7'), spaceBefore=2, spaceAfter=14))

    story.append(Paragraph("Web Dashboard Sidebar Navigation &amp; Feature Specification", title_style))
    story.append(Paragraph("A Complete Guide to Sidebar Modules, Sub-Features, Role Access, and Functional Architecture", subtitle_style))

    meta_text = """
    <b>Document Version:</b> 2.4.1 &nbsp;|&nbsp; 
    <b>Generated Date:</b> November 2026 &nbsp;|&nbsp; 
    <b>Target Audience:</b> SOC Analysts, Security Engineers, Compliance Officers, Lead Solvers, Administrators
    """
    story.append(Paragraph(meta_text, meta_style))
    story.append(Spacer(1, 10))

    # =========================================================================
    # EXECUTIVE SUMMARY & TAXONOMY TABLE
    # =========================================================================
    story.append(Paragraph("1. Executive Summary &amp; Navigation Taxonomy", h1_style))
    story.append(Paragraph(
        "The SentinelAI Web Dashboard serves as the central command console for autonomous cybersecurity vigilance, "
        "incident response, vulnerability lifecycle remediation, governance risk compliance (GRC), and AI-driven threat intelligence. "
        "The application sidebar is organized into 14 top-level functional modules with dedicated sub-navigation trees, "
        "governed by strict Role-Based Access Control (RBAC).",
        body_style
    ))

    taxonomy_rows = [
        [
            Paragraph("Sidebar Module", table_header),
            Paragraph("Route Path", table_header),
            Paragraph("Sub-Features / Sub-Pages", table_header),
            Paragraph("Authorized Roles", table_header)
        ],
        [
            Paragraph("<b>Dashboard</b>", table_cell_bold),
            Paragraph("/dashboard", table_cell),
            Paragraph("Executive KPIs, Real-time Posture Trend, Severity Radar, Recent Incidents, Quick Actions", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Security Health</b>", table_cell_bold),
            Paragraph("/health", table_cell),
            Paragraph("Posture Health Score, Domain Breakdowns, Trend Analysis, Uplift Recommendations", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Assets</b>", table_cell_bold),
            Paragraph("/assets", table_cell),
            Paragraph("Asset Inventory, Classification, Detail View (/assets/:id), Add Asset Modal, Bulk Export", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Vulnerabilities</b>", table_cell_bold),
            Paragraph("/vulnerabilities", table_cell),
            Paragraph("CVE Registry, CVSS/EPSS Scores, Vulnerability Details, Escalation to Remediation", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Risk Register</b>", table_cell_bold),
            Paragraph("/risk", table_cell),
            Paragraph("5x5 Likelihood/Impact Matrix, Inherent vs Residual Risk, Treatment Plans (Mitigate/Transfer/Accept)", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Policy Management</b>", table_cell_bold),
            Paragraph("/governance", table_cell),
            Paragraph("Security Policies Lifecycle, Versioning, Control Mapping, Framework Alignments", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Compliance</b>", table_cell_bold),
            Paragraph("/compliance", table_cell),
            Paragraph("Framework Health (ISO 27001, SOC 2, NIST, PCI-DSS), Compliance Gaps, Audit Assessments", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Incidents</b>", table_cell_bold),
            Paragraph("/incidents", table_cell),
            Paragraph("<b>Sub-features:</b><br/>• Dashboard (/incidents/dashboard)<br/>• All Incidents (/incidents)<br/>• Create Incident (/incidents/new)<br/>• Incident Details &amp; IoC (/incidents/:id)", table_cell),
            Paragraph("Super Admin, Admin", table_cell)
        ],
        [
            Paragraph("<b>Remediation Engine</b>", table_cell_bold),
            Paragraph("/remediation", table_cell),
            Paragraph("Work Queue, Multi-Source Tasks (Vulns, Risks, Gaps), Lifecycle State Machine, Dual Verification", table_cell),
            Paragraph("Super Admin, Admin, Analyst, Compliance Officer, Issue Solver", table_cell)
        ],
        [
            Paragraph("<b>SOC</b>", table_cell_bold),
            Paragraph("/soc", table_cell),
            Paragraph("Real-Time Threat Monitor, Event Streaming, MITRE ATT&amp;CK Mapping, Alert Containment", table_cell),
            Paragraph("Super Admin, Admin, SOC Analyst", table_cell)
        ],
        [
            Paragraph("<b>AI Copilot</b>", table_cell_bold),
            Paragraph("/ai", table_cell),
            Paragraph("<b>Sub-feature:</b><br/>• Security Assistant (/ai)<br/>NVIDIA NIM 1T reasoning, Live Posture Context, Safety Filter, Session Saving, Transcript Export", table_cell),
            Paragraph("Super Admin, Admin", table_cell)
        ],
        [
            Paragraph("<b>Audit</b>", table_cell_bold),
            Paragraph("/audit", table_cell),
            Paragraph("<b>Sub-feature:</b><br/>• Activity Logs (/audit/logs)<br/>Immutable Platform Audit Trail, Actor Attribution, Resource Diff, Export", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Analytics</b>", table_cell_bold),
            Paragraph("/analytics", table_cell),
            Paragraph("Enterprise Posture Trends, MTTD/MTTR Trends, Vulnerability Discovery vs Closure Rate", table_cell),
            Paragraph("Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Reports</b>", table_cell_bold),
            Paragraph("/reports", table_cell),
            Paragraph("Executive Briefings, Compliance Audit Packages, Vulnerability Summaries, Export Engines", table_cell),
            Paragraph("Super Admin, Admin, Executive", table_cell)
        ],
        [
            Paragraph("<b>Users &amp; Roles</b>", table_cell_bold),
            Paragraph("/admin/users", table_cell),
            Paragraph("User Account Management, RBAC Assignment (9 Roles), MFA Status, Account Activation", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
        [
            Paragraph("<b>Settings</b>", table_cell_bold),
            Paragraph("/admin/settings", table_cell),
            Paragraph("Integration Credentials (urlscan.io, NVIDIA NIM, FCM, Expo), Session Policies, General Config", table_cell),
            Paragraph("Admin, Super Admin", table_cell)
        ],
    ]

    t_tax = Table(taxonomy_rows, colWidths=[90, 80, 243, 110])
    t_tax.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (-1,0), colors.HexColor('#0F172A')),
        ('ALIGN', (0,0), (-1,-1), 'LEFT'),
        ('VALIGN', (0,0), (-1,-1), 'TOP'),
        ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor('#CBD5E1')),
        ('TOPPADDING', (0,0), (-1,-1), 4),
        ('BOTTOMPADDING', (0,0), (-1,-1), 4),
        ('ROWBACKGROUNDS', (0,1), (-1,-1), [colors.white, colors.HexColor('#F8FAFC')]),
    ]))
    story.append(t_tax)
    story.append(Spacer(1, 14))
    story.append(PageBreak())

    # =========================================================================
    # MODULE DETAILS
    # =========================================================================
    story.append(Paragraph("2. Detailed Breakdown of Dashboard Sidebar Features &amp; Sub-Features", h1_style))
    story.append(Paragraph("This section provides an exhaustive technical and operational description of each sidebar module and child view.", body_style))
    story.append(Spacer(1, 6))

    # --- 1. Dashboard ---
    story.append(Paragraph("2.1 Dashboard (/dashboard)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> The primary landing view providing an aggregated, real-time command center overview of the enterprise's entire security landscape.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Primary KPI Metric Tiles:</b> Displays high-impact operational counters including overall Security Posture Score (0–100), Active Monitored Assets, Critical Vulnerabilities requiring immediate patch, Open Incidents, Compliance Health score, and Mean Time to Resolve (MTTR).", bullet_style))
    story.append(Paragraph("• <b>Security Posture Trend Graph:</b> Interactive multi-point time series tracking posture score improvements and degradations across weekly and monthly horizons.", bullet_style))
    story.append(Paragraph("• <b>Threat Severity Radar:</b> Multi-axis visual distribution mapping vulnerabilities and active threats across Critical, High, Medium, and Low severity classifications.", bullet_style))
    story.append(Paragraph("• <b>Live Incident Feed:</b> Chronological list of the most recent security events with active triage badges (Open, In Progress, Resolved).", bullet_style))
    story.append(Paragraph("• <b>Quick Actions Bar:</b> One-click triggers to create new incidents, register an asset, launch an on-demand URL investigation, or compile executive reports.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 2. Security Health ---
    story.append(Paragraph("2.2 Security Health (/health)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Dedicated cyber health index assessing multi-domain defense efficacy and organizational posture maturity.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Holistic Health Scorecard:</b> Algorithmically computed index synthesizing asset exposure, unmitigated CVEs, open compliance gaps, and incident frequency.", bullet_style))
    story.append(Paragraph("• <b>Domain Breakdown:</b> Granular health scores across six pillars: Endpoint Security, Cloud Infrastructure, Identity &amp; Access (IAM), Data Protection, Application Security, and Regulatory Compliance.", bullet_style))
    story.append(Paragraph("• <b>Automated Uplift Recommendations:</b> AI-generated prioritized action items identifying high-leverage fixes that provide the greatest posture score uplift.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 3. Assets ---
    story.append(Paragraph("2.3 Assets (/assets)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Enterprise IT, cloud, and operational technology (OT) asset inventory management with exposure tracking.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Categorized Inventory Table:</b> High-density data table supporting servers, databases, cloud workloads (AWS/GCP/Azure), endpoints, and networking appliances.", bullet_style))
    story.append(Paragraph("• <b>Criticality Tiering:</b> Categorization across Tier 1 (Mission-Critical) down to Tier 4 (Non-Production/Low Impact).", bullet_style))
    story.append(Paragraph("• <b>Asset Details View (/assets/:id):</b> Deep-dive inspect view displaying hardware specifications, operating system, IP/MAC addresses, assigned asset custodians, linked CVEs, and active incident associations.", bullet_style))
    story.append(Paragraph("• <b>Lifecycle Actions:</b> Provision new asset modal, manual vulnerability re-scan triggers, metadata editing, and CSV export.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 4. Vulnerabilities ---
    story.append(Paragraph("2.4 Vulnerabilities (/vulnerabilities)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Comprehensive Common Vulnerabilities and Exposures (CVE) management and prioritization suite.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>CVE Vulnerability Registry:</b> Searchable catalog of detected CVEs with NIST CVSS v3.1 base score, exploitability metrics, and EPSS likelihood calculations.", bullet_style))
    story.append(Paragraph("• <b>Severity Filtering:</b> Instant filtering across Critical (9.0–10.0), High (7.0–8.9), Medium (4.0–6.9), and Low (0.1–3.9).", bullet_style))
    story.append(Paragraph("• <b>Vulnerability Detail Page (/vulnerabilities/:id):</b> Full CVE synopsis, affected software versions, associated platform assets, official mitigation guidance, and patch links.", bullet_style))
    story.append(Paragraph("• <b>Remediation Task Escalation:</b> One-click transition that converts a vulnerability into a tracked Remediation Task in the Remediation Engine with auto-populated context.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 5. Risk Register ---
    story.append(Paragraph("2.5 Risk Register (/risk)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Enterprise Governance, Risk, and Compliance (GRC) risk register evaluating threat probabilities against business impact.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>5x5 Risk Heatmap:</b> Interactive matrix charting Likelihood (1–5) versus Impact (1–5) to identify catastrophic, elevated, and acceptable organizational risks.", bullet_style))
    story.append(Paragraph("• <b>Inherent vs. Residual Risk Scoring:</b> Calculates risk mitigation efficacy before and after applying compensating security controls.", bullet_style))
    story.append(Paragraph("• <b>Treatment Workflows:</b> Assigns formal risk treatment decisions: Mitigate (via remediation), Transfer (cyber insurance), Accept (executive signoff), or Avoid (decommissioning).", bullet_style))
    story.append(Paragraph("• <b>Review Cadence Tracking:</b> Scheduled audit review dates with automated email and push notifications to risk owners.", bullet_style))
    story.append(Spacer(1, 10))

    story.append(PageBreak())

    # --- 6. Policy Management ---
    story.append(Paragraph("2.6 Policy Management (/governance)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Corporate security governance, policy authoring, version control, and mandatory employee acknowledgment hub.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Policy Lifecycle State Machine:</b> Tracks policies through formal states: Draft &rarr; Under Review &rarr; Approved &rarr; Published &rarr; Archived.", bullet_style))
    story.append(Paragraph("• <b>Control &amp; Framework Linkage:</b> Explicitly links security policies to governing regulatory controls (e.g. Access Control Policy &rarr; ISO 27001 A.9.1).", bullet_style))
    story.append(Paragraph("• <b>Versioning &amp; Change Log:</b> Full revision history recording author, date of revision, and summarized delta.", bullet_style))
    story.append(Paragraph("• <b>Staff Acknowledgment Auditing:</b> Compliance tracking showing percent of employees who have digitally signed and accepted the published policy.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 7. Compliance ---
    story.append(Paragraph("2.7 Compliance (/compliance)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Unified multi-standard compliance posture monitoring and internal/external audit readiness management.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Supported Standard Frameworks:</b> Pre-built mapping for ISO/IEC 27001:2022, SOC 2 Type II, NIST Cybersecurity Framework (CSF) 2.0, PCI-DSS v4.0, GDPR, and HIPAA Security Rule.", bullet_style))
    story.append(Paragraph("• <b>Control Compliance Status:</b> Real-time classification of controls as Compliant, Partially Compliant, Non-Compliant, or Not Applicable with evidence attachments.", bullet_style))
    story.append(Paragraph("• <b>Compliance Gaps Tracking (/compliance/gaps):</b> Identifies non-conformances, missing technical controls, and operational process deficiencies with due date tracking.", bullet_style))
    story.append(Paragraph("• <b>Audit Assessments (/compliance/assessments):</b> Formal internal audit campaigns that generate standardized audit packages for third-party auditors.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 8. Incidents (with Sub-Features) ---
    story.append(Paragraph("2.8 Incidents (with 4 Sub-Features)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> End-to-end security incident triage, investigation, evidence gathering, and resolution workflow engine.",
        body_style
    ))
    story.append(Paragraph("<b>Sub-Feature Breakdown:</b>", body_bold))
    story.append(Paragraph("• <b>Sub-Feature 8.1: Incident Dashboard (/incidents/dashboard):</b><br/>"
                           "– <i>Operational KPI Strip:</i> Real-time counters for Total Incidents, Open, In Progress, Resolved, Critical, and Average MTTR (dynamically formatted into hours/minutes without box overflow).<br/>"
                           "– <i>Severity Breakdown Chart:</i> Visual distribution bar chart computing critical/high/medium/low percentages.<br/>"
                           "– <i>Status Summary Cards:</i> Color-coded count badges for immediate triage awareness.<br/>"
                           "– <i>Incidents Table:</i> High-performance paginated table with multi-field search, status filtering tabs, and CSV export.", bullet_style))
    story.append(Paragraph("• <b>Sub-Feature 8.2: All Incidents (/incidents):</b><br/>"
                           "– <i>Master Work Queue:</i> Filterable by triage status (All, Open, Assigned, In Progress, Resolved, Closed).<br/>"
                           "– <i>Multi-Field Search Engine:</i> Supports search by incident ID (e.g. INC-2026-0001), title, category, reporter, and tags.<br/>"
                           "– <i>Bulk Operations:</i> Batch CSV export and bulk deletion dialog with administrative authorization safeguards.", bullet_style))
    story.append(Paragraph("• <b>Sub-Feature 8.3: Create Incident (/incidents/new):</b><br/>"
                           "– <i>Standardized Intake Form:</i> Captures title, detailed description, severity tier, category (Malware, Phishing, Unauthorized Access, Data Exfiltration), and affected assets.<br/>"
                           "– <i>Threat Intelligence Input:</i> Ingests Indicators of Compromise (IoCs) including IP addresses, suspicious domains, file hashes, and MITRE ATT&amp;CK tactics.", bullet_style))
    story.append(Paragraph("• <b>Sub-Feature 8.4: Incident Details &amp; IoC Investigation (/incidents/:id):</b><br/>"
                           "– <i>State Machine Management:</i> Governed transition workflow from Open &rarr; Assigned &rarr; In Progress &rarr; Resolved &rarr; Closed.<br/>"
                           "– <i>Interactive Timeline Audit Trail:</i> Chronological log of every status transition, assignment change, note addition, and investigation action.<br/>"
                           "– <i>urlscan.io Threat Intelligence Engine:</i> Automated external scanner integration analyzing suspicious URLs, retrieving screenshots, DOM structure, and threat verdicts (Malicious, Suspicious, Unknown, Safe) with strict anti-false-clean safeguards.<br/>"
                           "– <i>Analyst Collaboration Notes:</i> Real-time internal and public comment threads with push notifications.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 9. Remediation Engine ---
    story.append(Paragraph("2.9 Remediation Engine (/remediation &amp; /remediation/tasks)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Closed-loop technical remediation management system coordinating fixes between security analysts and technical Issue Solvers.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Multi-Source Ingestion:</b> Automatically accepts remediation tasks originated from Vulnerabilities (CVE patching), Risk Register items (risk mitigation), or Compliance Gaps (control implementation).", bullet_style))
    story.append(Paragraph("• <b>Dedicated Issue Solver Work Queue (/remediation/tasks/assigned):</b> Scoped view providing each assigned Issue Solver with clear technical guidance, priority, and deadlines.", bullet_style))
    story.append(Paragraph("• <b>Lifecycle State Machine:</b> Strict 5-stage progression: <code>ASSIGNED</code> &rarr; <code>IN_PROGRESS</code> &rarr; <code>RESOLVED</code> &rarr; <code>VERIFIED</code> &rarr; <code>CLOSED</code>.", bullet_style))
    story.append(Paragraph("• <b>Dual-Party Verification Workflow:</b> Solvers submit detailed resolution summaries; authorized security analysts/administrators perform verification reviews before final audit closure.", bullet_style))
    story.append(Paragraph("• <b>Closed-Loop Synchronization:</b> Resolving and closing a task automatically updates the status of the underlying CVE or compliance gap, preventing configuration drift.", bullet_style))
    story.append(Spacer(1, 10))

    story.append(PageBreak())

    # --- 10. SOC ---
    story.append(Paragraph("2.10 SOC (Security Operations Center) (/soc)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> 24/7 Security Operations Center monitoring console for real-time telemetry, threat detection, and telemetry correlation.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Real-Time Event Stream (/soc/realtime):</b> Continuous ingestion feed of security events, syslog feeds, endpoint detection alerts, and network anomalies.", bullet_style))
    story.append(Paragraph("• <b>MITRE ATT&amp;CK Matrix Correlation:</b> Automated tagging of incoming alerts with adversary tactics and techniques (e.g. Initial Access T1566, Execution T1059, Exfiltration T1048).", bullet_style))
    story.append(Paragraph("• <b>SLA &amp; Response Metrics:</b> Real-time monitoring of Mean Time to Acknowledge (MTTA), containment velocity, and SOC shift handover notes.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 11. AI Copilot (with Sub-Features) ---
    story.append(Paragraph("2.11 AI Copilot (with Sub-Feature)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Generative AI cybersecurity intelligence assistant powered by NVIDIA NIM microservices with platform posture grounding.",
        body_style
    ))
    story.append(Paragraph("<b>Sub-Feature Breakdown:</b>", body_bold))
    story.append(Paragraph("• <b>Sub-Feature 11.1: Security Assistant (/ai):</b><br/>"
                           "– <i>NVIDIA NIM Integration:</i> High-performance inference engine running specialized security reasoning models (Mistral Large 1T / Llama Vision).<br/>"
                           "– <i>Live Security Posture Grounding:</i> Outgoing prompts are augmented with live platform facts (exact count of open incidents, critical CVEs, and compliance score), enabling precise answers to queries like <i>'How many open issues are there?'</i>.<br/>"
                           "– <i>Safety Filter &amp; Automatic Retry:</i> Intelligent content safety filtering with automatic clean-context retry on HTTP 422 errors and fallback mechanisms.<br/>"
                           "– <i>Quick Security Prompts:</i> Pre-configured one-click templates: Threat Analysis, Security Posture Assessment, Critical CVE Prioritization, Compliance Status, Risk Report, and 30-Day Remediation Plan.<br/>"
                           "– <i>Session Management &amp; Bookmarks:</i> Persistent MongoDB chat history with bookmarking, offline session recovery, and Markdown transcript export.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 12. Audit (with Sub-Features) ---
    story.append(Paragraph("2.12 Audit (with Sub-Feature)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Immutable, compliance-grade audit logging capturing all security-relevant platform actions.",
        body_style
    ))
    story.append(Paragraph("<b>Sub-Feature Breakdown:</b>", body_bold))
    story.append(Paragraph("• <b>Sub-Feature 12.1: Activity Logs (/audit/logs):</b><br/>"
                           "– <i>Comprehensive Event Logging:</i> Automatically logs user authentication, permission escalations, incident updates, asset changes, policy releases, and administrative mutations.<br/>"
                           "– <i>Forensic Attribution Metadata:</i> Records exact actor ID, user email, client IP address, action type, entity ID, and timestamp.<br/>"
                           "– <i>Export &amp; Filtering:</i> Date range selector, actor search, action filter, and regulatory audit export for SOC 2 and ISO 27001 auditor verification.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 13. Analytics ---
    story.append(Paragraph("2.13 Analytics (/analytics)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Deep historical cybersecurity intelligence, risk burndown velocity, and team operational performance analytics.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Operational Velocity:</b> Historical mean time to detect (MTTD) and mean time to resolve (MTTR) performance trends over 30/60/90 days.", bullet_style))
    story.append(Paragraph("• <b>Vulnerability Burndown Rate:</b> Tracks newly discovered vulnerabilities versus closed remediation tasks.", bullet_style))
    story.append(Paragraph("• <b>SLA Breach Forecasting:</b> Predictive analytics alerting administrators to open incidents or remediation tasks approaching SLA deadlines.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 14. Reports ---
    story.append(Paragraph("2.14 Reports (/reports)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Enterprise reporting engine generating board-ready executive summaries and technical compliance audit packs.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Executive Security Summary:</b> High-level cybersecurity briefings designed for CISOs, Board of Directors, and executives.", bullet_style))
    story.append(Paragraph("• <b>Regulatory Audit Packages:</b> Automated generation of formal evidence packages for ISO 27001, SOC 2, and HIPAA audits.", bullet_style))
    story.append(Paragraph("• <b>Multi-Format Export:</b> Support for PDF report generation, CSV data extracts, and Markdown executive summaries.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 15. Users & Roles ---
    story.append(Paragraph("2.15 Users &amp; Roles (/admin/users)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> Centralized user provisioning, Role-Based Access Control (RBAC), and multi-factor authentication (MFA) administration.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>Comprehensive Role Hierarchy:</b> Manages 9 standardized system roles: Super Admin, Admin, Security Analyst, Compliance Officer, Executive, SOC Analyst, Issue Solver, Employee, and Read-Only.", bullet_style))
    story.append(Paragraph("• <b>User Lifecycle Actions:</b> Account provisioning, role modification, status toggling (Active, Inactive, Suspended), password resets, and soft deletion.", bullet_style))
    story.append(Paragraph("• <b>Security &amp; MFA Management:</b> Enforces Multi-Factor Authentication (TOTP / Google Authenticator) and tracks failed login attempts with automatic account locking.", bullet_style))
    story.append(Spacer(1, 8))

    # --- 16. Settings ---
    story.append(Paragraph("2.16 Settings (/admin/settings)", h2_style))
    story.append(Paragraph(
        "<b>Overview:</b> System-wide configuration center for third-party integrations, secret management, and alerting rules.",
        body_style
    ))
    story.append(Paragraph("<b>Key Features &amp; Components:</b>", body_bold))
    story.append(Paragraph("• <b>External API Management:</b> Secure credential management for urlscan.io, NVIDIA NIM, Firebase Cloud Messaging (FCM), and Expo Push Notification Gateway.", bullet_style))
    story.append(Paragraph("• <b>Notification &amp; Alert Routing:</b> Configuration of email, push notifications, and webhook endpoints for critical severity triggers.", bullet_style))
    story.append(Paragraph("• <b>Security Policy Controls:</b> Configurable session timeouts, password complexity rules, and CORS whitelisting.", bullet_style))
    story.append(Spacer(1, 14))

    story.append(PageBreak())

    # =========================================================================
    # ROLE-BASED ACCESS CONTROL (RBAC) MATRIX
    # =========================================================================
    story.append(Paragraph("3. Role-Based Access Control (RBAC) Matrix", h1_style))
    story.append(Paragraph(
        "The SentinelAI platform enforces granular access control across all 14 sidebar modules and sub-features. "
        "The matrix below details permissions across the core enterprise roles:",
        body_style
    ))

    rbac_headers = [
        Paragraph("Sidebar Module / Sub-Feature", table_header),
        Paragraph("Super Admin", table_header),
        Paragraph("Admin", table_header),
        Paragraph("Sec Analyst", table_header),
        Paragraph("Compliance", table_header),
        Paragraph("SOC Analyst", table_header),
        Paragraph("Issue Solver", table_header),
    ]

    rbac_rows = [
        rbac_headers,
        [Paragraph("Dashboard", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Security Health", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Assets Inventory", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Vulnerabilities", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Manage", table_cell), Paragraph("View", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Risk Register", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Manage", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Policy Governance", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Compliance &amp; Gaps", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Incidents: Dashboard", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Incidents: All &amp; Details", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Manage", table_cell), Paragraph("—", table_cell), Paragraph("Manage", table_cell), Paragraph("Assigned", table_cell)],
        [Paragraph("Incidents: Create New", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Create", table_cell), Paragraph("Create", table_cell), Paragraph("Create", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Remediation Engine", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Create/Verify", table_cell), Paragraph("Create/Verify", table_cell), Paragraph("—", table_cell), Paragraph("Execute/Resolve", table_cell)],
        [Paragraph("SOC Monitor &amp; Stream", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell)],
        [Paragraph("AI Security Assistant", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Audit Logs", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Analytics &amp; Trends", table_cell_bold), Paragraph("Full", table_cell), Paragraph("View", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Executive Reports", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("Generate", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("Users &amp; Roles Admin", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full*", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
        [Paragraph("System Settings", table_cell_bold), Paragraph("Full", table_cell), Paragraph("Full", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell), Paragraph("—", table_cell)],
    ]

    t_rbac = Table(rbac_rows, colWidths=[153, 60, 60, 65, 65, 60, 60])
    t_rbac.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (-1,0), colors.HexColor('#0F172A')),
        ('ALIGN', (0,0), (-1,-1), 'CENTER'),
        ('ALIGN', (0,0), (0,-1), 'LEFT'),
        ('VALIGN', (0,0), (-1,-1), 'MIDDLE'),
        ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor('#CBD5E1')),
        ('TOPPADDING', (0,0), (-1,-1), 4),
        ('BOTTOMPADDING', (0,0), (-1,-1), 4),
        ('ROWBACKGROUNDS', (0,1), (-1,-1), [colors.white, colors.HexColor('#F8FAFC')]),
    ]))
    story.append(t_rbac)
    story.append(Spacer(1, 10))
    story.append(Paragraph("<i>* Note: Super Admin retains exclusive rights over creating Super Admin accounts, deleting users, and sensitive system reset actions.</i>", ParagraphStyle('Note', fontName='Helvetica-Oblique', fontSize=8, textColor=colors.HexColor('#64748B'))))

    doc.build(story, canvasmaker=NumberedCanvas)
    print(f"Successfully generated PDF: {filename}")

if __name__ == "__main__":
    out_file = sys.argv[1] if len(sys.argv) > 1 else "SentinelAI_Dashboard_Features_Guide.pdf"
    build_pdf(out_file)
