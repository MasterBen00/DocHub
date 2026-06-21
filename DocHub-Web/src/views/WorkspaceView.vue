<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import {
  SearchIcon,
  PlusIcon,
  UserPlusIcon,
  FileTextIcon,
  FolderIcon,
  ActivityIcon,
} from '@lucide/vue'
import { toast } from 'vue-sonner'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import DocumentCard from '@/components/documents/DocumentCard.vue'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { useWorkspaceStore } from '@/stores/workspace'
import { useDocumentActions } from '@/composables/useDocumentActions'
import {
  listMembers,
  inviteMember,
  listActivity,
  type MemberResponse,
  type ActivityResponse,
  type WorkspaceRole,
} from '@/features/workspaces/workspaces.api'
import { initials, colorFromId, relativeTime } from '@/lib/format'

const workspace = useWorkspaceStore()
const router = useRouter()
const actions = useDocumentActions()
const { loading, activeDocuments, archivedDocuments, folders } = storeToRefs(workspace)

const query = ref('')
const activeFolder = ref<string | null>(null)
const showArchived = ref(false)

const visibleDocuments = computed(() => {
  const base = showArchived.value ? archivedDocuments.value : activeDocuments.value
  const q = query.value.trim().toLowerCase()
  return base.filter((d) => {
    const matchesFolder = !activeFolder.value || d.folderId === activeFolder.value
    const matchesQuery =
      !q || d.title.toLowerCase().includes(q) || (d.content ?? '').toLowerCase().includes(q)
    return matchesFolder && matchesQuery
  })
})

// Members
const members = ref<MemberResponse[]>([])
const membersLoading = ref(false)
const activities = ref<ActivityResponse[]>([])
const activityLoading = ref(false)

async function loadMembers() {
  if (!workspace.activeWorkspaceId) return
  membersLoading.value = true
  try {
    members.value = (await listMembers(workspace.activeWorkspaceId)).members
  } finally {
    membersLoading.value = false
  }
}

async function loadActivity() {
  if (!workspace.activeWorkspaceId) return
  activityLoading.value = true
  try {
    activities.value = (await listActivity(workspace.activeWorkspaceId)).activities
  } finally {
    activityLoading.value = false
  }
}

onMounted(async () => {
  await workspace.load()
  loadMembers()
  loadActivity()
})
watch(() => workspace.activeWorkspaceId, () => {
  loadMembers()
  loadActivity()
})

// Invite dialog
const inviteOpen = ref(false)
const inviteEmail = ref('')
const inviteRole = ref<WorkspaceRole>('EDITOR')
const inviting = ref(false)

async function submitInvite() {
  if (!inviteEmail.value.trim() || !workspace.activeWorkspaceId) return
  inviting.value = true
  try {
    await inviteMember(workspace.activeWorkspaceId, inviteEmail.value.trim(), inviteRole.value)
    toast.success('Invitation sent')
    inviteOpen.value = false
    inviteEmail.value = ''
    await loadMembers()
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not invite member')
  } finally {
    inviting.value = false
  }
}

async function newDocument() {
  try {
    const doc = await workspace.createDocument('Untitled document', activeFolder.value ?? undefined)
    toast.success('Document created')
    router.push(`/documents/${doc.id}`)
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not create document')
  }
}

async function newFolder() {
  const name = window.prompt('Folder name')
  if (!name?.trim() || !workspace.activeWorkspaceId) return
  try {
    await workspace.refreshContents()
    const { createFolder } = await import('@/features/documents/documents.api')
    await createFolder(workspace.activeWorkspaceId, name.trim())
    await workspace.refreshContents()
    toast.success('Folder created')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not create folder')
  }
}

const canManage = computed(() =>
  ['OWNER', 'ADMIN'].includes(workspace.activeWorkspace?.role ?? ''),
)
</script>

