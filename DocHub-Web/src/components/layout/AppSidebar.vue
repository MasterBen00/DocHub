<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import {
  LayoutDashboardIcon,
  FolderIcon,
  BellIcon,
  SettingsIcon,
  SearchIcon,
  PlusIcon,
  ChevronsUpDownIcon,
  CheckIcon,
  StarIcon,
  LogOutIcon,
  FileTextIcon,
} from '@lucide/vue'
import { toast } from 'vue-sonner'
import { Button } from '@/components/ui/button'
import UserAvatar from '@/components/common/UserAvatar.vue'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useWorkspaceStore } from '@/stores/workspace'
import { useNotificationsStore } from '@/stores/notifications'
import { useAuthStore } from '@/stores/auth'
import { useCommandPalette } from '@/composables/useCommandPalette'
import { initials } from '@/lib/format'

const router = useRouter()
const workspace = useWorkspaceStore()
const notifications = useNotificationsStore()
const auth = useAuthStore()
const palette = useCommandPalette()

const { workspaces, favorites } = storeToRefs(workspace)
const { unreadCount } = storeToRefs(notifications)

const nav = computed(() => [
  { label: 'Dashboard', to: '/', icon: LayoutDashboardIcon },
  { label: 'Workspace', to: '/workspace', icon: FolderIcon },
  { label: 'Notifications', to: '/notifications', icon: BellIcon, badge: unreadCount.value },
  { label: 'Settings', to: '/settings', icon: SettingsIcon },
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

async function switchWorkspace(id: string) {
  if (id === workspace.activeWorkspaceId) return
  await workspace.setActiveWorkspace(id)
}

async function createWorkspace() {
  const name = window.prompt('New workspace name')
  if (!name?.trim()) return
  try {
    await workspace.createWorkspace(name.trim())
    toast.success('Workspace created')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not create workspace')
  }
}

async function signOut() {
  await auth.logout()
  router.push('/login')
}
</script>

<template>
  <aside
    class="flex h-full w-[264px] shrink-0 flex-col gap-1 border-r border-sidebar-border bg-sidebar px-3 py-4"
  >
    <!-- Workspace switcher -->
    <DropdownMenu>
      <DropdownMenuTrigger as-child>
        <button
          class="group flex w-full items-center gap-2.5 rounded-lg px-2 py-2 text-left transition-colors hover:bg-sidebar-accent"
        >
          <span
            class="grid size-8 shrink-0 place-items-center rounded-md bg-primary font-semibold text-primary-foreground shadow-sm"
          >
            {{ initials(workspace.activeWorkspace?.name ?? 'D') }}
          </span>
          <span class="min-w-0 flex-1">
            <span class="block truncate text-sm font-semibold leading-tight">
              {{ workspace.activeWorkspace?.name ?? 'DocHub' }}
            </span>
            <span class="block truncate text-xs text-muted-foreground">
              {{ workspace.activeWorkspace?.role?.toLowerCase() ?? 'workspace' }}
            </span>
          </span>
          <ChevronsUpDownIcon class="size-4 text-muted-foreground" />
        </button>
      </DropdownMenuTrigger>
      <DropdownMenuContent class="w-[240px]" align="start">
        <DropdownMenuLabel>Workspaces</DropdownMenuLabel>
        <DropdownMenuItem
          v-for="w in workspaces"
          :key="w.id"
          @select="switchWorkspace(w.id)"
        >
          <span
            class="grid size-5 place-items-center rounded bg-muted text-[10px] font-semibold"
          >
            {{ initials(w.name) }}
          </span>
          <span class="flex-1 truncate">{{ w.name }}</span>
          <CheckIcon v-if="w.id === workspace.activeWorkspaceId" class="size-4 text-primary" />
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        <DropdownMenuItem @select="createWorkspace">
          <PlusIcon class="size-4" />
          <span>New workspace</span>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>

    <div class="mt-3 flex flex-col gap-1.5">
      <Button class="w-full justify-start gap-2" size="sm" @click="newDocument">
        <PlusIcon class="size-4" />
        New document
      </Button>
      <button
        class="flex w-full items-center gap-2 rounded-lg border border-border/70 bg-background/40 px-2.5 py-2 text-sm text-muted-foreground transition-colors hover:border-border hover:text-foreground"
        @click="palette.show()"
      >
        <SearchIcon class="size-4" />
        <span class="flex-1 text-left">Search…</span>
        <kbd
          class="rounded border border-border bg-muted px-1.5 py-0.5 font-mono text-[10px] text-muted-foreground"
        >⌘K</kbd>
      </button>
    </div>

    <!-- Primary nav -->
    <nav class="mt-4 flex flex-col gap-0.5" aria-label="Primary">
      <RouterLink
        v-for="item in nav"
        :key="item.to"
        :to="item.to"
        class="group flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-sidebar-accent hover:text-foreground"
        active-class="!bg-sidebar-accent !text-foreground"
        :exact-active-class="item.to === '/' ? '!bg-sidebar-accent !text-foreground' : ''"
      >
        <component :is="item.icon" class="size-4" />
        <span class="flex-1">{{ item.label }}</span>
        <span
          v-if="item.badge"
          class="grid min-w-5 place-items-center rounded-full bg-primary px-1.5 text-[11px] font-semibold text-primary-foreground"
        >
          {{ item.badge > 99 ? '99+' : item.badge }}
        </span>
      </RouterLink>
    </nav>

    <!-- Favorites -->
    <div v-if="favorites.length" class="mt-5 min-h-0 flex-1 overflow-y-auto">
      <p class="px-2.5 pb-1 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        Favorites
      </p>
      <RouterLink
        v-for="doc in favorites"
        :key="doc.id"
        :to="`/documents/${doc.id}`"
        class="flex items-center gap-2 rounded-lg px-2.5 py-1.5 text-sm text-muted-foreground transition-colors hover:bg-sidebar-accent hover:text-foreground"
      >
        <StarIcon class="size-3.5 fill-warning text-warning" />
        <span class="truncate">{{ doc.title || 'Untitled' }}</span>
      </RouterLink>
    </div>
    <div v-else class="flex-1" />

    <!-- User menu -->
    <DropdownMenu>
      <DropdownMenuTrigger as-child>
        <button
          class="flex w-full items-center gap-2.5 rounded-lg px-2 py-2 text-left transition-colors hover:bg-sidebar-accent"
        >
          <UserAvatar
            class="size-8 text-xs"
            :name="auth.user?.displayName"
            :email="auth.user?.email"
            :id="auth.user?.id"
            :avatar-url="auth.user?.avatarUrl"
          />
          <span class="min-w-0 flex-1">
            <span class="block truncate text-sm font-medium leading-tight">
              {{ auth.user?.displayName ?? 'You' }}
            </span>
            <span class="block truncate text-xs text-muted-foreground">{{ auth.user?.email }}</span>
          </span>
          <ChevronsUpDownIcon class="size-4 text-muted-foreground" />
        </button>
      </DropdownMenuTrigger>
      <DropdownMenuContent class="w-[230px]" align="end" side="top">
        <DropdownMenuLabel class="truncate">{{ auth.user?.email }}</DropdownMenuLabel>
        <DropdownMenuSeparator />
        <DropdownMenuItem @select="router.push('/settings')">
          <SettingsIcon class="size-4" />
          <span>Settings</span>
        </DropdownMenuItem>
        <DropdownMenuItem @select="router.push('/notifications')">
          <FileTextIcon class="size-4" />
          <span>Notifications</span>
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        <DropdownMenuItem variant="destructive" @select="signOut">
          <LogOutIcon class="size-4" />
          <span>Sign out</span>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  </aside>
</template>
