import { useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import {
  LayoutDashboard, AlertTriangle, Brain, BarChart3, History, Users, Settings,
  ChevronRight, ChevronDown, Menu, Zap, Server, Bug, Scale, FileText, CheckSquare, HeartPulse, Activity, Wrench
} from 'lucide-react';
import { cn } from '@/lib/utils';
import { useAuth } from '@/context/AuthContext';
import { Button } from '@/components/shared/Button';

interface NavItem {
  label: string;
  icon: React.ReactNode;
  href?: string;
  children?: NavItem[];
  badge?: string;
  badgeColor?: string;
  roles?: string[];
}

interface NavGroup {
  title: string;
  items: NavItem[];
}

const navGroups: NavGroup[] = [
  {
    title: 'Operations',
    items: [
      {
        label: 'Dashboard',
        icon: <LayoutDashboard size={18} aria-hidden="true" />,
        href: '/dashboard',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Security Health',
        icon: <HeartPulse size={18} aria-hidden="true" />,
        href: '/health',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Assets',
        icon: <Server size={18} aria-hidden="true" />,
        href: '/assets',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Vulnerabilities',
        icon: <Bug size={18} aria-hidden="true" />,
        href: '/vulnerabilities',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Incidents',
        icon: <AlertTriangle size={18} aria-hidden="true" />,
        roles: ['super_admin', 'admin'],
        children: [
          { label: 'Dashboard', icon: <BarChart3 size={16} aria-hidden="true" />, href: '/incidents/dashboard' },
          { label: 'All Incidents', icon: <AlertTriangle size={16} aria-hidden="true" />, href: '/incidents' },
          { label: 'Create Incident', icon: <Zap size={16} aria-hidden="true" />, href: '/incidents/new' },
        ],
      },
      {
        label: 'Remediation',
        icon: <Wrench size={18} aria-hidden="true" />,
        href: '/remediation',
        roles: ['super_admin', 'admin', 'security_analyst', 'compliance_officer', 'issue_solver'],
      },
      {
        label: 'SOC',
        icon: <Activity size={18} aria-hidden="true" />,
        href: '/soc',
        roles: ['super_admin', 'admin', 'soc_analyst'],
      },
      {
        label: 'AI Copilot',
        icon: <Brain size={18} aria-hidden="true" />,
        roles: ['super_admin', 'admin'],
        children: [
          { label: 'Security Assistant', icon: <Brain size={16} aria-hidden="true" />, href: '/ai' },
        ],
      },
    ],
  },
  {
    title: 'Governance',
    items: [
      {
        label: 'Risk Register',
        icon: <Scale size={18} aria-hidden="true" />,
        href: '/risk',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Policy Management',
        icon: <FileText size={18} aria-hidden="true" />,
        href: '/governance',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Compliance',
        icon: <CheckSquare size={18} aria-hidden="true" />,
        href: '/compliance',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Audit',
        icon: <History size={18} aria-hidden="true" />,
        roles: ['admin', 'super_admin'],
        children: [
          { label: 'Activity Logs', icon: <History size={16} aria-hidden="true" />, href: '/audit/logs' },
        ],
      },
      {
        label: 'Analytics',
        icon: <BarChart3 size={18} aria-hidden="true" />,
        href: '/analytics',
        roles: ['super_admin'],
      },
      {
        label: 'Reports',
        icon: <FileText size={18} aria-hidden="true" />,
        href: '/reports',
        roles: ['super_admin', 'admin', 'executive'],
      },
    ],
  },
  {
    title: 'Administration',
    items: [
      {
        label: 'Users & Roles',
        icon: <Users size={18} aria-hidden="true" />,
        href: '/admin/users',
        roles: ['admin', 'super_admin'],
      },
      {
        label: 'Settings',
        icon: <Settings size={18} aria-hidden="true" />,
        href: '/admin/settings',
      },
    ],
  },
];

function NavItemComponent({ item, depth = 0, collapsed = false }: { item: NavItem; depth?: number; collapsed?: boolean }) {
  const location = useLocation();
  const [isOpen, setIsOpen] = useState(() => {
    if (item.children) {
      return item.children.some((child) => child.href && location.pathname.startsWith(child.href));
    }
    return false;
  });

  const hasChildren = item.children && item.children.length > 0;

  if (hasChildren) {
    const isGroupActive = item.children!.some(
      (child) => child.href && (location.pathname === child.href || location.pathname.startsWith(child.href + '/'))
    );

    return (
      <div>
        <button
          type="button"
          onClick={() => !collapsed && setIsOpen(!isOpen)}
          aria-expanded={!collapsed ? isOpen : undefined}
          aria-label={collapsed ? item.label : undefined}
          className={cn(
            'w-full flex items-center gap-3 px-3 py-2.5 text-sm transition-all duration-200 rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary',
            isGroupActive ? 'text-primary bg-primary/10' : 'text-on-surface-variant hover:bg-surface-container-highest hover:text-on-surface',
            collapsed && 'justify-center px-0'
          )}
          title={collapsed ? item.label : undefined}
        >
          <span className={cn('flex-shrink-0', isGroupActive ? 'text-primary' : 'text-on-surface-variant')}>
            {item.icon}
          </span>
          {!collapsed && (
            <>
              <span className="flex-1 text-left font-medium truncate">{item.label}</span>
              {item.badge && (
                <span className={cn('text-xs font-bold px-1.5 py-0.5 rounded-full', item.badgeColor || 'bg-primary/20 text-primary')}>
                  {item.badge}
                </span>
              )}
              {isOpen ? (
                <ChevronDown size={14} className="text-on-surface-variant flex-shrink-0" aria-hidden="true" />
              ) : (
                <ChevronRight size={14} className="text-on-surface-variant flex-shrink-0" aria-hidden="true" />
              )}
            </>
          )}
        </button>
        <AnimatePresence>
          {isOpen && !collapsed && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: 'auto', opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: 0.2 }}
              className="overflow-hidden"
            >
              <div className="ml-4 mt-1 border-l border-outline-variant/30 pl-2 space-y-0.5">
                {item.children!.map((child) => (
                  <NavItemComponent key={child.label} item={child} depth={depth + 1} collapsed={collapsed} />
                ))}
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    );
  }

  return (
    <NavLink
      to={item.href || '#'}
      end={item.href === '/incidents' || item.href === '/dashboard'}
      aria-label={collapsed ? item.label : undefined}
      className={({ isActive: active }) =>
        cn(
          'flex items-center gap-3 px-3 py-2.5 text-sm transition-all duration-200 rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary',
          active
            ? 'bg-primary/10 text-primary font-semibold border-l-2 border-primary pl-[10px]'
            : 'text-on-surface-variant hover:bg-surface-container-highest hover:text-on-surface',
          collapsed && 'justify-center px-0 border-l-0 pl-0'
        )
      }
      title={collapsed ? item.label : undefined}
    >
      <span className="flex-shrink-0">{item.icon}</span>
      {!collapsed && (
        <>
          <span className="flex-1 font-medium truncate">{item.label}</span>
          {item.badge && (
            <span className={cn('text-xs font-bold px-1.5 py-0.5 rounded-full', item.badgeColor || 'bg-primary/20 text-primary')}>
              {item.badge}
            </span>
          )}
        </>
      )}
    </NavLink>
  );
}

