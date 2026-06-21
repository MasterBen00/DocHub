<script setup lang="ts">
import { computed } from 'vue'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { initials, colorFromId } from '@/lib/format'
import { fileUrl } from '@/features/users/users.api'

const props = defineProps<{
  name?: string | null
  email?: string | null
  id?: string | null
  avatarUrl?: string | null
  class?: string
}>()

const src = computed(() => fileUrl(props.avatarUrl))
const label = computed(() => initials(props.name ?? props.email))
const bg = computed(() => colorFromId(props.id ?? props.email ?? 'x'))
</script>

<template>
  <Avatar :class="props.class">
    <AvatarImage v-if="src" :src="src" :alt="name ?? ''" />
    <AvatarFallback class="font-semibold" :style="{ backgroundColor: bg, color: '#0b0b0d' }">
      {{ label }}
    </AvatarFallback>
  </Avatar>
</template>
