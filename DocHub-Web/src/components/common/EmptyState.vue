<script setup lang="ts">
import type { Component } from 'vue'
import { Button } from '@/components/ui/button'

defineProps<{
  icon?: Component
  title: string
  description?: string
  actionLabel?: string
}>()

const emit = defineEmits<{ action: [] }>()
</script>

<template>
  <div
    class="flex flex-col items-center justify-center rounded-xl border border-dashed border-border/70 bg-card/30 px-6 py-16 text-center"
  >
    <div
      v-if="icon"
      class="mb-4 grid size-12 place-items-center rounded-xl bg-primary/10 text-primary ring-1 ring-primary/20"
    >
      <component :is="icon" class="size-6" />
    </div>
    <h3 class="text-base font-semibold tracking-tight">{{ title }}</h3>
    <p v-if="description" class="mt-1 max-w-sm text-sm text-muted-foreground">{{ description }}</p>
    <Button v-if="actionLabel" class="mt-5" size="sm" @click="emit('action')">
      {{ actionLabel }}
    </Button>
  </div>
</template>
