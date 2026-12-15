import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
  Bell,
  CheckCircle2,
  AlertTriangle,
  Info,
  Clock,
  ExternalLink,
  RotateCw,
  CheckCheck,
  Shield,
  Zap,
  Activity,
  ChevronLeft,
  ChevronRight,
  Filter
} from 'lucide-react';
import { formatDistanceToNow, format } from 'date-fns';
import { PageHeader } from '@/components/shared/PageHeader';
import { notificationService } from '@/services/notification.service';
import { Notification, NotificationCategory } from '@/types/notification.types';
import { cn } from '@/lib/utils';

export default function NotificationsPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [activeCategory, setActiveCategory] = useState<NotificationCategory>('ALL');
  const [unreadOnly, setUnreadOnly] = useState<boolean>(false);
  const [page, setPage] = useState<number>(0);
  const pageSize = 10;

  // Query notifications with auto-refresh every 3s
  const {
    data: pagedData,
    isLoading,
    isError,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['notifications', 'all', page, unreadOnly],
    queryFn: () => notificationService.getNotifications({ page, pageSize, unreadOnly }),
    refetchInterval: 3000,
  });

  // Query unread count for badges and actions
  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: () => notificationService.getUnreadCount(),
    refetchInterval: 3000,
  });

  // Mark single notification as read mutation
  const markAsReadMutation = useMutation({
    mutationFn: (id: string) => notificationService.markAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  // Mark all as read mutation
  const markAllAsReadMutation = useMutation({
    mutationFn: () => notificationService.markAllAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const notifications = pagedData?.data ?? [];
  const pagination = pagedData?.pagination ?? { page: 0, pageSize: 10, total: 0 };
  const totalItems = pagination.total;
  const totalPages = Math.ceil(totalItems / pageSize) || 1;

  // Category mapping helper
  const mapTypeToCategory = (type: string): NotificationCategory => {
    const t = (type || '').toUpperCase();
    if (t.startsWith('INCIDENT_') || t === 'STATUS_CHANGED') return 'INCIDENTS';
    if (t.includes('SECURITY') || t.includes('CRITICAL') || t.includes('VULNERABILITY')) return 'SECURITY';
    if (t.includes('SYSTEM') || t.includes('SERVER') || t.includes('MAINTENANCE')) return 'SYSTEM';
    if (t.includes('POLICY') || t.includes('COMPLIANCE')) return 'POLICY';
    return 'OTHER';
  };

  // Filter notifications by selected category
  const filteredNotifications = notifications.filter((notif) => {
    if (activeCategory === 'ALL') return true;
    return mapTypeToCategory(notif.type) === activeCategory;
  });

  // Category counts for badges
  const categoryCounts: Record<NotificationCategory, number> = {
    ALL: notifications.length,
    INCIDENTS: notifications.filter((n) => mapTypeToCategory(n.type) === 'INCIDENTS').length,
    SECURITY: notifications.filter((n) => mapTypeToCategory(n.type) === 'SECURITY').length,
    SYSTEM: notifications.filter((n) => mapTypeToCategory(n.type) === 'SYSTEM').length,
    POLICY: notifications.filter((n) => mapTypeToCategory(n.type) === 'POLICY').length,
    OTHER: notifications.filter((n) => mapTypeToCategory(n.type) === 'OTHER').length,
  };

  const handleNotificationClick = (notif: Notification) => {
    if (!notif.read) {
      markAsReadMutation.mutate(notif.id);
    }
    const incidentId = notif.incidentId || notif.metadata?.incidentId;
    if (incidentId) {
      navigate(`/incidents/${incidentId}`);
    }
  };

  const getNotificationIcon = (type: string) => {
    const t = (type || '').toUpperCase();
    if (t === 'INCIDENT_CREATED') {
      return (
        <div className="w-10 h-10 rounded-xl bg-amber-500/10 text-amber-400 border border-amber-500/20 flex items-center justify-center shrink-0">
          <AlertTriangle size={18} />
        </div>
      );
    }
    if (t === 'INCIDENT_ASSIGNED' || t === 'INCIDENT_REASSIGNED') {
      return (
        <div className="w-10 h-10 rounded-xl bg-primary/10 text-primary border border-primary/20 flex items-center justify-center shrink-0">
          <Zap size={18} />
        </div>
      );
    }
    if (t === 'STATUS_CHANGED') {
      return (
        <div className="w-10 h-10 rounded-xl bg-sky-500/10 text-sky-400 border border-sky-500/20 flex items-center justify-center shrink-0">
          <Activity size={18} />
        </div>
      );
    }
    if (t === 'INCIDENT_RESOLVED') {
      return (
        <div className="w-10 h-10 rounded-xl bg-emerald-500/10 text-emerald-400 border border-emerald-500/20 flex items-center justify-center shrink-0">
          <CheckCircle2 size={18} />
        </div>
      );
    }
    if (t === 'INCIDENT_CLOSED') {
      return (
        <div className="w-10 h-10 rounded-xl bg-slate-500/10 text-slate-400 border border-slate-500/20 flex items-center justify-center shrink-0">
          <Shield size={18} />
        </div>
      );
    }
    return (
      <div className="w-10 h-10 rounded-xl bg-primary/10 text-primary border border-primary/20 flex items-center justify-center shrink-0">
        <Info size={18} />
      </div>
    );
  };

  const formatNotificationTime = (dateStr: string) => {
    try {
      const date = new Date(dateStr);
      return {
        relative: formatDistanceToNow(date, { addSuffix: true }),
        absolute: format(date, 'MMM d, yyyy · h:mm a'),
      };
    } catch {
      return { relative: 'Recently', absolute: dateStr };
    }
  };

  const categories: NotificationCategory[] = ['ALL', 'INCIDENTS', 'SECURITY', 'SYSTEM', 'POLICY', 'OTHER'];

  return (
    <div className="p-6 space-y-6 max-w-7xl mx-auto">
      {/* Header */}
      <PageHeader
        title="All Notifications"
        subtitle="Real-time security alerts, incident updates, and platform events"
        icon={<Bell size={22} />}
        actions={
          <div className="flex items-center gap-2">
            <button
              onClick={() => refetch()}
              disabled={isFetching}
              className="flex items-center gap-2 px-3.5 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm font-semibold rounded-lg transition-all"
              title="Refresh notifications"
            >
              <RotateCw size={14} className={cn('transition-transform', isFetching && 'animate-spin text-primary')} />
              <span>Refresh</span>
            </button>

            <button
              onClick={() => markAllAsReadMutation.mutate()}
              disabled={unreadCount === 0 || markAllAsReadMutation.isPending}
              className="flex items-center gap-2 px-4 py-2 bg-primary hover:brightness-110 disabled:opacity-50 disabled:cursor-not-allowed text-white text-sm font-bold rounded-lg transition-all shadow-md active:scale-95"
            >
              <CheckCheck size={16} />
              <span>Mark all as read</span>
            </button>
          </div>
        }
      />

      {/* Filter and Control Bar */}
      <div className="bg-surface-container border border-outline-variant/30 rounded-xl p-4 flex flex-col md:flex-row md:items-center justify-between gap-4">
        {/* Category Tabs */}
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 md:pb-0 scrollbar-none">
          {categories.map((cat) => {
            const count = categoryCounts[cat];
            const isActive = activeCategory === cat;
            return (
              <button
                key={cat}
                onClick={() => setActiveCategory(cat)}
                className={cn(
                  'flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-bold transition-all shrink-0',
                  isActive
                    ? 'bg-primary text-white shadow-sm'
                    : 'text-on-surface-variant hover:text-on-surface hover:bg-surface-container-high border border-outline-variant/20'
                )}
              >
                <span>{cat}</span>
                <span
                  className={cn(
                    'px-1.5 py-0.2 rounded-full text-[10px] font-mono',
                    isActive ? 'bg-white/20 text-white' : 'bg-surface-container-highest text-on-surface-variant'
                  )}
                >
                  {count}
                </span>
              </button>
            );
          })}
        </div>

        {/* Unread Filter Toggle */}
        <div className="flex items-center gap-2 shrink-0 self-end md:self-auto">
          <button
            onClick={() => {
              setUnreadOnly(!unreadOnly);
              setPage(0);
            }}
            className={cn(
              'flex items-center gap-2 px-3 py-1.5 rounded-lg text-xs font-bold transition-all border',
              unreadOnly
                ? 'bg-primary/10 border-primary text-primary'
                : 'border-outline-variant/30 text-on-surface-variant hover:bg-surface-container-high'
            )}
          >
            <Filter size={13} />
            <span>Unread Only</span>
            {unreadCount > 0 && (
              <span className="w-4 h-4 rounded-full bg-primary text-white text-[10px] flex items-center justify-center font-mono">
                {unreadCount > 99 ? '99+' : unreadCount}
              </span>
            )}
          </button>
        </div>
      </div>

      {/* Notifications Content */}
      <div className="space-y-3">
        {isLoading ? (
          <div className="p-12 text-center bg-surface-container border border-outline-variant/20 rounded-2xl">
            <div className="w-10 h-10 border-3 border-primary border-t-transparent rounded-full animate-spin mx-auto mb-3" />
            <p className="text-sm font-semibold text-on-surface-variant">Loading notifications...</p>
          </div>
        ) : isError ? (
          <div className="p-8 text-center bg-error/5 border border-error/20 rounded-2xl space-y-3">
            <AlertTriangle size={32} className="text-error mx-auto" />
            <h3 className="font-bold text-on-surface">Unable to load notifications</h3>
            <p className="text-xs text-on-surface-variant max-w-sm mx-auto">
              We encountered an issue communicating with the notification service. Please try again.
            </p>
            <button
              onClick={() => refetch()}
              className="px-4 py-2 bg-primary text-white text-xs font-bold rounded-lg hover:brightness-110 transition-all"
            >
              Retry
            </button>
          </div>
        ) : filteredNotifications.length === 0 ? (
          <div className="p-16 text-center bg-surface-container border border-outline-variant/20 rounded-2xl space-y-3">
            <div className="w-16 h-16 rounded-2xl bg-surface-container-highest flex items-center justify-center mx-auto text-on-surface-variant/40">
              <Bell size={32} />
            </div>
            <h3 className="font-bold text-lg text-on-surface">No notifications</h3>
            <p className="text-sm text-on-surface-variant max-w-sm mx-auto">
              You're all caught up! No {activeCategory !== 'ALL' ? activeCategory.toLowerCase() : ''} notifications{' '}
              {unreadOnly ? 'marked as unread' : 'to display'}.
            </p>
          </div>
        ) : (
          filteredNotifications.map((notif) => {
            const time = formatNotificationTime(notif.createdAt);
            const incidentId = notif.incidentId || notif.metadata?.incidentId;

            return (
              <div
                key={notif.id}
                onClick={() => handleNotificationClick(notif)}
                className={cn(
                  'group p-4 rounded-xl border transition-all cursor-pointer flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4',
                  !notif.read
                    ? 'bg-primary/[0.03] border-primary/30 hover:border-primary/50 shadow-sm'
                    : 'bg-surface-container border-outline-variant/20 hover:border-outline-variant/40 hover:bg-surface-container-high/40'
                )}
              >
                <div className="flex items-start gap-3.5 flex-1 min-w-0">
                  {getNotificationIcon(notif.type)}

                  <div className="flex-1 min-w-0 space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <h4 className={cn('text-sm font-semibold truncate', !notif.read ? 'text-on-surface font-bold' : 'text-on-surface/90')}>
                        {notif.title}
                      </h4>
                      {incidentId && (
                        <span className="inline-flex items-center gap-1 font-mono text-[11px] font-bold text-primary px-2 py-0.5 rounded bg-primary/10 border border-primary/20">
                          #{incidentId}
                          <ExternalLink size={10} />
                        </span>
                      )}
                      <span className="text-[10px] uppercase font-bold tracking-wider px-1.5 py-0.5 rounded bg-surface-container-highest text-on-surface-variant/70 border border-outline-variant/20">
                        {mapTypeToCategory(notif.type)}
                      </span>
                    </div>

                    <p className="text-xs text-on-surface-variant leading-relaxed line-clamp-2">
                      {notif.message}
                    </p>

                    <div className="flex items-center gap-3 pt-0.5 text-[11px] text-on-surface-variant/60 font-mono">
                      <span className="flex items-center gap-1">
                        <Clock size={11} />
                        {time.relative}
                      </span>
                      <span>•</span>
                      <span title={time.absolute}>{time.absolute}</span>
                    </div>
                  </div>
                </div>

                {/* Status & Quick Action */}
                <div className="flex items-center gap-3 self-end sm:self-center shrink-0">
                  {!notif.read ? (
                    <div className="flex items-center gap-2">
                      <span className="flex items-center gap-1.5 text-xs font-bold text-primary">
                        <span className="w-2 h-2 rounded-full bg-primary animate-pulse" />
                        Unread
                      </span>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          markAsReadMutation.mutate(notif.id);
                        }}
                        className="px-2.5 py-1 text-[11px] font-semibold text-primary hover:bg-primary/10 border border-primary/30 rounded-lg transition-colors"
                        title="Mark as read"
                      >
                        Mark as read
                      </button>
                    </div>
                  ) : (
                    <span className="text-xs text-on-surface-variant/50 flex items-center gap-1">
                      <CheckCircle2 size={13} />
                      Read
                    </span>
                  )}
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Pagination Controls */}
      {totalItems > pageSize && (
        <div className="bg-surface-container border border-outline-variant/20 rounded-xl px-5 py-3.5 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-on-surface-variant">
          <div>
            Showing <span className="font-semibold text-on-surface">{page * pageSize + 1}</span> to{' '}
            <span className="font-semibold text-on-surface">
              {Math.min((page + 1) * pageSize, totalItems)}
            </span>{' '}
            of <span className="font-semibold text-on-surface">{totalItems}</span> notifications
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={() => setPage(Math.max(0, page - 1))}
              disabled={page === 0}
              className="flex items-center gap-1 px-3 py-1.5 rounded-lg border border-outline-variant/30 hover:bg-surface-container-high disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
            >
              <ChevronLeft size={14} />
              <span>Previous</span>
            </button>

            <span className="px-2 font-mono font-semibold">
              Page {page + 1} of {totalPages}
            </span>

            <button
              onClick={() => setPage(Math.min(totalPages - 1, page + 1))}
              disabled={page >= totalPages - 1}
              className="flex items-center gap-1 px-3 py-1.5 rounded-lg border border-outline-variant/30 hover:bg-surface-container-high disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
            >
              <span>Next</span>
              <ChevronRight size={14} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
