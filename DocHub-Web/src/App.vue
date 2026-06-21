<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import { MenuIcon, XIcon } from '@lucide/vue'
import { Toaster } from '@/components/ui/sonner'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import CommandPalette from '@/components/layout/CommandPalette.vue'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceStore } from '@/stores/workspace'
import { useNotificationsStore } from '@/stores/notifications'
import { useCommandPalette } from '@/composables/useCommandPalette'

const auth = useAuthStore()
const workspace = useWorkspaceStore()
const notifications = useNotificationsStore()
const palette = useCommandPalette()
const route = useRoute()

const mobileOpen = ref(false)

function onKeydown(e: KeyboardEvent) {
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    palette.toggle()
  }
}

function bootstrapData() {
  if (auth.isAuthenticated) {
    workspace.load()
    notifications.load()
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKeydown)
  bootstrapData()
})
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))

watch(() => auth.isAuthenticated, bootstrapData)
watch(() => route.fullPath, () => (mobileOpen.value = false))
</script>

<template>
  <template v-if="auth.isAuthenticated">
    <div class="flex h-screen overflow-hidden bg-background">
      <!-- Desktop sidebar -->
      <div class="hidden md:block">
        <AppSidebar />
      </div>

      <!-- Mobile drawer -->
      <Transition
        enter-active-class="transition-opacity duration-200"
        leave-active-class="transition-opacity duration-200"
        enter-from-class="opacity-0"
        leave-to-class="opacity-0"
      >
        <div v-if="mobileOpen" class="fixed inset-0 z-40 md:hidden">
          <div class="absolute inset-0 bg-black/60" @click="mobileOpen = false" />
          <div class="absolute inset-y-0 left-0 shadow-xl">
            <AppSidebar />
          </div>
        </div>
      </Transition>

      <div class="flex min-w-0 flex-1 flex-col">
        <!-- Mobile top bar -->
        <header
          class="flex h-14 shrink-0 items-center gap-2 border-b border-border px-4 md:hidden"
        >
          <button
            class="grid size-9 place-items-center rounded-lg hover:bg-accent"
            aria-label="Toggle navigation"
            @click="mobileOpen = !mobileOpen"
          >
            <MenuIcon v-if="!mobileOpen" class="size-5" />
            <XIcon v-else class="size-5" />
          </button>
          <span class="font-semibold">DocHub</span>
        </header>

        <main class="min-h-0 flex-1 overflow-y-auto">
          <RouterView v-slot="{ Component }">
            <Transition
              mode="out-in"
              enter-active-class="transition duration-200 ease-out"
              enter-from-class="opacity-0 translate-y-1"
              leave-active-class="transition duration-100 ease-in"
              leave-to-class="opacity-0"
            >
              <component :is="Component" />
            </Transition>
          </RouterView>
        </main>
      </div>
    </div>
    <CommandPalette />
  </template>

  <template v-else>
    <RouterView />
  </template>

  <Toaster position="top-right" rich-colors />
</template>
