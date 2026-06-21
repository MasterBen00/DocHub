<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Loader2Icon, TriangleAlertIcon } from '@lucide/vue'
import { verifyMagicLink } from '@/features/auth/auth.api'
import { useAuthStore } from '@/stores/auth'
import { Button } from '@/components/ui/button'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const state = ref<'verifying' | 'error'>('verifying')
const message = ref('Verifying your secure link…')

onMounted(async () => {
  const token = String(route.query.token ?? '')
  if (!token) {
    state.value = 'error'
    message.value = 'This link is missing its token.'
    return
  }
  try {
    const response = await verifyMagicLink(token)
    auth.setSession(response.accessToken, response.user)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.replace(redirect)
  } catch (err) {
    state.value = 'error'
    message.value = err instanceof Error ? err.message : 'This link is invalid or expired.'
  }
})
</script>

<template>
  <div class="dochub-aurora grid min-h-screen place-items-center px-6">
    <div
      class="w-full max-w-sm rounded-2xl border border-border/80 bg-card/70 p-8 text-center shadow-2xl backdrop-blur-xl"
    >
      <div
        class="mx-auto mb-4 grid size-12 place-items-center rounded-full"
        :class="state === 'error' ? 'bg-destructive/15 text-destructive' : 'bg-primary/15 text-primary'"
      >
        <Loader2Icon v-if="state === 'verifying'" class="size-6 animate-spin" />
        <TriangleAlertIcon v-else class="size-6" />
      </div>
      <h1 class="text-lg font-semibold tracking-tight">
        {{ state === 'verifying' ? 'Signing you in' : 'Link problem' }}
      </h1>
      <p class="mt-1.5 text-sm text-muted-foreground">{{ message }}</p>
      <Button v-if="state === 'error'" class="mt-5" @click="router.replace('/login')">
        Back to sign in
      </Button>
    </div>
  </div>
</template>
