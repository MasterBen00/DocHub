import { apiGet, apiPost, apiPut, apiUpload } from '@/lib/api/http'

export type DocumentStatus = 'ACTIVE' | 'ARCHIVED' | 'DELETED'

export interface DocumentResponse {
  id: string
  workspaceId: string
  folderId?: string
  title: string
  status: DocumentStatus
  content?: string
  favorite: boolean
  updatedAt: string
}

export interface DocumentListResponse {
  documents: DocumentResponse[]
}

export interface FolderResponse {
  id: string
  workspaceId: string
  parentFolderId?: string
  name: string
  createdAt: string
}

export interface FolderListResponse {
  folders: FolderResponse[]
}

export interface VersionResponse {
  id: string
  versionNumber: number
  title: string
  plainTextSnapshot?: string
  createdAt: string
}

export interface VersionListResponse {
  versions: VersionResponse[]
}

export interface DocumentUpdatePayload {
  title?: string
  content?: string
  folderId?: string
  yjsStateBase64?: string
}

export function listDocuments(workspaceId: string) {
  return apiGet<DocumentListResponse>(`/api/workspaces/${workspaceId}/documents`)
}

export function listFolders(workspaceId: string) {
  return apiGet<FolderListResponse>(`/api/workspaces/${workspaceId}/folders`)
}

export function createFolder(workspaceId: string, name: string, parentFolderId?: string) {
  return apiPost<FolderResponse>(`/api/workspaces/${workspaceId}/folders`, { name, parentFolderId })
}

export function createDocument(workspaceId: string, title: string, content = '', folderId?: string) {
  return apiPost<DocumentResponse>(`/api/workspaces/${workspaceId}/documents`, { title, content, folderId })
}

export function getDocument(documentId: string) {
  return apiGet<DocumentResponse>(`/api/documents/${documentId}`)
}

export function updateDocument(documentId: string, payload: DocumentUpdatePayload) {
  return apiPut<DocumentResponse>(`/api/documents/${documentId}`, payload)
}

export function archiveDocument(documentId: string) {
  return apiPost<DocumentResponse>(`/api/documents/${documentId}/archive`)
}

export function restoreDocument(documentId: string) {
  return apiPost<DocumentResponse>(`/api/documents/${documentId}/restore`)
}

export function duplicateDocument(documentId: string) {
  return apiPost<DocumentResponse>(`/api/documents/${documentId}/duplicate`)
}

export interface FavoriteResponse {
  favorite: boolean
}

/** Toggles the favorite state and returns the new value. */
export function favoriteDocument(documentId: string) {
  return apiPost<FavoriteResponse>(`/api/documents/${documentId}/favorite`)
}

export function listVersions(documentId: string) {
  return apiGet<VersionListResponse>(`/api/documents/${documentId}/versions`)
}

export function restoreVersion(documentId: string, versionId: string) {
  return apiPost<DocumentResponse>(`/api/documents/${documentId}/versions/${versionId}/restore`)
}

export interface ImageUploadResponse {
  url: string
}

export function uploadDocumentImage(documentId: string, file: File) {
  const form = new FormData()
  form.append('file', file)
  return apiUpload<ImageUploadResponse>(`/api/documents/${documentId}/images`, form)
}

export function searchDocuments(workspaceId: string, query: string) {
  return apiGet<DocumentListResponse>(
    `/api/workspaces/${workspaceId}/search?q=${encodeURIComponent(query)}`,
  )
}
