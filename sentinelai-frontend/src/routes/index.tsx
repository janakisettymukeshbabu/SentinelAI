import { lazy, Suspense } from 'react';
import { createBrowserRouter, Navigate, Outlet, RouterProvider } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { AdminLayout } from '@/components/layout/AdminLayout';
import { Skeleton } from '@/components/shared/LoadingSkeleton';
import { ScrollManager } from '@/components/shared/ScrollManager';

// Auth Pages (eager loaded)
import LoginPage from '@/pages/auth/LoginPage';
import MfaPage from '@/pages/auth/MfaPage';
import MfaEnrollmentPage from '@/pages/auth/MfaEnrollmentPage';
import ForgotPasswordPage from '@/pages/auth/ForgotPasswordPage';

// Error Pages (eager loaded)
import NotFoundPage from '@/pages/errors/NotFoundPage';
import ForbiddenPage from '@/pages/errors/ForbiddenPage';
import ServerErrorPage from '@/pages/errors/ServerErrorPage';

// Lazy load all app pages
const DashboardPage = lazy(() => import('@/pages/dashboard/DashboardPage'));
const IncidentDashboardPage = lazy(() => import('@/pages/incident/IncidentDashboardPage'));
const IncidentListPage = lazy(() => import('@/pages/incident/IncidentListPage'));
const CreateIncidentPage = lazy(() => import('@/pages/incident/CreateIncidentPage'));
const IncidentDetailsPage = lazy(() => import('@/pages/incident/IncidentDetailsPage'));
const VulnerabilityDashboardPage = lazy(() => import('@/pages/vulnerability/VulnerabilityDashboardPage'));
const VulnerabilityDetailsPage = lazy(() => import('@/pages/vulnerability/VulnerabilityDetailsPage'));
const ComplianceDashboardPage = lazy(() => import('@/pages/compliance/ComplianceDashboardPage'));
const ComplianceAssessmentPage = lazy(() => import('@/pages/compliance/ComplianceAssessmentPage'));
const ComplianceGapsPage = lazy(() => import('@/pages/compliance/ComplianceGapsPage'));
const RiskRegisterPage = lazy(() => import('@/pages/risk/RiskRegisterPage'));
const AssetInventoryPage = lazy(() => import('@/pages/asset/AssetInventoryPage'));
const AssetDetailsPage = lazy(() => import('@/pages/asset/AssetDetailsPage'));
const SOCDashboardPage = lazy(() => import('@/pages/soc/SOCDashboardPage'));
const SOCRealTimeMonitorPage = lazy(() => import('@/pages/soc/SOCRealTimeMonitorPage'));
const AIAssistantPage = lazy(() => import('@/pages/ai/AIAssistantPage'));
const SecurityHealthPage = lazy(() => import('@/pages/health/SecurityHealthPage'));
const AuditLogsPage = lazy(() => import('@/pages/audit/AuditLogsPage'));
const ExecutiveReportsPage = lazy(() => import('@/pages/reports/ExecutiveReportsPage'));
const PolicyManagementPage = lazy(() => import('@/pages/governance/PolicyManagementPage'));
const AdminDashboardPage = lazy(() => import('@/pages/administration/AdminDashboardPage'));
const UserManagementPage = lazy(() => import('@/pages/administration/UserManagementPage'));
const SettingsPage = lazy(() => import('@/pages/administration/SettingsPage'));
const ProfilePage = lazy(() => import('@/pages/administration/ProfilePage'));
const NotificationsPage = lazy(() => import('@/pages/administration/NotificationsPage'));
const RemediationTasksPage = lazy(() => import('@/pages/remediation/RemediationTasksPage'));

// Placeholder component for pages not yet fully built
function PlaceholderPage({ title }: { title: string }) {
  return (
    <div className="p-6 flex flex-col items-center justify-center min-h-[400px] text-center">
      <div className="w-20 h-20 rounded-2xl bg-surface-container-highest flex items-center justify-center mb-6">
        <span className="text-4xl">🚧</span>
      </div>
      <h1 className="text-2xl font-bold text-on-surface mb-2">{title}</h1>
      <p className="text-on-surface-variant max-w-sm">This page is under active development and will be available soon.</p>
    </div>
  );
}

