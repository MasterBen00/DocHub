<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as Y from 'yjs'
import { toBase64 } from 'lib0/buffer'
import type { Editor } from '@tiptap/vue-3'
import {
  ArrowLeftIcon,
  CloudIcon,
  HistoryIcon,
  MessageSquareIcon,
  Loader2Icon,
  WifiIcon,
  WifiOffIcon,
  RotateCcwIcon,
} from '@lucide/vue'
import { toast } from 'vue-sonner'
import DocumentEditor from '@/components/editor/DocumentEditor.vue'
import EditorOutline from '@/components/editor/EditorOutline.vue'
import PresenceAvatars from '@/components/editor/PresenceAvatars.vue'
import CommentsPanel from '@/components/editor/CommentsPanel.vue'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import {
  getDocument,
  updateDocument,
  listVersions,
  restoreVersion,
  type DocumentResponse,
  type VersionResponse,
} from '@/features/documents/documents.api'
import { YjsWebsocketProvider, type ConnectionStatus } from '@/features/collaboration/YjsWebsocketProvider'
import { getAccessToken, wsBaseUrl } from '@/lib/api/http'
import { useAuthStore } from '@/stores/auth'
import { colorFromId, relativeTime } from '@/lib/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const doc = ref<DocumentResponse | null>(null)
const title = ref('')
const loadError = ref<string | null>(null)

const ydoc = shallowRef<Y.Doc | null>(null)
const provider = shallowRef<YjsWebsocketProvider | null>(null)
const editor = shallowRef<Editor | undefined>(undefined)

const status = ref<ConnectionStatus>('connecting')
const saving = ref(false)
const savedAt = ref<string | null>(null)
const showComments = ref(true)
const versions = ref<VersionResponse[]>([])

let saveTimer: ReturnType<typeof setTimeout> | null = null
let cleanupStatus: (() => void) | null = null

const identity = computed(() => ({
  name: auth.user?.displayName || auth.user?.email || 'Anonymous',
  color: colorFromId(auth.user?.id ?? 'anon'),
}))

const statusMeta = computed(() => {
  if (status.value === 'connected') return { label: 'Live', icon: WifiIcon, class: 'text-success' }
  if (status.value === 'connecting')
    return { label: 'Connecting', icon: Loader2Icon, class: 'text-warning animate-pulse' }
  return { label: 'Offline', icon: WifiOffIcon, class: 'text-muted-foreground' }
})

async function teardown() {
  if (saveTimer) clearTimeout(saveTimer)
  cleanupStatus?.()
  provider.value?.destroy()
  ydoc.value?.destroy()
  provider.value = null
  ydoc.value = null
  editor.value = undefined
}

async function load(documentId: string) {
  await teardown()
  loadError.value = null
  try {
    const loaded = await getDocument(documentId)
    doc.value = loaded
    title.value = loaded.title
    const newDoc = new Y.Doc()
    ydoc.value = newDoc
    const p = new YjsWebsocketProvider({
      url: wsBaseUrl(),
      documentId,
      doc: newDoc,
      user: identity.value,
      token: getAccessToken(),
    })
    cleanupStatus = p.onStatus((s) => (status.value = s))
    provider.value = p
  } catch (err) {
    loadError.value = err instanceof Error ? err.message : 'Could not open this document'
  }
}

function onReady(instance: Editor) {
  editor.value = instance
}

function scheduleSave() {
  if (saveTimer) clearTimeout(saveTimer)
  saveTimer = setTimeout(save, 2500)
}

async function save() {
  if (!doc.value || !ydoc.value) return
  saving.value = true
  try {
    const plain = editor.value?.getText() ?? ''
    const yjsStateBase64 = toBase64(Y.encodeStateAsUpdate(ydoc.value))
    const updated = await updateDocument(doc.value.id, {
      title: title.value.trim() || 'Untitled document',
      content: plain,
      yjsStateBase64,
    })
    doc.value = updated
    savedAt.value = updated.updatedAt
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not save')
  } finally {
    saving.value = false
  }
}

async function openVersions() {
  if (!doc.value) return
  try {
    versions.value = (await listVersions(doc.value.id)).versions
  } catch {
    versions.value = []
  }
}

async function doRestoreVersion(versionId: string) {
  if (!doc.value) return
  try {
    await restoreVersion(doc.value.id, versionId)
    toast.success('Version restored — reloading editor')
    await nextTick()
    await load(doc.value.id)
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not restore version')
  }
}