<template>
  <div class="mx-auto w-full max-w-6xl px-6 py-8 sm:px-8 sm:py-10">
    <PageHeader
      eyebrow="Workspace"
      :title="workspace.activeWorkspace?.name ?? 'Workspace'"
      subtitle="Browse documents, manage members, and review activity."
    >
      <template #actions>
        <Button variant="outline" class="gap-2" @click="newFolder">
          <FolderIcon class="size-4" /> New folder
        </Button>
        <Button class="gap-2" @click="newDocument">
          <PlusIcon class="size-4" /> New document
        </Button>
      </template>
    </PageHeader>

    <Tabs default-value="documents" class="mt-8">
      <TabsList>
        <TabsTrigger value="documents"><FileTextIcon class="size-4" /> Documents</TabsTrigger>
        <TabsTrigger value="members"><UserPlusIcon class="size-4" /> Members</TabsTrigger>
        <TabsTrigger value="activity"><ActivityIcon class="size-4" /> Activity</TabsTrigger>
      </TabsList>

      <!-- DOCUMENTS -->
      <TabsContent value="documents" class="mt-6">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div class="relative w-full sm:max-w-xs">
            <SearchIcon
              class="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
            />
            <Input v-model="query" placeholder="Filter documents…" class="pl-9" />
          </div>
          <div class="flex items-center gap-1.5">
            <Button
              :variant="showArchived ? 'outline' : 'secondary'"
              size="sm"
              @click="showArchived = false"
            >Active</Button>
            <Button
              :variant="showArchived ? 'secondary' : 'outline'"
              size="sm"
              @click="showArchived = true"
            >Archived</Button>
          </div>
        </div>

        <!-- Folder chips -->
        <div v-if="folders.length" class="mt-4 flex flex-wrap gap-1.5">
          <button
            class="rounded-full border px-3 py-1 text-xs font-medium transition-colors"
            :class="!activeFolder ? 'border-primary bg-primary/10 text-primary' : 'border-border text-muted-foreground hover:text-foreground'"
            @click="activeFolder = null"
          >All</button>
          <button
            v-for="folder in folders"
            :key="folder.id"
            class="rounded-full border px-3 py-1 text-xs font-medium transition-colors"
            :class="activeFolder === folder.id ? 'border-primary bg-primary/10 text-primary' : 'border-border text-muted-foreground hover:text-foreground'"
            @click="activeFolder = folder.id"
          >{{ folder.name }}</button>
        </div>

        <div v-if="loading && !activeDocuments.length" class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton v-for="i in 6" :key="i" class="h-[132px] rounded-xl" />
        </div>
        <EmptyState
          v-else-if="!visibleDocuments.length"
          class="mt-6"
          :icon="FileTextIcon"
          :title="query ? 'No matches' : showArchived ? 'Nothing archived' : 'No documents'"
          :description="query ? 'Try a different search term.' : 'Create a document to get started.'"
          :action-label="query || showArchived ? undefined : 'Create document'"
          @action="newDocument"
        />
        <div v-else class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <DocumentCard
            v-for="doc in visibleDocuments"
            :key="doc.id"
            :doc="doc"
            @favorite="actions.favorite"
            @archive="actions.archive"
            @restore="actions.restore"
            @duplicate="actions.duplicate"
          />
        </div>
      </TabsContent>

      <!-- MEMBERS -->
      <TabsContent value="members" class="mt-6">
        <div class="flex items-center justify-between">
          <p class="text-sm text-muted-foreground">
            {{ members.length }} member{{ members.length === 1 ? '' : 's' }}
          </p>
          <Button v-if="canManage" size="sm" class="gap-2" @click="inviteOpen = true">
            <UserPlusIcon class="size-4" /> Invite
          </Button>
        </div>

        <div v-if="membersLoading" class="mt-4 space-y-2">
          <Skeleton v-for="i in 3" :key="i" class="h-14 rounded-xl" />
        </div>
        <ul v-else class="mt-4 divide-y divide-border/70 overflow-hidden rounded-xl border border-border/70">
          <li
            v-for="member in members"
            :key="member.userId"
            class="flex items-center gap-3 bg-card/40 px-4 py-3"
          >
            <Avatar class="size-9">
              <AvatarFallback
                class="text-xs font-semibold"
                :style="{ backgroundColor: colorFromId(member.userId), color: '#0b0b0d' }"
              >{{ initials(member.displayName || member.email) }}</AvatarFallback>
            </Avatar>
            <div class="min-w-0 flex-1">
              <p class="truncate text-sm font-medium">{{ member.displayName || member.email }}</p>
              <p class="truncate text-xs text-muted-foreground">{{ member.email }}</p>
            </div>
            <span
              class="rounded-full border border-border bg-muted/50 px-2.5 py-0.5 text-xs font-medium capitalize text-muted-foreground"
            >{{ member.role.toLowerCase() }}</span>
          </li>
        </ul>
      </TabsContent>

      <!-- ACTIVITY -->
      <TabsContent value="activity" class="mt-6">
        <div v-if="activityLoading" class="space-y-2">
          <Skeleton v-for="i in 5" :key="i" class="h-12 rounded-lg" />
        </div>
        <EmptyState
          v-else-if="!activities.length"
          :icon="ActivityIcon"
          title="No activity yet"
          description="Document and workspace events will show up here."
        />
        <ol v-else class="relative space-y-1 border-l border-border/70 pl-5">
          <li v-for="event in activities" :key="event.id" class="relative py-2">
            <span class="absolute -left-[23px] top-3.5 size-2 rounded-full bg-primary ring-4 ring-background" />
            <p class="text-sm">
              <span class="font-medium capitalize">{{ event.action.replaceAll('_', ' ').toLowerCase() }}</span>
              <span class="text-muted-foreground"> · {{ event.entityType.toLowerCase() }}</span>
            </p>
            <p class="text-xs text-muted-foreground">{{ relativeTime(event.createdAt) }}</p>
          </li>
        </ol>
      </TabsContent>
    </Tabs>

    <!-- Invite dialog -->
    <Dialog v-model:open="inviteOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Invite a member</DialogTitle>
          <DialogDescription>They'll get access to this workspace based on the role you pick.</DialogDescription>
        </DialogHeader>
        <form class="space-y-4" @submit.prevent="submitInvite">
          <Input v-model="inviteEmail" type="email" required placeholder="teammate@company.com" />
          <Select v-model="inviteRole">
            <SelectTrigger class="w-full"><SelectValue /></SelectTrigger>
            <SelectContent>
              <SelectItem value="ADMIN">Admin</SelectItem>
              <SelectItem value="EDITOR">Editor</SelectItem>
              <SelectItem value="VIEWER">Viewer</SelectItem>
            </SelectContent>
          </Select>
          <DialogFooter>
            <Button type="button" variant="ghost" @click="inviteOpen = false">Cancel</Button>
            <Button type="submit" :disabled="inviting">{{ inviting ? 'Sending…' : 'Send invite' }}</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  </div>
</template>
