import { motion } from 'framer-motion';
import { Settings } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Users, Bell, Puzzle } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { cn } from '@/lib/utils';

const adminModules = [
  { title: 'User & Role Management', description: 'Manage users, roles, and access permissions', icon: <Users size={24} />, href: '/admin/users', color: 'text-primary', bg: 'bg-primary/10', stats: '248 users, 12 roles' },
  { title: 'Platform Settings', description: 'Configure platform behavior and preferences', icon: <Settings size={24} />, href: '/admin/settings', color: 'text-tertiary', bg: 'bg-tertiary/10', stats: 'Last updated 2h ago' },
  { title: 'System Integrations', description: 'Manage SIEM, SOAR, and third-party integrations', icon: <Puzzle size={24} />, href: '/admin/integrations', color: 'text-secondary', bg: 'bg-secondary/10', stats: '14 active integrations' },
  { title: 'Notifications & Automation', description: 'Configure alerts, workflows, and automation rules', icon: <Bell size={24} />, href: '/admin/notifications', color: 'text-amber-400', bg: 'bg-amber-400/10', stats: '47 active rules' },
];

const systemStatus = [
  { name: 'API Gateway', status: 'operational', latency: '12ms', uptime: '99.99%' },
  { name: 'Authentication Service', status: 'operational', latency: '8ms', uptime: '100%' },
  { name: 'Database Cluster', status: 'operational', latency: '4ms', uptime: '99.97%' },
  { name: 'Analytics Engine', status: 'degraded', latency: '340ms', uptime: '98.2%' },
  { name: 'AI Processing', status: 'operational', latency: '245ms', uptime: '99.8%' },
  { name: 'File Storage', status: 'operational', latency: '67ms', uptime: '100%' },
];

const recentUsers = [
  { name: 'Sarah Chen', email: 'sarah.chen@co.com', role: 'Security Analyst', status: 'active', lastLogin: '5m ago' },
  { name: 'Michael Torres', email: 'm.torres@co.com', role: 'SOC Analyst', status: 'active', lastLogin: '1h ago' },
  { name: 'Emma Wilson', email: 'e.wilson@co.com', role: 'Compliance Officer', status: 'active', lastLogin: '3h ago' },
  { name: 'James Park', email: 'j.park@co.com', role: 'Read Only', status: 'inactive', lastLogin: '2d ago' },
];

export default function AdminDashboardPage() {
  const kpis = [
    { id: 'users', label: 'Total Users', value: 248, color: 'primary' as const },
    { id: 'active', label: 'Active Sessions', value: 47, color: 'tertiary' as const },
    { id: 'locked', label: 'Locked Accounts', value: 3, color: 'error' as const },
    { id: 'mfa', label: 'MFA Enabled', value: '89%', color: 'tertiary' as const, trend: 'up' as const, trendValue: '+4%' },
    { id: 'integrations', label: 'Integrations', value: 14, color: 'primary' as const },
    { id: 'automations', label: 'Automations', value: 47, color: 'secondary' as const },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Platform Administration"
        subtitle="Manage users, settings, and platform configuration"
        icon={<Settings size={22} />}
      />

      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpis.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>

      {/* Admin Module Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
        {adminModules.map((mod, i) => (
          <motion.div
            key={mod.title}
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.07 }}
          >
            <Link
              to={mod.href}
              className="block bg-surface-container border border-outline-variant/20 rounded-xl p-5 hover:border-primary/30 transition-all card-hover"
            >
              <div className={cn('w-12 h-12 rounded-xl flex items-center justify-center mb-4', mod.bg, mod.color)}>
                {mod.icon}
              </div>
              <h3 className="font-bold text-on-surface mb-1">{mod.title}</h3>
              <p className="text-[12px] text-on-surface-variant mb-3">{mod.description}</p>
              <p className="text-[11px] font-mono text-on-surface-variant/60">{mod.stats}</p>
            </Link>
          </motion.div>
        ))}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        {/* System Status */}
        <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-[14px] font-bold text-on-surface">System Status</h3>
            <Link to="/status" className="text-[11px] text-primary font-bold hover:underline">Status Page →</Link>
          </div>
          <div className="space-y-3">
            {systemStatus.map((svc) => (
              <div key={svc.name} className="flex items-center gap-3 p-3 bg-surface-container-high/40 rounded-lg">
                <div className={cn(
                  'w-2 h-2 rounded-full flex-shrink-0',
                  svc.status === 'operational' ? 'bg-emerald-400' : 'bg-amber-400 animate-pulse'
                )} />
                <span className="flex-1 text-[13px] font-semibold text-on-surface">{svc.name}</span>
                <span className="font-mono text-[11px] text-on-surface-variant">{svc.latency}</span>
                <span className={cn(
                  'text-[11px] font-bold',
                  svc.status === 'operational' ? 'text-emerald-400' : 'text-amber-400'
                )}>
                  {svc.uptime}
                </span>
              </div>
            ))}
          </div>
        </div>

        {/* Recent Users */}
        <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-[14px] font-bold text-on-surface">Recent User Activity</h3>
            <Link to="/admin/users" className="text-[11px] text-primary font-bold hover:underline">Manage Users →</Link>
          </div>
          <div className="space-y-3">
            {recentUsers.map((u) => (
              <div
                key={u.email}
                className="flex items-center gap-3 p-3 bg-surface-container-high/40 rounded-lg hover:border-primary/20 border border-transparent transition-all cursor-pointer"
              >
                <div className="w-9 h-9 rounded-full bg-primary-container flex items-center justify-center text-white font-bold text-sm flex-shrink-0">
                  {u.name.charAt(0)}
                </div>
                <div className="flex-1 min-w-0">
                  <p className="text-[13px] font-semibold text-on-surface">{u.name}</p>
                  <p className="text-[11px] text-on-surface-variant truncate">{u.role} · {u.email}</p>
                </div>
                <div className="flex flex-col items-end gap-1">
                  <StatusBadge variant={u.status === 'active' ? 'success' : 'default'} label={u.status} size="sm" />
                  <span className="text-[10px] text-on-surface-variant/60">{u.lastLogin}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
