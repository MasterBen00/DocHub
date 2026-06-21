import { apiGet, apiPost } from '@/lib/api/http'

export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'EDITOR' | 'VIEWER'

export interface WorkspaceResponse {
  id: string
  name: string
  slug: string
  role: WorkspaceRole
  createdAt: string
}

export interface WorkspaceListResponse {
  workspaces: WorkspaceResponse[]
}

export interface MemberResponse {
  userId: string
  email: string
  displayName: string
  role: WorkspaceRole
}

export interface MemberListResponse {
  members: MemberResponse[]
}

export interface ActivityResponse {
  id: string
  entityType: string
  entityId: string
  action: string
  metadata?: string
  createdAt: string
}

export interface ActivityListResponse {
  activities: ActivityResponse[]
}

export function listWorkspaces() {
  return apiGet<WorkspaceListResponse>('/api/workspaces')
}

export function createWorkspace(name: string) {
  return apiPost<WorkspaceResponse>('/api/workspaces', { name })
}

export function listMembers(workspaceId: string) {
  return apiGet<MemberListResponse>(`/api/workspaces/${workspaceId}/members`)
}

export function inviteMember(workspaceId: string, email: string, role: WorkspaceRole) {
  return apiPost<MemberResponse>(`/api/workspaces/${workspaceId}/members`, { email, role })
}

export function listActivity(workspaceId: string) {
  return apiGet<ActivityListResponse>(`/api/workspaces/${workspaceId}/activity`)
}
