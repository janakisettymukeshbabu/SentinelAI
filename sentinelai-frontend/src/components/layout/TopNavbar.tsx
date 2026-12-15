import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { formatDistanceToNow } from 'date-fns';
import {
  Search, Bell, Moon, Sun, Zap, ChevronRight, LogOut, User,
  Settings, Shield, ChevronDown, X, AlertTriangle, CheckCircle, Info,
  Server, Scale, Bug, CheckSquare, FileSpreadsheet, Wrench
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { useTheme } from '@/context/ThemeContext';
import { cn } from '@/lib/utils';
import { notificationService } from '@/services/notification.service';
import { Notification } from '@/types/notification.types';
import { Button } from '@/components/shared/Button';
import { AddAssetModal } from '@/components/modals/AddAssetModal';
import { AddRiskModal } from '@/components/modals/AddRiskModal';
import { AddVulnerabilityModal } from '@/components/modals/AddVulnerabilityModal';
import { NewAssessmentModal } from '@/components/modals/NewAssessmentModal';

interface BreadcrumbItem {
  label: string;
  href?: string;
}

interface TopNavbarProps {
  title: string;
  breadcrumbs?: BreadcrumbItem[];
}

function NotificationIcon({ type }: { type: string }) {
  if (type === 'ERROR' || type === 'CRITICAL' || type === 'INCIDENT_ESCALATED') return <AlertTriangle size={14} className="text-red-500" />;
  if (type === 'SUCCESS' || type === 'RESOLVED' || type === 'INCIDENT_RESOLVED' || type === 'INCIDENT_CLOSED') return <CheckCircle size={14} className="text-emerald-500" />;
  if (type === 'WARNING' || type === 'INCIDENT_CREATED' || type === 'STATUS_CHANGED') return <AlertTriangle size={14} className="text-amber-500" />;
  return <Info size={14} className="text-primary" />;
}

export function TopNavbar({ title, breadcrumbs = [] }: TopNavbarProps) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const [showNotifications, setShowNotifications] = useState(false);
  const [showProfile, setShowProfile] = useState(false);
  const [showQuickActions, setShowQuickActions] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [isSearchFocused, setIsSearchFocused] = useState(false);

  const executeSearch = (target?: string) => {
    const q = searchQuery.trim();
    if (!q) return;
    setIsSearchFocused(false);

    if (target) {
      navigate(`${target}?search=${encodeURIComponent(q)}`);
      return;
    }

    const lower = q.toLowerCase();
    if (lower.startsWith('cve') || lower.includes('cve-')) {
      navigate(`/vulnerabilities?search=${encodeURIComponent(q)}`);
    } else if (lower.startsWith('srv') || lower.startsWith('host') || lower.startsWith('asset') || /^\d{1,3}\.\d{1,3}\./.test(lower)) {
      navigate(`/assets?search=${encodeURIComponent(q)}`);
    } else if (lower.startsWith('rem') || lower.startsWith('task') || lower.startsWith('fix')) {
      navigate(`/remediation?search=${encodeURIComponent(q)}`);
    } else {
      navigate(`/incidents?search=${encodeURIComponent(q)}`);
    }
  };

  // Modals for Quick Actions
  const [isAssetModalOpen, setIsAssetModalOpen] = useState(false);
  const [isRiskModalOpen, setIsRiskModalOpen] = useState(false);
  const [isVulnModalOpen, setIsVulnModalOpen] = useState(false);
  const [isAssessmentModalOpen, setIsAssessmentModalOpen] = useState(false);

  // Role and permissions
  const userRole = (user?.role || '').toLowerCase();
  const userPermissions = (user?.permissions || []).map(p => p.toLowerCase());
  const hasWritePermission = userPermissions.includes('write') || userPermissions.includes('admin') || userRole === 'admin' || userRole === 'super_admin';
  const isExcludedFromAdminMutations = userRole === 'employee' || userRole === 'issue_solver';
  const canAdminMutate = hasWritePermission && !isExcludedFromAdminMutations;

  const quickActionItems = [
    ...(hasWritePermission ? [{
      label: 'Create Incident',
      icon: <Zap size={14} className="text-error" />,
      action: () => { setShowQuickActions(false); navigate('/incidents/new'); }
    }] : []),
    ...(canAdminMutate ? [{
      label: 'Add Asset',
      icon: <Server size={14} className="text-primary" />,
      action: () => { setShowQuickActions(false); setIsAssetModalOpen(true); }
    }] : []),
    ...(canAdminMutate ? [{
      label: 'Add Risk',
      icon: <Scale size={14} className="text-amber-400" />,
      action: () => { setShowQuickActions(false); setIsRiskModalOpen(true); }
    }] : []),
    ...(canAdminMutate ? [{
      label: 'Add Vulnerability',
      icon: <Bug size={14} className="text-error" />,
      action: () => { setShowQuickActions(false); setIsVulnModalOpen(true); }
    }] : []),
    ...(canAdminMutate ? [{
      label: 'New Assessment',
      icon: <CheckSquare size={14} className="text-emerald-400" />,
      action: () => { setShowQuickActions(false); setIsAssessmentModalOpen(true); }
    }] : []),
    {
      label: 'Export Reports',
      icon: <FileSpreadsheet size={14} className="text-secondary" />,
      action: () => { setShowQuickActions(false); navigate('/reports'); }
    },
  ];

  // Real notifications queries with shared React Query cache and 3000ms polling
  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['notifications', 'unread-count', user?.id],
    queryFn: () => notificationService.getUnreadCount(),
    enabled: !!user,
    refetchInterval: 3000,
  });

  const { data: notificationsData } = useQuery({
    queryKey: ['notifications', 'recent', user?.id],
    queryFn: () => notificationService.getNotifications({ pageSize: 5 }),
    enabled: !!user,
    refetchInterval: 3000,
  });

  const recentNotifications = notificationsData?.data || [];

  const markAsReadMutation = useMutation({
    mutationFn: (id: string) => notificationService.markAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const markAllReadMutation = useMutation({
    mutationFn: () => notificationService.markAllAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const handleNotificationClick = (notif: Notification) => {
    if (!notif.read) {
      markAsReadMutation.mutate(notif.id);
    }
    const incId = notif.incidentId || notif.metadata?.incidentId;
    setShowNotifications(false);
    if (incId) {
      navigate(`/incidents/${incId}`);
    }
  };

  const formatTime = (dateString?: string) => {
    if (!dateString) return '';
    try {
      return formatDistanceToNow(new Date(dateString), { addSuffix: true });
    } catch {
      return dateString;
    }
  };

  return (
    <header className="h-16 border-b border-outline-variant/30 flex items-center justify-between px-6 bg-surface-container-low/80 backdrop-blur-md sticky top-0 z-50">
      {/* Left: Breadcrumb + Title */}
      <div className="flex flex-col justify-center">
        {breadcrumbs.length > 0 && (
          <nav className="flex items-center gap-1 text-[11px] text-on-surface-variant/70 font-mono">
            {breadcrumbs.map((item, idx) => (
              <span key={idx} className="flex items-center gap-1">
                {item.href ? (
                  <Link to={item.href} className="hover:text-primary transition-colors">{item.label}</Link>
                ) : (
                  <span className="text-primary font-semibold">{item.label}</span>
                )}
                {idx < breadcrumbs.length - 1 && <ChevronRight size={10} />}
              </span>
            ))}
          </nav>
        )}
        <h2 className="text-[17px] font-bold text-on-surface leading-tight mt-0.5">{title}</h2>
      </div>

      {/* Right: Search + Actions */}
      <div className="flex items-center gap-3">
        {/* Global Search */}
        <div className="relative hidden lg:flex items-center">
          <Search size={15} className="absolute left-3 text-on-surface-variant/60 cursor-pointer" onClick={() => executeSearch()} />
          <input
            type="text"
            placeholder="Search assets, incidents, CVEs..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            onFocus={() => setIsSearchFocused(true)}
            onBlur={() => setTimeout(() => setIsSearchFocused(false), 200)}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault();
                executeSearch();
              } else if (e.key === 'Escape') {
                setIsSearchFocused(false);
              }
            }}
            className="bg-surface-container border border-outline-variant/50 rounded-full pl-9 pr-8 py-1.5 w-64 text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:w-80 transition-all placeholder:text-on-surface-variant/50 text-on-surface"
          />
          {searchQuery && (
            <Button
              type="button"
              variant="ghost"
              size="icon"
              onClick={() => {
                setSearchQuery('');
                setIsSearchFocused(false);
              }}
              aria-label="Clear search"
              className="absolute right-1.5 h-7 w-7 text-on-surface-variant hover:text-primary"
            >
              <X size={13} aria-hidden="true" />
            </Button>
          )}

          {/* Quick Search Dropdown */}
          <AnimatePresence>
            {isSearchFocused && searchQuery.trim().length > 0 && (
              <motion.div
                initial={{ opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: 6 }}
                transition={{ duration: 0.15 }}
                className="absolute left-0 top-full mt-2 w-80 bg-surface-container border border-outline-variant/30 rounded-xl shadow-glass z-50 overflow-hidden"
              >
                <div className="px-3 py-2 border-b border-outline-variant/20 bg-surface-container-high/40">
                  <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">
                    Search everywhere for "{searchQuery.trim()}"
                  </p>
                </div>
                <div className="p-1 space-y-0.5">
                  <button
                    type="button"
                    onMouseDown={() => executeSearch('/incidents')}
                    className="w-full text-left px-3 py-2 hover:bg-surface-container-high rounded-lg text-xs flex items-center justify-between text-on-surface transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <AlertTriangle size={14} className="text-amber-500" />
                      Incidents
                    </span>
                    <span className="text-[10px] font-mono text-primary font-semibold">Press Enter</span>
                  </button>
                  <button
                    type="button"
                    onMouseDown={() => executeSearch('/vulnerabilities')}
                    className="w-full text-left px-3 py-2 hover:bg-surface-container-high rounded-lg text-xs flex items-center justify-between text-on-surface transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Bug size={14} className="text-error" />
                      Vulnerabilities & CVEs
                    </span>
                    <ChevronRight size={12} className="text-on-surface-variant/60" />
                  </button>
                  <button
                    type="button"
                    onMouseDown={() => executeSearch('/assets')}
                    className="w-full text-left px-3 py-2 hover:bg-surface-container-high rounded-lg text-xs flex items-center justify-between text-on-surface transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Server size={14} className="text-primary" />
                      Assets & Servers
                    </span>
                    <ChevronRight size={12} className="text-on-surface-variant/60" />
                  </button>
                  <button
                    type="button"
                    onMouseDown={() => executeSearch('/remediation')}
                    className="w-full text-left px-3 py-2 hover:bg-surface-container-high rounded-lg text-xs flex items-center justify-between text-on-surface transition-colors"
                  >
                    <span className="flex items-center gap-2">
                      <Wrench size={14} className="text-tertiary" />
                      Remediation Tasks
                    </span>
                    <ChevronRight size={12} className="text-on-surface-variant/60" />
                  </button>
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>

        {/* Quick Actions */}
        <div className="relative">
          <Button
            type="button"
            variant="primary"
            size="sm"
            onClick={() => {
              setShowQuickActions(!showQuickActions);
              setShowNotifications(false);
              setShowProfile(false);
            }}
            aria-expanded={showQuickActions}
            aria-haspopup="menu"
            className="hidden md:inline-flex text-xs font-bold shadow-md"
          >
            <Zap size={14} aria-hidden="true" />
            Quick Actions
            <ChevronDown size={13} className={cn("transition-transform duration-200", showQuickActions && "rotate-180")} aria-hidden="true" />
          </Button>

          <AnimatePresence>
            {showQuickActions && (
              <motion.div
                initial={{ opacity: 0, y: 8, scale: 0.95 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: 8, scale: 0.95 }}
                transition={{ duration: 0.15 }}
                className="absolute right-0 top-full mt-2 w-56 bg-surface-container border border-outline-variant/30 rounded-xl shadow-glass z-50 overflow-hidden"
              >
                <div className="px-3 py-2 border-b border-outline-variant/20 bg-surface-container-high/40">
                  <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Available Actions</p>
                </div>
                <div className="p-1.5 space-y-0.5">
                  {quickActionItems.map((item, idx) => (
                    <button
                      key={idx}
                      onClick={item.action}
                      className="w-full flex items-center gap-2.5 px-3 py-2 text-xs font-semibold text-on-surface hover:bg-surface-container-high rounded-lg transition-colors text-left"
                    >
                      {item.icon}
                      <span>{item.label}</span>
                    </button>
                  ))}
                  {quickActionItems.length === 0 && (
                    <p className="px-3 py-2 text-xs text-on-surface-variant text-center">No actions available for role</p>
                  )}
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>

        <div className="flex items-center gap-1 border-l border-outline-variant/30 pl-3">
          {/* Notifications */}
          <div className="relative">
            <Button
              type="button"
              variant="ghost"
              size="icon"
              onClick={() => {
                setShowNotifications(!showNotifications);
                setShowProfile(false);
                setShowQuickActions(false);
              }}
              className="relative"
              aria-label="Notifications"
              aria-expanded={showNotifications}
            >
              <Bell size={18} aria-hidden="true" />
              {unreadCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 bg-error text-on-error text-[10px] font-bold rounded-full flex items-center justify-center shadow-sm">
                  {unreadCount > 99 ? '99+' : unreadCount}
                </span>
              )}
            </Button>
            <AnimatePresence>
              {showNotifications && (
                <motion.div
                  initial={{ opacity: 0, y: 8, scale: 0.95 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  exit={{ opacity: 0, y: 8, scale: 0.95 }}
                  transition={{ duration: 0.15 }}
                  className="absolute right-0 top-full mt-2 w-80 sm:w-96 bg-surface-container border border-outline-variant/30 rounded-xl shadow-glass z-50 overflow-hidden"
                >
                  <div className="p-3.5 border-b border-outline-variant/20 flex items-center justify-between bg-surface-container-high/40">
                    <div className="flex items-center gap-2">
                      <h3 className="font-bold text-sm text-on-surface">Notifications</h3>
                      <Bell size={14} className="text-primary" />
                    </div>
                    {unreadCount > 0 && (
                      <span className="text-[10px] bg-primary/10 text-primary font-bold px-2 py-0.5 rounded-full">
                        {unreadCount} unread
                      </span>
                    )}
                  </div>

                  <div className="max-h-80 overflow-y-auto divide-y divide-outline-variant/10">
                    {recentNotifications.length > 0 ? (
                      recentNotifications.map((notif) => (
                        <div
                          key={notif.id}
                          onClick={() => handleNotificationClick(notif)}
                          className={cn(
                            'p-3 hover:bg-surface-container-high/60 transition-colors cursor-pointer flex items-start gap-3 relative',
                            !notif.read ? 'bg-primary/5' : 'opacity-85'
                          )}
                        >
                          <div className="mt-0.5 flex-shrink-0">
                            <NotificationIcon type={notif.type} />
                          </div>
                          <div className="flex-1 min-w-0 pr-2">
                            <p className={cn("text-[13px] text-on-surface leading-snug", !notif.read ? "font-bold" : "font-medium")}>
                              {notif.title}
                            </p>
                            <p className="text-[12px] text-on-surface-variant line-clamp-2 mt-0.5 leading-relaxed">
                              {notif.message}
                            </p>
                            <div className="flex items-center gap-2 mt-1">
                              <span className="text-[10px] text-on-surface-variant/70 font-medium">
                                {formatTime(notif.createdAt)}
                              </span>
                              {(notif.incidentId || notif.metadata?.incidentId) && (
                                <span className="text-[9px] font-mono font-bold bg-primary/10 text-primary px-1.5 py-0.2 rounded">
                                  INCIDENT
                                </span>
                              )}
                            </div>
                          </div>
                          {!notif.read && (
                            <span className="w-2 h-2 rounded-full bg-primary mt-1.5 flex-shrink-0" title="Unread" />
                          )}
                        </div>
                      ))
                    ) : (
                      <div className="p-8 text-center text-on-surface-variant">
                        <Bell size={24} className="mx-auto mb-2 opacity-40 text-on-surface-variant" />
                        <p className="text-xs font-bold text-on-surface">No notifications</p>
                        <p className="text-[11px] text-on-surface-variant/70 mt-0.5">You're all caught up.</p>
                      </div>
                    )}
                  </div>

                  <div className="p-2.5 border-t border-outline-variant/20 bg-surface-container-high/30 flex items-center justify-between text-xs">
                    {unreadCount > 0 ? (
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        onClick={() => markAllReadMutation.mutate()}
                        disabled={markAllReadMutation.isPending}
                        className="h-7 px-2 text-xs font-semibold hover:text-primary"
                      >
                        Mark all as read
                      </Button>
                    ) : (
                      <span />
                    )}
                    <Link
                      to="/admin/notifications"
                      onClick={() => setShowNotifications(false)}
                      className="text-[11px] text-primary hover:underline font-bold flex items-center gap-1 ml-auto"
                    >
                      Show all notifications →
                    </Link>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>

          {/* Theme Toggle */}
          <Button
            type="button"
            variant="ghost"
            size="icon"
            onClick={toggleTheme}
            title={theme === 'dark' ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            aria-label={theme === 'dark' ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
          >
            <AnimatePresence mode="wait" initial={false}>
              {theme === 'dark' ? (
                <motion.span key="sun" initial={{ rotate: -90, opacity: 0 }} animate={{ rotate: 0, opacity: 1 }} exit={{ rotate: 90, opacity: 0 }} transition={{ duration: 0.2 }}>
                  <Sun size={16} className="text-amber-400" aria-hidden="true" />
                </motion.span>
              ) : (
                <motion.span key="moon" initial={{ rotate: 90, opacity: 0 }} animate={{ rotate: 0, opacity: 1 }} exit={{ rotate: -90, opacity: 0 }} transition={{ duration: 0.2 }}>
                  <Moon size={16} aria-hidden="true" />
                </motion.span>
              )}
            </AnimatePresence>
          </Button>

          {/* Profile */}
          <div className="relative ml-1">
            <button
              onClick={() => { setShowProfile(!showProfile); setShowNotifications(false); }}
              className="flex items-center gap-2 hover:bg-surface-container-highest rounded-full pl-1 pr-2 py-1 transition-colors"
            >
              <div className="w-8 h-8 rounded-full bg-primary-container flex items-center justify-center text-white text-sm font-bold border border-primary/30">
                {user?.name?.charAt(0) || 'U'}
              </div>
              <div className="hidden xl:block text-left">
                <p className="text-[12px] font-bold text-on-surface leading-none">{user?.name || 'User'}</p>
                <p className="text-[10px] text-on-surface-variant/70 leading-tight capitalize">{user?.role?.replace(/_/g, ' ')}</p>
              </div>
              <ChevronDown size={12} className="text-on-surface-variant hidden xl:block" />
            </button>
            <AnimatePresence>
              {showProfile && (
                <motion.div
                  initial={{ opacity: 0, y: 8, scale: 0.95 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  exit={{ opacity: 0, y: 8, scale: 0.95 }}
                  transition={{ duration: 0.15 }}
                  className="absolute right-0 top-full mt-2 w-56 bg-surface-container border border-outline-variant/30 rounded-xl shadow-glass z-50 overflow-hidden"
                >
                  <div className="p-4 border-b border-outline-variant/20 flex items-center gap-3">
                    <div className="w-10 h-10 rounded-full bg-primary-container flex items-center justify-center text-white font-bold">
                      {user?.name?.charAt(0) || 'U'}
                    </div>
                    <div>
                      <p className="text-[13px] font-bold text-on-surface">{user?.name}</p>
                      <p className="text-[11px] text-on-surface-variant truncate max-w-[130px]">{user?.email}</p>
                    </div>
                  </div>
                  <div className="p-2">
                    <Link to="/profile" onClick={() => setShowProfile(false)} className="flex items-center gap-3 px-3 py-2 text-[13px] text-on-surface-variant hover:bg-surface-container-high rounded-lg transition-colors">
                      <User size={15} /> My Profile
                    </Link>
                    <Link to="/admin/settings" onClick={() => setShowProfile(false)} className="flex items-center gap-3 px-3 py-2 text-[13px] text-on-surface-variant hover:bg-surface-container-high rounded-lg transition-colors">
                      <Settings size={15} /> Settings
                    </Link>
                    <div className="border-t border-outline-variant/20 mt-2 pt-2">
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        onClick={() => { setShowProfile(false); logout(); }}
                        className="w-full justify-start gap-3 px-3 py-2 text-[13px] text-error hover:bg-error/10 hover:text-error"
                      >
                        <LogOut size={15} aria-hidden="true" /> Sign Out
                      </Button>
                    </div>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </div>
      </div>

      {/* Click outside handler */}
      {(showNotifications || showProfile || showQuickActions) && (
        <div className="fixed inset-0 z-40" onClick={() => { setShowNotifications(false); setShowProfile(false); setShowQuickActions(false); }} />
      )}

      <AddAssetModal isOpen={isAssetModalOpen} onClose={() => setIsAssetModalOpen(false)} />
      <AddRiskModal isOpen={isRiskModalOpen} onClose={() => setIsRiskModalOpen(false)} />
      <AddVulnerabilityModal isOpen={isVulnModalOpen} onClose={() => setIsVulnModalOpen(false)} />
      <NewAssessmentModal isOpen={isAssessmentModalOpen} onClose={() => setIsAssessmentModalOpen(false)} />
    </header>
  );
}
