<script setup lang="ts">
import { onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { BellIcon, MessageSquareIcon, FileTextIcon, CheckCheckIcon } from '@lucide/vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ErrorState from '@/components/common/ErrorState.vue'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { useNotificationsStore } from '@/stores/notifications'
import { relativeTime, describeNotification } from '@/lib/format'

const store = useNotificationsStore()
const { items, loading, loaded, error, unreadCount } = storeToRefs(store)

onMounted(() => store.load())

function iconFor(type: string) {
  if (type === 'COMMENT_ADDED') return MessageSquareIcon
  return FileTextIcon
}
</script>

<template>
  <div class="mx-auto w-full max-w-3xl px-6 py-8 sm:px-8 sm:py-10">
    <PageHeader
      eyebrow="Inbox"
      title="Notifications"
      :subtitle="unreadCount ? `${unreadCount} unread` : 'You\'re all caught up.'"
    >
      <template #actions>
        <Button v-if="unreadCount" variant="outline" size="sm" class="gap-2" @click="store.markAllRead">
          <CheckCheckIcon class="size-4" /> Mark all read
        </Button>
      </template>
    </PageHeader>

    <div class="mt-8">
      <ErrorState v-if="error" :message="error" @retry="store.load(true)" />
      <div v-else-if="loading && !loaded" class="space-y-2">
        <Skeleton v-for="i in 5" :key="i" class="h-16 rounded-xl" />
      </div>
      <EmptyState
        v-else-if="!items.length"
        :icon="BellIcon"
        title="No notifications"
        description="Comments, shares, and document activity will appear here."
      />
      <ul v-else class="space-y-2">
        <li
          v-for="n in items"
          :key="n.id"
          class="flex items-start gap-3 rounded-xl border bg-card/40 p-4 transition-colors"
          :class="n.read ? 'border-border/60' : 'border-primary/30 bg-primary/[0.04]'"
        >
          <span
            class="mt-0.5 grid size-9 shrink-0 place-items-center rounded-lg"
            :class="n.read ? 'bg-muted text-muted-foreground' : 'bg-primary/15 text-primary'"
          >
            <component :is="iconFor(n.type)" class="size-4" />
          </span>
          <div class="min-w-0 flex-1">
            <p class="text-sm">{{ describeNotification(n.type, n.payload) }}</p>
            <p class="mt-0.5 text-xs text-muted-foreground">{{ relativeTime(n.createdAt) }}</p>
          </div>
          <button
            v-if="!n.read"
            class="shrink-0 text-xs font-medium text-primary hover:underline"
            @click="store.markRead(n.id)"
          >Mark read</button>
        </li>
      </ul>
    </div>
  </div>
</template>