interface SidebarProps {
  collapsed?: boolean;
  onToggle?: () => void;
}

export function Sidebar({ collapsed = false, onToggle }: SidebarProps) {
  const { user } = useAuth();
  const userRole = (user?.role || 'admin').toLowerCase();

  const filterItems = (items: NavItem[]) => {
    return items.filter((item) => {
      if (item.roles && !item.roles.includes(userRole)) {
        return false;
      }
      return true;
    });
  };

  const visibleGroups = navGroups
    .map((group) => ({
      ...group,
      items: filterItems(group.items),
    }))
    .filter((group) => group.items.length > 0);

  return (
    <aside
      aria-label="Primary Sidebar"
      className={cn(
        'fixed left-0 top-0 bottom-0 z-40 flex flex-col border-r border-outline-variant/30 transition-all duration-300 ease-in-out glass-panel',
        collapsed ? 'w-[72px]' : 'w-[260px]'
      )}
    >
      {/* Logo */}
      <div className="flex-shrink-0 px-4 py-5 flex items-center gap-3 border-b border-outline-variant/20">
        <div className="w-9 h-9 rounded-lg bg-primary-container flex items-center justify-center flex-shrink-0 shadow-glow-primary overflow-hidden">
          <img src="/logo.png" alt="SentinelAI Logo" className="w-full h-full object-cover" />
        </div>
        {!collapsed && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.1 }}>
            <h1 className="text-[17px] font-bold text-primary leading-tight tracking-tight">SentinelAI</h1>
            <p className="text-[10px] uppercase tracking-widest text-on-surface-variant/70">Vigilance System</p>
          </motion.div>
        )}
        <Button
          type="button"
          variant="ghost"
          size="icon"
          onClick={onToggle}
          aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          className="ml-auto w-8 h-8"
        >
          {collapsed ? <ChevronRight size={15} aria-hidden="true" /> : <Menu size={15} aria-hidden="true" />}
        </Button>
      </div>

      {/* Grouped Scrollable Navigation */}
      <nav aria-label="Dashboard Modules" className="flex-1 min-h-0 overflow-y-auto py-3 px-2 space-y-4">
        {visibleGroups.map((group, idx) => (
          <div key={group.title} className={cn(idx > 0 && 'pt-2 border-t border-outline-variant/15')}>
            {!collapsed && (
              <p className="px-3 mb-1.5 text-xs font-bold uppercase tracking-wider text-on-surface-variant/60">
                {group.title}
              </p>
            )}
            <div className="space-y-0.5">
              {group.items.map((item) => (
                <NavItemComponent key={item.label} item={item} collapsed={collapsed} />
              ))}
            </div>
          </div>
        ))}
      </nav>
    </aside>
  );
}
