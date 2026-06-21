<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { PlusIcon, FileTextIcon, StarIcon, FolderIcon, UsersIcon } from '@lucide/vue'
import { toast } from 'vue-sonner'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import DocumentCard from '@/components/documents/DocumentCard.vue'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { useWorkspaceStore } from '@/stores/workspace'
import { useAuthStore } from '@/stores/auth'
import { useDocumentActions } from '@/composables/useDocumentActions'

const workspace = useWorkspaceStore()
const auth = useAuthStore()
const router = useRouter()
const actions = useDocumentActions()

const { loading, error, activeDocuments, favorites, recentDocuments, folders } =
  storeToRefs(workspace)

const greeting = computed(() => {
  const h = new Date().getHours()
  const part = h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening'
  const name = auth.user?.displayName?.split(' ')[0] ?? 'there'
  return `${part}, ${name}`
})

const stats = computed(() => [
  { label: 'Documents', value: activeDocuments.value.length, icon: FileTextIcon },
  { label: 'Favorites', value: favorites.value.length, icon: StarIcon },
  { label: 'Folders', value: folders.value.length, icon: FolderIcon },
  { label: 'Members', value: '—', icon: UsersIcon, to: '/workspace' },
])

async function newDocument() {
  try {
    const doc = await workspace.createDocument('Untitled document')
    toast.success('Document created')
    router.push(`/documents/${doc.id}`)
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not create document')
  }
}
</script>

<template>
  <div class="mx-auto w-full max-w-6xl px-6 py-8 sm:px-8 sm:py-10">
    <PageHeader :eyebrow="workspace.activeWorkspace?.name ?? 'Workspace'" :title="greeting"
      subtitle="Your recent documents and everything you've starred, in one place.">
      <template #actions>
        <Button class="gap-2" @click="newDocument">
          <PlusIcon class="size-4" /> New document
        </Button>
      </template>
    </PageHeader>

    <!-- Stats -->
    <div class="mt-8 grid grid-cols-2 gap-3 sm:grid-cols-4">
      <component
        :is="stat.to ? 'button' : 'div'"
        v-for="stat in stats"
        :key="stat.label"
        class="flex items-center gap-3 rounded-xl border border-border/70 bg-card/50 p-4 text-left transition-colors"
        :class="stat.to ? 'hover:border-border hover:bg-card' : ''"
        @click="stat.to && router.push(stat.to)"
      >
        <span class="grid size-9 place-items-center rounded-lg bg-primary/10 text-primary">
          <component :is="stat.icon" class="size-4.5" />
        </span>
        <span>
          <span class="block text-xl font-semibold leading-none">{{ stat.value }}</span>
          <span class="mt-1 block text-xs text-muted-foreground">{{ stat.label }}</span>
        </span>
      </component>
    </div>

    <ErrorState v-if="error" class="mt-8" :message="error" @retry="workspace.load(true)" />

    <template v-else>
      <!-- Favorites -->
      <section v-if="favorites.length" class="mt-10">
        <h2 class="mb-3 flex items-center gap-2 text-sm font-semibold uppercase tracking-wide text-muted-foreground">
          <StarIcon class="size-4 fill-warning text-warning" /> Favorites
        </h2>
        <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <DocumentCard
            v-for="doc in favorites"
            :key="doc.id"
            :doc="doc"
            @favorite="actions.favorite"
            @archive="actions.archive"
            @restore="actions.restore"
            @duplicate="actions.duplicate"
          />
        </div>
      </section>

      <!-- Recent -->
      <section class="mt-10">
        <h2 class="mb-3 text-sm font-semibold uppercase tracking-wide text-muted-foreground">
          Recent
        </h2>

        <div v-if="loading && !activeDocuments.length" class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton v-for="i in 6" :key="i" class="h-[132px] rounded-xl" />
        </div>

        <EmptyState
          v-else-if="!activeDocuments.length"
          :icon="FileTextIcon"
          title="No documents yet"
          description="Create your first document to start writing and collaborating in real time."
          action-label="Create document"
          @action="newDocument"
        />

        <div v-else class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <DocumentCard
            v-for="doc in recentDocuments"
            :key="doc.id"
            :doc="doc"
            @favorite="actions.favorite"
            @archive="actions.archive"
            @restore="actions.restore"
            @duplicate="actions.duplicate"
          />
        </div>
      </section>
    </template>
  </div>
</template>
