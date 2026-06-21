<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import {
  FilePlusIcon,
  FileTextIcon,
  LayoutDashboardIcon,
  BellIcon,
  SettingsIcon,
  FolderIcon,
} from '@lucide/vue'
import { toast } from 'vue-sonner'
import {
  CommandDialog,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
  CommandSeparator,
} from '@/components/ui/command'
import { useCommandPalette } from '@/composables/useCommandPalette'
import { useWorkspaceStore } from '@/stores/workspace'

const { open, hide } = useCommandPalette()
const router = useRouter()
const workspace = useWorkspaceStore()
const { activeDocuments } = storeToRefs(workspace)

const recents = computed(() => activeDocuments.value.slice(0, 12))

function go(path: string) {
  hide()
  router.push(path)
}

async function newDocument() {
  hide()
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
  <CommandDialog v-model:open="open">
    <CommandInput placeholder="Search documents or jump to…" />
    <CommandList>
      <CommandEmpty>No results found.</CommandEmpty>

      <CommandGroup heading="Actions">
        <CommandItem value="new document create" @select="newDocument">
          <FilePlusIcon />
          <span>New document</span>
        </CommandItem>
      </CommandGroup>

      <CommandSeparator />

      <CommandGroup heading="Navigation">
        <CommandItem value="dashboard home" @select="go('/')">
          <LayoutDashboardIcon />
          <span>Dashboard</span>
        </CommandItem>
        <CommandItem value="workspace documents folders" @select="go('/workspace')">
          <FolderIcon />
          <span>Workspace</span>
        </CommandItem>
        <CommandItem value="notifications inbox" @select="go('/notifications')">
          <BellIcon />
          <span>Notifications</span>
        </CommandItem>
        <CommandItem value="settings profile sessions" @select="go('/settings')">
          <SettingsIcon />
          <span>Settings</span>
        </CommandItem>
      </CommandGroup>

      <template v-if="recents.length">
        <CommandSeparator />
        <CommandGroup heading="Documents">
          <CommandItem
            v-for="doc in recents"
            :key="doc.id"
            :value="`doc ${doc.title} ${doc.id}`"
            @select="go(`/documents/${doc.id}`)"
          >
            <FileTextIcon />
            <span class="truncate">{{ doc.title || 'Untitled document' }}</span>
          </CommandItem>
        </CommandGroup>
      </template>
    </CommandList>
  </CommandDialog>
</template>
