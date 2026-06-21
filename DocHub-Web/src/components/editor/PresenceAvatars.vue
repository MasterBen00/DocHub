<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { Awareness } from 'y-protocols/awareness'
import { initials } from '@/lib/format'

const props = defineProps<{ awareness: Awareness }>()

interface Peer {
  clientId: number
  name: string
  color: string
}

const peers = ref<Peer[]>([])

function refresh() {
  const seen = new Map<string, Peer>()
  props.awareness.getStates().forEach((state, clientId) => {
    const user = (state as { user?: { name?: string; color?: string } }).user
    if (!user?.name) return
    if (!seen.has(user.name)) {
      seen.set(user.name, { clientId, name: user.name, color: user.color ?? '#888' })
    }
  })
  peers.value = [...seen.values()]
}

onMounted(() => {
  props.awareness.on('change', refresh)
  refresh()
})
onBeforeUnmount(() => props.awareness.off('change', refresh))
</script>

<template>
  <div v-if="peers.length" class="flex items-center -space-x-2" aria-label="Active collaborators">
    <div
      v-for="peer in peers.slice(0, 5)"
      :key="peer.clientId"
      class="grid size-8 place-items-center rounded-full text-xs font-semibold ring-2 ring-background"
      :style="{ backgroundColor: peer.color, color: '#0b0b0d' }"
      :title="peer.name"
    >
      {{ initials(peer.name) }}
    </div>
    <div
      v-if="peers.length > 5"
      class="grid size-8 place-items-center rounded-full bg-muted text-xs font-semibold ring-2 ring-background"
    >
      +{{ peers.length - 5 }}
    </div>
  </div>
</template>
