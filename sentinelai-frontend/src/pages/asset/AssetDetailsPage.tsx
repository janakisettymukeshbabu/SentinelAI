import { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import {
  ArrowLeft, X, RefreshCw, Server, Monitor, Network, Cloud, Wifi, Cpu,
  Package, Database, Shield, AlertTriangle, CheckCircle, Clock, Tag,
  Layers, HardDrive, Globe, Info, Activity, FileText
} from 'lucide-react';
import { assetService } from '@/services/asset.service';
import { vulnerabilityService } from '@/services/vulnerability.service';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { Asset } from '@/types/asset.types';
import { cn } from '@/lib/utils';
import { format, formatDistanceToNow } from 'date-fns';

type TabType = 'overview' | 'vulnerabilities' | 'compliance' | 'history';

const getAssetIcon = (type?: string) => {
  switch (type?.toLowerCase()) {
    case 'server': return <Server className="text-primary" size={26} />;
    case 'workstation': return <Monitor className="text-cyan-400" size={26} />;
    case 'network_device': return <Network className="text-amber-400" size={26} />;
    case 'cloud_resource': return <Cloud className="text-purple-400" size={26} />;
    case 'mobile': return <Wifi className="text-emerald-400" size={26} />;
    case 'iot': return <Cpu className="text-rose-400" size={26} />;
    case 'application': return <Package className="text-indigo-400" size={26} />;
    case 'database': return <Database className="text-pink-400" size={26} />;
    default: return <Server className="text-primary" size={26} />;
  }
};

const criticalityVariant = (c?: string) => {
  switch (c?.toLowerCase()) {
    case 'critical': return 'critical';
    case 'high': return 'high';
    case 'medium': return 'medium';
    case 'low': return 'low';
    default: return 'default';
  }
};

const statusVariant = (s?: string) => {
  switch (s?.toLowerCase()) {
    case 'active': return 'success';
    case 'inactive': return 'default';
    case 'maintenance': return 'warning';
    case 'decommissioned': return 'default';
    default: return 'default';
  }
};

const complianceVariant = (c?: string) => {
  switch (c?.toLowerCase()) {
    case 'compliant': return 'success';
    case 'non_compliant': return 'critical';
    case 'partial': return 'warning';
    default: return 'default';
  }
};

const formatSafeDate = (d?: string) => {
  if (!d) return 'N/A';
  try {
    const parsed = new Date(d);
    if (isNaN(parsed.getTime())) return d;
    return format(parsed, 'MMM d, yyyy • h:mm a');
  } catch {
    return d;
  }
};

const formatRelativeTime = (d?: string) => {
  if (!d) return 'N/A';
  try {
    const parsed = new Date(d);
    if (isNaN(parsed.getTime())) return d;
    return formatDistanceToNow(parsed, { addSuffix: true });
  } catch {
    return d;
  }
};

export default function AssetDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [activeTab, setActiveTab] = useState<TabType>('overview');

  // Independent cache per asset ID as required
  const {
    data: asset,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['asset', id],
    queryFn: () => assetService.getAssetById(id!),
    enabled: !!id,
  });

  // Query real vulnerabilities for this specific asset if asset exists
  const { data: vulnData, isLoading: vulnsLoading } = useQuery({
    queryKey: ['vulnerabilities', 'asset', id],
    queryFn: () => vulnerabilityService.getVulnerabilities({ affectedAsset: id }),
    enabled: !!id && activeTab === 'vulnerabilities',
  });

  const vulnerabilities = vulnData?.data || [];

  const handleRefresh = () => {
    queryClient.invalidateQueries({ queryKey: ['asset', id] });
    refetch();
  };

  // Loading State
  if (isLoading) {
    return (
      <div className="p-6 max-w-7xl mx-auto space-y-6">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate('/assets')}
            className="flex items-center gap-1 text-sm font-semibold text-on-surface-variant hover:text-primary transition-colors"
          >
            <ArrowLeft size={16} /> Back to Assets
          </button>
        </div>
        <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-12 text-center flex flex-col items-center justify-center min-h-[360px]">
          <div className="w-12 h-12 rounded-xl bg-primary/10 flex items-center justify-center animate-spin text-primary mb-4">
            <RefreshCw size={24} />
          </div>
          <h3 className="text-lg font-bold text-on-surface">Loading asset details...</h3>
          <p className="text-sm text-on-surface-variant mt-1">Retrieving asset data from database</p>
        </div>
      </div>
    );
  }

  // 404 Not Found or Error State
  if (isError || !asset) {
    const isNotFound = (error as any)?.response?.status === 404 || !asset;
    return (
      <div className="p-6 max-w-7xl mx-auto space-y-6">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate('/assets')}
            className="flex items-center gap-1 text-sm font-semibold text-on-surface-variant hover:text-primary transition-colors"
          >
            <ArrowLeft size={16} /> Back to Assets
          </button>
        </div>
        <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-12 text-center flex flex-col items-center justify-center min-h-[360px]">
          <div className="w-14 h-14 rounded-2xl bg-error/10 text-error flex items-center justify-center mb-4">
            <AlertTriangle size={28} />
          </div>
          <h2 className="text-xl font-bold text-on-surface">
            {isNotFound ? 'Asset not found.' : 'Unable to load asset details.'}
          </h2>
          <p className="text-sm text-on-surface-variant max-w-md mt-2">
            {isNotFound
              ? `The asset with ID "${id}" does not exist or has been decommissioned.`
              : 'An error occurred while connecting to the asset service. Please try again.'}
          </p>
          <div className="flex items-center gap-3 mt-6">
            {!isNotFound && (
              <button
                onClick={handleRefresh}
                className="px-4 py-2 bg-primary text-white rounded-xl text-sm font-bold hover:brightness-110 transition-all flex items-center gap-2"
              >
                <RefreshCw size={14} /> Retry
              </button>
            )}
            <button
              onClick={() => navigate('/assets')}
              className="px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface rounded-xl text-sm font-semibold transition-all"
            >
              Back to Assets
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="p-6 max-w-7xl mx-auto space-y-6">
      {/* Navigation & Header Actions */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate('/assets')}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-outline-variant/30 bg-surface-container hover:bg-surface-container-high text-on-surface text-xs font-semibold transition-colors"
          >
            <ArrowLeft size={14} /> Back to Assets
          </button>
          <span className="text-on-surface-variant/40">/</span>
          <span className="text-xs font-mono text-on-surface-variant">{asset.id}</span>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleRefresh}
            disabled={isFetching}
            title="Refresh asset details"
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-outline-variant/30 bg-surface-container hover:bg-surface-container-high text-on-surface text-xs font-semibold transition-all"
          >
            <RefreshCw size={13} className={cn(isFetching && "animate-spin text-primary")} />
            <span>Refresh</span>
          </button>
          <button
            onClick={() => navigate('/assets')}
            title="Close details"
            className="w-8 h-8 rounded-lg border border-outline-variant/30 bg-surface-container hover:bg-surface-container-high flex items-center justify-center text-on-surface-variant hover:text-on-surface transition-colors"
          >
            <X size={16} />
          </button>
        </div>
      </div>

      {/* Asset Hero Card */}
      <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6 shadow-sm">
        <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-16 h-16 rounded-2xl bg-surface-container-high border border-outline-variant/30 flex items-center justify-center shadow-inner flex-shrink-0">
              {getAssetIcon(asset.type)}
            </div>
            <div>
              <div className="flex items-center gap-2.5 flex-wrap">
                <h1 className="text-xl md:text-2xl font-bold text-on-surface leading-tight">
                  {asset.name}
                </h1>
                <StatusBadge variant={statusVariant(asset.status)} label={asset.status || 'unknown'} size="sm" />
              </div>
              <p className="text-xs text-on-surface-variant font-medium mt-1 flex items-center gap-2 flex-wrap">
                <span className="capitalize">{asset.type?.replace(/_/g, ' ') || 'Asset'}</span>
                {asset.ipAddress && (
                  <>
                    <span className="text-on-surface-variant/40">•</span>
                    <span className="font-mono text-primary font-semibold">IP: {asset.ipAddress}</span>
                  </>
                )}
                {asset.hostname && (
                  <>
                    <span className="text-on-surface-variant/40">•</span>
                    <span className="font-mono text-on-surface-variant">Host: {asset.hostname}</span>
                  </>
                )}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 self-end md:self-auto">
            <span className="text-[11px] font-mono text-on-surface-variant/70 bg-surface-container-high px-2.5 py-1 rounded-lg border border-outline-variant/20">
              ID: {asset.id}
            </span>
          </div>
        </div>

        {/* Quick KPI Row */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mt-6 pt-6 border-t border-outline-variant/20">
          <div className="bg-surface-container-high/50 rounded-xl p-3 border border-outline-variant/20">
            <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Criticality</p>
            <div className="mt-1">
              <StatusBadge variant={criticalityVariant(asset.criticality)} label={asset.criticality || 'medium'} size="sm" dot />
            </div>
          </div>

          <div className="bg-surface-container-high/50 rounded-xl p-3 border border-outline-variant/20">
            <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Last Seen</p>
            <p className="text-xs font-semibold text-on-surface mt-1 truncate" title={formatSafeDate(asset.lastSeen)}>
              {formatRelativeTime(asset.lastSeen)}
            </p>
          </div>

          <div className="bg-surface-container-high/50 rounded-xl p-3 border border-outline-variant/20">
            <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Compliance</p>
            <div className="mt-1">
              <StatusBadge
                variant={complianceVariant(asset.complianceStatus)}
                label={asset.complianceStatus ? asset.complianceStatus.replace(/_/g, ' ') : 'UNKNOWN'}
                size="sm"
              />
            </div>
          </div>

          <div className="bg-surface-container-high/50 rounded-xl p-3 border border-outline-variant/20">
            <p className="text-[10px] font-bold uppercase tracking-wider text-on-surface-variant">Vulnerabilities</p>
            <p className={cn(
              "text-base font-bold font-mono mt-0.5",
              (asset.vulnerabilities || 0) > 0 ? "text-error" : "text-emerald-400"
            )}>
              {asset.vulnerabilities ?? 0}
            </p>
          </div>
        </div>
      </div>

      {/* Tabs Navigation */}
      <div className="flex border-b border-outline-variant/30 gap-1 overflow-x-auto">
        {(['overview', 'vulnerabilities', 'compliance', 'history'] as TabType[]).map((tab) => (
          <button
            key={tab}
            onClick={() => setActiveTab(tab)}
            className={cn(
              "px-4 py-2.5 text-xs font-bold capitalize transition-all border-b-2 -mb-px whitespace-nowrap",
              activeTab === tab
                ? "border-primary text-primary bg-primary/5"
                : "border-transparent text-on-surface-variant hover:text-on-surface hover:bg-surface-container-high/40"
            )}
          >
            {tab}
            {tab === 'vulnerabilities' && (asset.vulnerabilities ?? 0) > 0 && (
              <span className="ml-1.5 px-1.5 py-0.2 text-[10px] rounded-full bg-error/10 text-error font-mono">
                {asset.vulnerabilities}
              </span>
            )}
          </button>
        ))}
      </div>

      {/* Tab Contents */}
      <div className="space-y-6">
        {/* OVERVIEW TAB */}
        {activeTab === 'overview' && (
          <div className="space-y-6">
            {/* Basic Information */}
            <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
              <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
                <Info size={16} className="text-primary" /> Basic Information
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-y-4 gap-x-6 text-xs">
                <div>
                  <span className="text-on-surface-variant font-medium block">Asset Name</span>
                  <span className="text-on-surface font-semibold text-[13px]">{asset.name || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Type</span>
                  <span className="text-on-surface font-semibold capitalize">{asset.type?.replace(/_/g, ' ') || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Status</span>
                  <span className="text-on-surface font-semibold capitalize">{asset.status || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">IP Address</span>
                  <span className="font-mono text-on-surface font-semibold">{asset.ipAddress || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Hostname</span>
                  <span className="font-mono text-on-surface">{asset.hostname || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">MAC Address</span>
                  <span className="font-mono text-on-surface">{asset.macAddress || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Criticality</span>
                  <span className="text-on-surface font-semibold uppercase">{asset.criticality || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Patch Level</span>
                  <span className="font-mono text-on-surface">
                    {asset.patchLevel !== undefined && asset.patchLevel !== null ? `${asset.patchLevel}%` : 'N/A'}
                  </span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Open Incidents</span>
                  <span className="font-mono text-on-surface">{asset.openIncidents ?? 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Last Seen</span>
                  <span className="text-on-surface">{formatSafeDate(asset.lastSeen)}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">First Discovered</span>
                  <span className="text-on-surface">{formatSafeDate(asset.firstDiscovered)}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Last Updated</span>
                  <span className="text-on-surface">{formatSafeDate(asset.updatedAt)}</span>
                </div>
              </div>
            </div>

            {/* System & Ownership */}
            <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
              <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
                <Layers size={16} className="text-tertiary" /> System & Ownership
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-y-4 gap-x-6 text-xs">
                <div>
                  <span className="text-on-surface-variant font-medium block">Owner</span>
                  <span className="text-on-surface font-semibold">{asset.owner || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Department</span>
                  <span className="text-on-surface">{asset.department || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Physical Location</span>
                  <span className="text-on-surface">{asset.location || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">Operating System</span>
                  <span className="text-on-surface">{asset.os || 'N/A'}</span>
                </div>
                <div>
                  <span className="text-on-surface-variant font-medium block">OS Version</span>
                  <span className="text-on-surface font-mono">{asset.osVersion || 'N/A'}</span>
                </div>
              </div>
            </div>

            {/* Tags */}
            <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
              <h3 className="text-sm font-bold text-on-surface mb-3 flex items-center gap-2">
                <Tag size={16} className="text-primary" /> Tags
              </h3>
              {asset.tags && asset.tags.length > 0 ? (
                <div className="flex flex-wrap gap-2">
                  {asset.tags.map((t, idx) => (
                    <span
                      key={idx}
                      className="px-2.5 py-1 text-xs font-mono rounded-lg bg-surface-container-high text-primary border border-primary/20"
                    >
                      {t}
                    </span>
                  ))}
                </div>
              ) : (
                <p className="text-xs text-on-surface-variant">N/A</p>
              )}
            </div>

            {/* Network Ports (only if present in backend) */}
            {asset.networkPorts && asset.networkPorts.length > 0 && (
              <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
                <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
                  <Globe size={16} className="text-cyan-400" /> Network Ports
                </h3>
                <div className="overflow-x-auto">
                  <table className="w-full text-xs">
                    <thead>
                      <tr className="border-b border-outline-variant/20 text-on-surface-variant text-left">
                        <th className="pb-2 font-bold">Port</th>
                        <th className="pb-2 font-bold">Protocol</th>
                        <th className="pb-2 font-bold">Service</th>
                        <th className="pb-2 font-bold">State</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-outline-variant/10">
                      {asset.networkPorts.map((p, i) => (
                        <tr key={i} className="py-2">
                          <td className="py-2 font-mono font-bold text-on-surface">{p.port}</td>
                          <td className="py-2 font-mono text-on-surface-variant">{p.protocol}</td>
                          <td className="py-2 text-on-surface">{p.service || 'N/A'}</td>
                          <td className="py-2">
                            <span className={cn(
                              "px-2 py-0.5 rounded text-[10px] font-bold uppercase",
                              p.state === 'open' ? 'bg-emerald-400/10 text-emerald-400' : 'bg-surface-container-highest text-on-surface-variant'
                            )}>
                              {p.state}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}

            {/* Software Inventory (only if present in backend) */}
            {asset.softwareInventory && asset.softwareInventory.length > 0 && (
              <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
                <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
                  <HardDrive size={16} className="text-purple-400" /> Software Inventory
                </h3>
                <div className="overflow-x-auto">
                  <table className="w-full text-xs">
                    <thead>
                      <tr className="border-b border-outline-variant/20 text-on-surface-variant text-left">
                        <th className="pb-2 font-bold">Package / Application</th>
                        <th className="pb-2 font-bold">Version</th>
                        <th className="pb-2 font-bold">Vendor</th>
                        <th className="pb-2 font-bold">License</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-outline-variant/10">
                      {asset.softwareInventory.map((s, i) => (
                        <tr key={i} className="py-2">
                          <td className="py-2 font-semibold text-on-surface">{s.name}</td>
                          <td className="py-2 font-mono text-on-surface-variant">{s.version || 'N/A'}</td>
                          <td className="py-2 text-on-surface-variant">{s.vendor || 'N/A'}</td>
                          <td className="py-2 capitalize">{s.licenseStatus || 'N/A'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        )}

        {/* VULNERABILITIES TAB */}
        {activeTab === 'vulnerabilities' && (
          <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
            <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
              <AlertTriangle size={16} className="text-error" /> Asset Vulnerabilities
            </h3>

            {vulnsLoading ? (
              <div className="p-8 text-center text-on-surface-variant flex items-center justify-center gap-2">
                <RefreshCw size={16} className="animate-spin text-primary" />
                <span className="text-xs">Checking vulnerabilities for this asset...</span>
              </div>
            ) : vulnerabilities.length > 0 ? (
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead>
                    <tr className="border-b border-outline-variant/20 text-on-surface-variant">
                      <th className="pb-2 font-bold">Vulnerability ID</th>
                      <th className="pb-2 font-bold">CVE</th>
                      <th className="pb-2 font-bold">Title</th>
                      <th className="pb-2 font-bold">Severity</th>
                      <th className="pb-2 font-bold">CVSS</th>
                      <th className="pb-2 font-bold">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-outline-variant/10">
                    {vulnerabilities.map((v) => (
                      <tr
                        key={v.id}
                        onClick={() => navigate(`/vulnerabilities/${v.id}`)}
                        className="hover:bg-surface-container-high/40 transition-colors cursor-pointer group"
                        title="Click to view vulnerability details"
                      >
                        <td className="py-2.5 font-mono font-bold text-primary group-hover:underline">{v.id}</td>
                        <td className="py-2.5 font-mono text-on-surface-variant">{v.cveId || 'N/A'}</td>
                        <td className="py-2.5 font-medium text-on-surface max-w-xs truncate">{v.title}</td>
                        <td className="py-2.5">
                          <StatusBadge variant={criticalityVariant(v.severity)} label={v.severity} size="sm" dot />
                        </td>
                        <td className="py-2.5 font-mono font-bold">
                          {v.cvssScore !== undefined && v.cvssScore !== null ? v.cvssScore.toFixed(1) : 'N/A'}
                        </td>
                        <td className="py-2.5">
                          <StatusBadge
                            variant={v.status === 'remediated' ? 'success' : v.status === 'in_remediation' ? 'info' : 'warning'}
                            label={v.status.replace(/_/g, ' ')}
                            size="sm"
                          />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="p-10 text-center text-on-surface-variant">
                <Shield size={32} className="mx-auto mb-2 opacity-40 text-emerald-400" />
                <p className="text-xs font-bold text-on-surface">No vulnerability details are available for this asset.</p>
                <p className="text-[11px] text-on-surface-variant/70 mt-0.5">
                  No active CVEs or security advisories are currently linked to this asset.
                </p>
              </div>
            )}
          </div>
        )}

        {/* COMPLIANCE TAB */}
        {activeTab === 'compliance' && (
          <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
            <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
              <Shield size={16} className="text-emerald-400" /> Compliance Status
            </h3>

            {asset.complianceStatus ? (
              <div className="space-y-4">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div className="p-4 rounded-xl bg-surface-container-high/50 border border-outline-variant/20">
                    <p className="text-xs text-on-surface-variant font-medium">Compliance Evaluation</p>
                    <div className="mt-2">
                      <StatusBadge
                        variant={complianceVariant(asset.complianceStatus)}
                        label={asset.complianceStatus.replace(/_/g, ' ')}
                        size="md"
                        dot
                      />
                    </div>
                  </div>
                  <div className="p-4 rounded-xl bg-surface-container-high/50 border border-outline-variant/20">
                    <p className="text-xs text-on-surface-variant font-medium">Patch Level</p>
                    <div className="flex items-center gap-3 mt-2">
                      <div className="flex-1 h-2 bg-surface-container-highest rounded-full overflow-hidden">
                        <div
                          className={cn(
                            'h-full rounded-full',
                            (asset.patchLevel ?? 100) >= 90 ? 'bg-emerald-400' : 'bg-amber-400'
                          )}
                          style={{ width: `${asset.patchLevel ?? 100}%` }}
                        />
                      </div>
                      <span className="text-xs font-mono font-bold text-on-surface">{asset.patchLevel ?? 100}%</span>
                    </div>
                  </div>
                </div>
              </div>
            ) : (
              <div className="p-10 text-center text-on-surface-variant">
                <Shield size={32} className="mx-auto mb-2 opacity-40 text-on-surface-variant" />
                <p className="text-xs font-bold text-on-surface">No compliance information is available for this asset.</p>
                <p className="text-[11px] text-on-surface-variant/70 mt-0.5">
                  This asset has not been evaluated against enterprise compliance frameworks yet.
                </p>
              </div>
            )}
          </div>
        )}

        {/* HISTORY TAB */}
        {activeTab === 'history' && (
          <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-6">
            <h3 className="text-sm font-bold text-on-surface mb-4 flex items-center gap-2">
              <Activity size={16} className="text-secondary" /> Asset History
            </h3>
            {/* As verified, the backend does not provide an asset-specific history API. Showing clean empty state per rule #3. */}
            <div className="p-10 text-center text-on-surface-variant">
              <Clock size={32} className="mx-auto mb-2 opacity-40 text-on-surface-variant" />
              <p className="text-xs font-bold text-on-surface">No history is available for this asset.</p>
              <p className="text-[11px] text-on-surface-variant/70 mt-0.5">
                Audit history logs are not maintained for this individual asset.
              </p>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
