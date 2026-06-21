import { defineStore } from 'pinia'
import { listWorkspaces, createWorkspace, type WorkspaceResponse } from '@/features/workspaces/workspaces.api'
import {
  listDocuments,
  listFolders,
  createDocument,
  type DocumentResponse,
  type FolderResponse,
} from '@/features/documents/documents.api'

const ACTIVE_KEY = 'dochub.activeWorkspaceId'

interface WorkspaceState {
  activeWorkspaceId: string | null
  workspaces: WorkspaceResponse[]
  documents: DocumentResponse[]
  folders: FolderResponse[]
  loading: boolean
  loaded: boolean
  error: string | null
}

export const useWorkspaceStore = defineStore('workspace', {
  state: (): WorkspaceState => ({
    activeWorkspaceId: localStorage.getItem(ACTIVE_KEY),
    workspaces: [],
    documents: [],
    folders: [],
    loading: false,
    loaded: false,
    error: null,
  }),
  getters: {
    activeWorkspace: (state) =>
      state.workspaces.find((w) => w.id === state.activeWorkspaceId) ?? state.workspaces[0] ?? null,
    activeDocuments: (state) => state.documents.filter((d) => d.status === 'ACTIVE'),
    archivedDocuments: (state) => state.documents.filter((d) => d.status === 'ARCHIVED'),
    favorites: (state) => state.documents.filter((d) => d.favorite && d.status === 'ACTIVE'),
    recentDocuments(): DocumentResponse[] {
      return [...this.activeDocuments]
        .sort((a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime())
        .slice(0, 8)
    },
  },
  actions: {
    async load(force = false) {
      if (this.loaded && !force) return
      this.loading = true
      this.error = null
      try {
        const response = await listWorkspaces()
        this.workspaces = response.workspaces
        const fallback = response.workspaces[0]?.id ?? null
        const stillExists = this.workspaces.some((w) => w.id === this.activeWorkspaceId)
        this.activeWorkspaceId = stillExists ? this.activeWorkspaceId : fallback
        await this.refreshContents()
        this.loaded = true
      } catch (err) {
        this.error = err instanceof Error ? err.message : 'Failed to load workspaces'
      } finally {
        this.loading = false
      }
    },
    async refreshContents() {
      if (!this.activeWorkspaceId) {
        this.documents = []
        this.folders = []
        return
      }
      const [docs, folders] = await Promise.all([
        listDocuments(this.activeWorkspaceId),
        listFolders(this.activeWorkspaceId),
      ])
      this.documents = docs.documents
      this.folders = folders.folders
    },
    async setActiveWorkspace(id: string) {
      this.activeWorkspaceId = id
      localStorage.setItem(ACTIVE_KEY, id)
      this.loading = true
      try {
        await this.refreshContents()
      } finally {
        this.loading = false
      }
    },
    async createWorkspace(name: string) {
      const workspace = await createWorkspace(name)
      this.workspaces.push(workspace)
      await this.setActiveWorkspace(workspace.id)
      return workspace
    },
    async createDocument(title: string, folderId?: string) {
      if (!this.activeWorkspaceId) throw new Error('No active workspace')
      const doc = await createDocument(this.activeWorkspaceId, title, '', folderId)
      this.documents = [doc, ...this.documents]
      return doc
    },
  },
})
