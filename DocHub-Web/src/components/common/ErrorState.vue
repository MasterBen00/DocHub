<script setup lang="ts">
import { TriangleAlertIcon } from '@lucide/vue'
import { Button } from '@/components/ui/button'

defineProps<{ message?: string }>()
const emit = defineEmits<{ retry: [] }>()
</script>

<template>
  <div
    class="flex flex-col items-center justify-center rounded-xl border border-destructive/30 bg-destructive/5 px-6 py-14 text-center"
  >
    <div class="mb-4 grid size-12 place-items-center rounded-xl bg-destructive/10 text-destructive">
      <TriangleAlertIcon class="size-6" />
    </div>
    <h3 class="text-base font-semibold tracking-tight">Something went wrong</h3>
    <p class="mt-1 max-w-sm text-sm text-muted-foreground">
      {{ message ?? 'We could not load this content.' }}
    </p>
    <Button variant="outline" size="sm" class="mt-5" @click="emit('retry')">Try again</Button>
  </div>
</template>