watch(() => route.params.documentId, (id) => id && load(String(id)), { immediate: true })
watch(title, scheduleSave)
onBeforeUnmount(teardown)
</script>

<template>
  <div class="flex h-full flex-col">
    <!-- Top bar -->
    <header
      class="flex h-14 shrink-0 items-center gap-3 border-b border-border px-4"
    >
      <Button variant="ghost" size="icon-sm" @click="router.back()">
        <ArrowLeftIcon class="size-4" />
      </Button>
      <input
        v-model="title"
        class="min-w-0 flex-1 bg-transparent text-base font-semibold tracking-tight outline-none placeholder:text-muted-foreground"
        placeholder="Untitled document"
        @blur="save"
      />

      <div class="flex items-center gap-1.5 text-xs font-medium" :class="statusMeta.class">
        <component :is="statusMeta.icon" class="size-3.5" />
        <span class="hidden sm:inline">{{ statusMeta.label }}</span>
      </div>

      <div class="flex items-center gap-1 text-xs text-muted-foreground">
        <Loader2Icon v-if="saving" class="size-3.5 animate-spin" />
        <CloudIcon v-else class="size-3.5" />
        <span class="hidden md:inline">{{ saving ? 'Saving…' : savedAt ? `Saved ${relativeTime(savedAt)}` : 'Saved' }}</span>
      </div>

      <PresenceAvatars v-if="provider" :awareness="provider.awareness" />

      <DropdownMenu>
        <DropdownMenuTrigger as-child>
          <Button variant="ghost" size="icon-sm" title="Version history" @click="openVersions">
            <HistoryIcon class="size-4" />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" class="w-64">
          <DropdownMenuLabel>Version history</DropdownMenuLabel>
          <DropdownMenuSeparator />
          <template v-if="versions.length">
            <DropdownMenuItem
              v-for="v in versions"
              :key="v.id"
              class="flex items-center justify-between gap-2"
              @select="doRestoreVersion(v.id)"
            >
              <span class="min-w-0">
                <span class="block truncate text-sm">v{{ v.versionNumber }} · {{ v.title }}</span>
                <span class="block text-xs text-muted-foreground">{{ relativeTime(v.createdAt) }}</span>
              </span>
              <RotateCcwIcon class="size-3.5 shrink-0 text-muted-foreground" />
            </DropdownMenuItem>
          </template>
          <p v-else class="px-2 py-3 text-center text-xs text-muted-foreground">No versions yet.</p>
        </DropdownMenuContent>
      </DropdownMenu>

      <Button
        variant="ghost"
        size="icon-sm"
        :class="showComments ? 'text-primary' : ''"
        title="Toggle comments"
        @click="showComments = !showComments"
      >
        <MessageSquareIcon class="size-4" />
      </Button>
    </header>

    <!-- Body -->
    <div v-if="loadError" class="grid flex-1 place-items-center p-6">
      <div class="text-center">
        <p class="text-sm text-muted-foreground">{{ loadError }}</p>
        <Button class="mt-4" @click="load(String(route.params.documentId))">Try again</Button>
      </div>
    </div>

    <div v-else class="grid min-h-0 flex-1" :class="showComments ? 'lg:grid-cols-[220px_minmax(0,1fr)_320px]' : 'lg:grid-cols-[220px_minmax(0,1fr)]'">
      <!-- Outline -->
      <aside class="hidden overflow-y-auto border-r border-border p-4 lg:block">
        <EditorOutline :editor="editor" />
      </aside>

      <!-- Editor -->
      <section class="min-h-0">
        <DocumentEditor
          v-if="ydoc && provider"
          :doc="ydoc"
          :provider="provider"
          :user="identity"
          :document-id="doc?.id"
          @ready="onReady"
          @change="scheduleSave"
        />
        <div v-else class="grid h-full place-items-center">
          <Loader2Icon class="size-6 animate-spin text-muted-foreground" />
        </div>
      </section>

      <!-- Comments -->
      <aside
        v-if="showComments && doc"
        class="hidden overflow-hidden border-l border-border p-4 lg:flex lg:flex-col"
      >
        <CommentsPanel :document-id="doc.id" :editor="editor" />
      </aside>
    </div>
  </div>
</template>
