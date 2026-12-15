import { useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Sidebar } from './Sidebar';
import { TopNavbar } from './TopNavbar';
import { cn } from '@/lib/utils';

const pageTitles: Record<string, { title: string; breadcrumbs: { label: string; href?: string }[] }> = {
  '/dashboard': { title: 'Security Dashboard', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Dashboard' }] },
  '/incidents': { title: 'All Incidents', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Incidents' }] },
  '/incidents/dashboard': { title: 'Incident Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Incidents', href: '/incidents' }, { label: 'Dashboard' }] },
  '/incidents/analytics': { title: 'Incident Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Incidents', href: '/incidents' }, { label: 'Analytics' }] },
  '/incidents/new': { title: 'Create Incident', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Incidents', href: '/incidents' }, { label: 'New Incident' }] },
  '/remediation': { title: 'Remediation Engine', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Remediation Tasks' }] },
  '/remediation/tasks': { title: 'Remediation Tasks', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Remediation', href: '/remediation' }, { label: 'Tasks' }] },
  '/vulnerabilities': { title: 'Vulnerability Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Vulnerabilities' }] },
  '/vulnerabilities/inventory': { title: 'Vulnerability Inventory', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Vulnerabilities', href: '/vulnerabilities' }, { label: 'Inventory' }] },
  '/vulnerabilities/cvss': { title: 'CVSS Risk Analysis', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Vulnerabilities', href: '/vulnerabilities' }, { label: 'CVSS Analysis' }] },
  '/vulnerabilities/ai-prioritization': { title: 'AI Prioritization Engine', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Vulnerabilities', href: '/vulnerabilities' }, { label: 'AI Prioritization' }] },
  '/vulnerabilities/analytics': { title: 'Vulnerability Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Vulnerabilities', href: '/vulnerabilities' }, { label: 'Analytics' }] },
  '/compliance': { title: 'Compliance Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Compliance' }] },
  '/compliance/frameworks': { title: 'Framework Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Compliance', href: '/compliance' }, { label: 'Frameworks' }] },
  '/compliance/gap-analysis': { title: 'Gap Analysis & Remediation', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Compliance', href: '/compliance' }, { label: 'Gap Analysis' }] },
  '/compliance/evidence': { title: 'Evidence Repository', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Compliance', href: '/compliance' }, { label: 'Evidence' }] },
  '/compliance/analytics': { title: 'Compliance Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Compliance', href: '/compliance' }, { label: 'Analytics' }] },
  '/risk': { title: 'Enterprise Risk Register', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Risk Management' }] },
  '/risk/matrix': { title: 'Risk Matrix & Heat Map', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Risk', href: '/risk' }, { label: 'Matrix' }] },
  '/risk/assessment': { title: 'AI Risk Assessment', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Risk', href: '/risk' }, { label: 'AI Assessment' }] },
  '/risk/treatment': { title: 'Risk Treatment Center', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Risk', href: '/risk' }, { label: 'Treatment' }] },
  '/risk/executive': { title: 'Executive Risk Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Risk', href: '/risk' }, { label: 'Executive View' }] },
  '/assets': { title: 'Asset Inventory', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Assets' }] },
  '/assets/discovery': { title: 'Asset Discovery', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Assets', href: '/assets' }, { label: 'Discovery' }] },
  '/assets/cmdb': { title: 'CMDB', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Assets', href: '/assets' }, { label: 'CMDB' }] },
  '/assets/risk-mapping': { title: 'Asset Risk Mapping', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Assets', href: '/assets' }, { label: 'Risk Mapping' }] },
  '/health': { title: 'Security Health Engine', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Security Health' }] },
  '/health/benchmarking': { title: 'Security Benchmarking', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Health', href: '/health' }, { label: 'Benchmarking' }] },
  '/health/maturity': { title: 'Security Maturity Assessment', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Health', href: '/health' }, { label: 'Maturity' }] },
  '/soc': { title: 'Security Operations Center', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'SOC' }] },
  '/soc/real-time': { title: 'Real-Time Threat Monitoring', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'SOC', href: '/soc' }, { label: 'Real-Time Monitor' }] },
  '/soc/threat-hunting': { title: 'Threat Hunting Workspace', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'SOC', href: '/soc' }, { label: 'Threat Hunting' }] },
  '/soc/event-investigation': { title: 'Security Event Investigation', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'SOC', href: '/soc' }, { label: 'Event Investigation' }] },
  '/ai': { title: 'AI Security Assistant', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'AI Copilot' }] },
  '/ai/recommendations': { title: 'AI Recommendations', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'AI', href: '/ai' }, { label: 'Recommendations' }] },
  '/ai/recommendation-analytics': { title: 'Recommendation Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'AI', href: '/ai' }, { label: 'Analytics' }] },
  '/ai/security-improvement': { title: 'Security Improvement Roadmap', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'AI', href: '/ai' }, { label: 'Security Roadmap' }] },
  '/ai/knowledge-base': { title: 'Security Knowledge Base', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'AI', href: '/ai' }, { label: 'Knowledge Base' }] },
  '/audit': { title: 'Audit Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Audit' }] },
  '/audit/logs': { title: 'Activity Logs', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Audit', href: '/audit' }, { label: 'Activity Logs' }] },
  '/audit/evidence': { title: 'Digital Forensics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Audit', href: '/audit' }, { label: 'Digital Forensics' }] },
  '/reports': { title: 'Executive Reports', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Reports' }] },
  '/reports/security-posture': { title: 'Security Posture Analysis', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Reports', href: '/reports' }, { label: 'Security Posture' }] },
  '/reports/business-impact': { title: 'Business Impact Analysis', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Reports', href: '/reports' }, { label: 'BIA' }] },
  '/governance': { title: 'Policy Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Governance' }] },
  '/governance/patch-management': { title: 'Patch Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Governance', href: '/governance' }, { label: 'Patch Management' }] },
  '/analytics': { title: 'Enterprise Analytics', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Analytics' }] },
  '/admin': { title: 'Platform Administration', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Administration' }] },
  '/admin/users': { title: 'User & Role Management', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Admin', href: '/admin' }, { label: 'Users & Roles' }] },
  '/admin/settings': { title: 'Platform Settings', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Admin', href: '/admin' }, { label: 'Settings' }] },
  '/admin/integrations': { title: 'System Integrations', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Admin', href: '/admin' }, { label: 'Integrations' }] },
  '/admin/notifications': { title: 'Notifications & Automation', breadcrumbs: [{ label: 'Home', href: '/' }, { label: 'Admin', href: '/admin' }, { label: 'Notifications' }] },
};

export function AdminLayout() {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth < 768 : false
  );
  const location = useLocation();

  // Find page meta — try exact match first, then prefix match
  const pageMeta = pageTitles[location.pathname] ||
    Object.entries(pageTitles).find(([key]) => location.pathname.startsWith(key + '/'))?.[1] ||
    { title: 'SentinelAI', breadcrumbs: [{ label: 'Home', href: '/' }] };

  return (
    <div className="min-h-screen bg-background flex">
      <Sidebar collapsed={sidebarCollapsed} onToggle={() => setSidebarCollapsed(!sidebarCollapsed)} />

      {/* Main Content */}
      <main
        className={cn(
          'flex-1 flex flex-col min-h-screen transition-all duration-300',
          sidebarCollapsed ? 'ml-[72px]' : 'ml-[260px]'
        )}
      >
        <TopNavbar title={pageMeta.title} breadcrumbs={pageMeta.breadcrumbs} />

        {/* Page Content */}
        <div className="flex-1 overflow-auto" data-scroll-container="main">
          <motion.div
            key={location.pathname}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.25, ease: 'easeOut' }}
            className="h-full"
          >
            <Outlet />
          </motion.div>
        </div>

        {/* Footer */}
        <footer className="border-t border-outline-variant/20 py-2 px-6 flex justify-between items-center bg-surface-container-lowest">
          <div className="flex items-center gap-3 text-[11px] font-mono text-on-surface-variant/60">
            <span>v2.4.1-prod</span>
            <span className="w-1 h-1 rounded-full bg-tertiary inline-block" />
            <span className="text-tertiary font-bold uppercase tracking-wide text-[10px]">Enterprise</span>
          </div>
          <div className="flex items-center gap-4 text-[11px] font-mono text-on-surface-variant/60">
            <div className="flex gap-4">
              <a href="/terms" className="hover:text-primary transition-colors">Terms of Service</a>
            </div>
            <span>© 2024 SentinelAI</span>
          </div>
        </footer>
      </main>
    </div>
  );
}
