import { toast } from 'vue-sonner'
import {
  archiveDocument,
  restoreDocument,
  duplicateDocument,
  favoriteDocument,
  type DocumentResponse,
} from '@/features/documents/documents.api'
import { useWorkspaceStore } from '@/stores/workspace'

export function useDocumentActions() {
  const workspace = useWorkspaceStore()

  async function favorite(doc: DocumentResponse) {
    const previous = doc.favorite
    doc.favorite = !doc.favorite // optimistic
    try {
      const { favorite } = await favoriteDocument(doc.id)
      doc.favorite = favorite // reconcile with server truth
      toast.success(favorite ? 'Added to favorites' : 'Removed from favorites')
    } catch (err) {
      doc.favorite = previous
      toast.error(err instanceof Error ? err.message : 'Could not update favorite')
    }
  }

  async function archive(doc: DocumentResponse) {
    try {
      const updated = await archiveDocument(doc.id)
      doc.status = updated.status
      toast.success('Document archived')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not archive')
    }
  }

  async function restore(doc: DocumentResponse) {
    try {
      const updated = await restoreDocument(doc.id)
      doc.status = updated.status
      toast.success('Document restored')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not restore')
    }
  }

  async function duplicate(doc: DocumentResponse) {
    try {
      await duplicateDocument(doc.id)
      await workspace.refreshContents()
      toast.success('Document duplicated')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not duplicate')
    }
  }

  return { favorite, archive, restore, duplicate }
}