function PageLoader() {
  return (
    <div className="p-6 space-y-4">
      <Skeleton className="h-10 w-64" />
      <div className="grid grid-cols-3 xl:grid-cols-6 gap-4">
        {Array.from({ length: 6 }).map((_, i) => (
          <Skeleton key={i} className="h-28 rounded-xl" />
        ))}
      </div>
      <div className="grid grid-cols-3 gap-4">
        <Skeleton className="h-64 rounded-xl col-span-2" />
        <Skeleton className="h-64 rounded-xl" />
      </div>
      <Skeleton className="h-80 rounded-xl" />
    </div>
  );
}

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen bg-background flex items-center justify-center">
        <div className="flex flex-col items-center gap-4">
          <div className="w-12 h-12 rounded-xl bg-primary-container flex items-center justify-center animate-pulse">
            <span className="text-white font-bold">S</span>
          </div>
          <p className="text-on-surface-variant text-sm">Loading SentinelAI...</p>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}

function withSuspense(Component: React.ComponentType) {
  return (
    <Suspense fallback={<PageLoader />}>
      <Component />
    </Suspense>
  );
}

function RootLayout() {
  return (
    <>
      <ScrollManager />
      <Outlet />
    </>
  );
}

const router = createBrowserRouter([
  {
    element: <RootLayout />,
    children: [
      // Auth routes (no layout)
  { path: '/login', element: <LoginPage /> },
  { path: '/auth/mfa', element: <MfaPage /> },
  { path: '/auth/enroll-mfa', element: <MfaEnrollmentPage /> },
  { path: '/auth/forgot-password', element: <ForgotPasswordPage /> },
  { path: '/auth/reset-password', element: <PlaceholderPage title="Reset Password" /> },
  { path: '/auth/account-locked', element: <PlaceholderPage title="Account Locked" /> },
  { path: '/auth/session-expired', element: <PlaceholderPage title="Session Expired" /> },

  // Error pages
  { path: '/403', element: <ForbiddenPage /> },
  { path: '/404', element: <NotFoundPage /> },
  { path: '/500', element: <ServerErrorPage /> },

  // Protected app routes (with AdminLayout)
  {
    path: '/',
    element: (
      <ProtectedRoute>
        <AdminLayout />
      </ProtectedRoute>
    ),
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },

      // Dashboard
      { path: 'dashboard', element: withSuspense(DashboardPage) },
      { path: 'profile', element: withSuspense(ProfilePage) },
      { path: 'dashboard/executive', element: withSuspense(() => <PlaceholderPage title="Executive Business Intelligence" />) },
      { path: 'dashboard/analytics', element: withSuspense(() => <PlaceholderPage title="Enterprise Analytics" />) },

      // Incidents
      { path: 'incidents', element: withSuspense(IncidentListPage) },
      { path: 'incidents/dashboard', element: withSuspense(IncidentDashboardPage) },
      { path: 'incidents/analytics', element: withSuspense(() => <PlaceholderPage title="Incident Analytics" />) },
      { path: 'incidents/new', element: withSuspense(CreateIncidentPage) },
      { path: 'incidents/:id', element: withSuspense(IncidentDetailsPage) },
      { path: 'incidents/:id/assignment', element: withSuspense(() => <PlaceholderPage title="Incident Assignment" />) },

      // Remediation Tasks
      { path: 'remediation', element: withSuspense(RemediationTasksPage) },
      { path: 'remediation/tasks', element: withSuspense(RemediationTasksPage) },

      // Vulnerabilities
      { path: 'vulnerabilities', element: withSuspense(VulnerabilityDashboardPage) },
      { path: 'vulnerabilities/inventory', element: withSuspense(VulnerabilityDashboardPage) },
      { path: 'vulnerabilities/cvss', element: withSuspense(() => <PlaceholderPage title="CVSS Enterprise Risk Analysis" />) },
      { path: 'vulnerabilities/ai-prioritization', element: withSuspense(() => <PlaceholderPage title="AI Vulnerability Prioritization" />) },
      { path: 'vulnerabilities/analytics', element: withSuspense(() => <PlaceholderPage title="Vulnerability Analytics" />) },
      { path: 'vulnerabilities/:id', element: withSuspense(VulnerabilityDetailsPage) },

      // Compliance
      { path: 'compliance', element: withSuspense(ComplianceDashboardPage) },
      { path: 'compliance/frameworks', element: withSuspense(() => <PlaceholderPage title="Compliance Framework Management" />) },
      { path: 'compliance/assessment', element: withSuspense(ComplianceAssessmentPage) },
      { path: 'compliance/gap-analysis', element: withSuspense(ComplianceGapsPage) },
      { path: 'compliance/evidence', element: withSuspense(() => <PlaceholderPage title="Evidence Repository" />) },
      { path: 'compliance/evidence/management', element: withSuspense(() => <PlaceholderPage title="Audit Evidence Management" />) },
      { path: 'compliance/analytics', element: withSuspense(() => <PlaceholderPage title="Compliance Analytics" />) },

      // Risk
      { path: 'risk', element: withSuspense(RiskRegisterPage) },
      { path: 'risk/matrix', element: withSuspense(() => <PlaceholderPage title="Enterprise Risk Matrix & Heat Map" />) },
      { path: 'risk/assessment', element: withSuspense(() => <PlaceholderPage title="AI Risk Assessment Engine" />) },
      { path: 'risk/prediction', element: withSuspense(() => <PlaceholderPage title="AI Risk Prediction Engine" />) },
      { path: 'risk/treatment', element: withSuspense(() => <PlaceholderPage title="Risk Treatment & Mitigation" />) },
      { path: 'risk/executive', element: withSuspense(() => <PlaceholderPage title="Executive Risk Analytics" />) },

      // Assets
      { path: 'assets', element: withSuspense(AssetInventoryPage) },
      { path: 'assets/discovery', element: withSuspense(() => <PlaceholderPage title="Automated Asset Discovery" />) },
      { path: 'assets/cmdb', element: withSuspense(() => <PlaceholderPage title="CMDB Asset Relationships" />) },
      { path: 'assets/risk-mapping', element: withSuspense(() => <PlaceholderPage title="Enterprise Asset Risk Mapping" />) },
      { path: 'assets/:id', element: withSuspense(AssetDetailsPage) },

      // Security Health
      { path: 'health', element: withSuspense(SecurityHealthPage) },
      { path: 'health/benchmarking', element: withSuspense(() => <PlaceholderPage title="Security Health Benchmarking" />) },
      { path: 'health/maturity', element: withSuspense(() => <PlaceholderPage title="Security Maturity Assessment" />) },

      // SOC
      { path: 'soc', element: withSuspense(SOCDashboardPage) },
      { path: 'soc/real-time', element: withSuspense(SOCRealTimeMonitorPage) },
      { path: 'soc/threat-hunting', element: withSuspense(() => <PlaceholderPage title="Threat Hunting Workspace" />) },
      { path: 'soc/event-investigation', element: withSuspense(() => <PlaceholderPage title="Security Event Investigation" />) },

      // AI
      { path: 'ai', element: withSuspense(AIAssistantPage) },
      { path: 'ai/recommendations', element: withSuspense(() => <PlaceholderPage title="AI Security Recommendations" />) },
      { path: 'ai/compliance-engine', element: withSuspense(() => <PlaceholderPage title="AI Compliance Engine" />) },
      { path: 'ai/recommendation-analytics', element: withSuspense(() => <PlaceholderPage title="Recommendation Analytics" />) },
      { path: 'ai/security-improvement', element: withSuspense(() => <PlaceholderPage title="Security Improvement Roadmap" />) },
      { path: 'ai/knowledge-base', element: withSuspense(() => <PlaceholderPage title="Security Knowledge Base" />) },
      { path: 'ai/history', element: withSuspense(() => <PlaceholderPage title="AI Conversation History" />) },

      // Audit
      { path: 'audit', element: withSuspense(() => <PlaceholderPage title="Enterprise Audit Management" />) },
      { path: 'audit/logs', element: withSuspense(AuditLogsPage) },
      { path: 'audit/evidence', element: withSuspense(() => <PlaceholderPage title="Digital Forensics" />) },

      // Reports
      { path: 'reports', element: withSuspense(ExecutiveReportsPage) },
      { path: 'reports/security-posture', element: withSuspense(() => <PlaceholderPage title="Security Posture Analysis" />) },
      { path: 'reports/business-impact', element: withSuspense(() => <PlaceholderPage title="Business Impact Analysis" />) },

      // Governance
      { path: 'governance', element: withSuspense(PolicyManagementPage) },
      { path: 'governance/patch-management', element: withSuspense(() => <PlaceholderPage title="Patch Management Center" />) },
      { path: 'governance/access-review', element: withSuspense(() => <PlaceholderPage title="Governance & Access Review" />) },

      // Analytics
      { path: 'analytics', element: withSuspense(() => <PlaceholderPage title="Enterprise Analytics & Insights" />) },

      // Administration
      { path: 'admin', element: withSuspense(AdminDashboardPage) },
      { path: 'admin/users', element: withSuspense(UserManagementPage) },
      { path: 'admin/settings', element: withSuspense(SettingsPage) },
      { path: 'admin/integrations', element: withSuspense(() => <PlaceholderPage title="System Configuration & Integrations" />) },
      { path: 'admin/notifications', element: withSuspense(NotificationsPage) },

      // Status
      { path: 'status', element: withSuspense(() => <PlaceholderPage title="Security System Status" />) },
    ],
  },

      // Catch-all
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]);

export function AppRouter() {
  return <RouterProvider router={router} />;
}
