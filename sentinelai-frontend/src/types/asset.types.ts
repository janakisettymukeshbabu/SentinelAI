export type AssetType = 'server' | 'workstation' | 'network_device' | 'cloud_resource' | 'mobile' | 'iot' | 'application' | 'database';
export type AssetStatus = 'active' | 'inactive' | 'maintenance' | 'decommissioned' | 'unknown';
export type AssetRiskLevel = 'critical' | 'high' | 'medium' | 'low';

export interface Asset {
  id: string;
  name: string;
  type: AssetType;
  status: AssetStatus;
  ipAddress?: string;
  macAddress?: string;
  hostname?: string;
  os?: string;
  osVersion?: string;
  owner?: string;
  department?: string;
  location?: string;
  criticality: AssetRiskLevel;
  tags: string[];
  vulnerabilities: number;
  openIncidents: number;
  lastSeen: string;
  firstDiscovered: string;
  updatedAt: string;
  complianceStatus?: 'compliant' | 'non_compliant' | 'partial' | 'unknown';
  patchLevel?: number;
  softwareInventory?: SoftwareItem[];
  networkPorts?: NetworkPort[];
  relationships?: AssetRelationship[];
}

export interface SoftwareItem {
  name: string;
  version: string;
  vendor: string;
  licenseStatus: 'licensed' | 'unlicensed' | 'expired' | 'unknown';
  vulnerabilities: number;
  installedAt?: string;
}

export interface NetworkPort {
  port: number;
  protocol: 'TCP' | 'UDP';
  service?: string;
  state: 'open' | 'closed' | 'filtered';
}

export interface AssetRelationship {
  relatedAssetId: string;
  relatedAssetName: string;
  relationshipType: 'depends_on' | 'connected_to' | 'part_of' | 'manages';
}

export interface AssetStats {
  total: number;
  active: number;
  atRisk: number;
  critical: number;
  withVulnerabilities: number;
  discovered24h: number;
  byType: Record<AssetType, number>;
}
