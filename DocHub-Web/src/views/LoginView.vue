<script setup lang="ts">
import { ref } from 'vue'
import { ArrowRightIcon, MailIcon, SparklesIcon, CheckCircle2Icon } from '@lucide/vue'
import { requestMagicLink } from '@/features/auth/auth.api'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'

const email = ref('')
const loading = ref(false)
const sent = ref(false)
const message = ref('')
const devLink = ref<string | null>(null)
const error = ref('')

async function submit() {
  if (!email.value.trim()) return
  loading.value = true
  error.value = ''
  try {
    const res = await requestMagicLink(email.value.trim())
    sent.value = true
    message.value = res.message
    devLink.value = res.devMagicLink ?? null
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Could not send the magic link'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="dochub-aurora relative grid min-h-screen place-items-center overflow-hidden px-6">
    <!-- decorative grid -->
    <div
      class="pointer-events-none absolute inset-0 opacity-[0.04]"
      style="background-image: linear-gradient(var(--border) 1px, transparent 1px), linear-gradient(90deg, var(--border) 1px, transparent 1px); background-size: 56px 56px;"
    />

    <div class="relative w-full max-w-md">
      <div class="mb-8 flex items-center gap-2.5">
        <span
          class="grid size-9 place-items-center rounded-lg bg-primary font-bold text-primary-foreground shadow-lg shadow-primary/30"
        >D</span>
        <span class="text-lg font-semibold tracking-tight">DocHub</span>
      </div>

      <div class="rounded-2xl border border-border/80 bg-card/70 p-8 shadow-2xl backdrop-blur-xl">
        <Transition
          mode="out-in"
          enter-active-class="transition duration-300 ease-out"
          enter-from-class="opacity-0 translate-y-2"
        >
          <div v-if="!sent" key="form">
            <div class="mb-1 inline-flex items-center gap-1.5 text-xs font-medium text-primary">
              <SparklesIcon class="size-3.5" />
              Passwordless sign-in
            </div>
            <h1 class="text-2xl font-semibold tracking-tight">Welcome to DocHub</h1>
            <p class="mt-1.5 text-sm text-muted-foreground">
              Enter your email and we'll send you a secure magic link — no password required.
            </p>

            <form class="mt-6 space-y-3" @submit.prevent="submit">
              <div class="relative">
                <MailIcon
                  class="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
                />
                <Input
                  v-model="email"
                  type="email"
                  required
                  placeholder="you@company.com"
                  class="h-11 pl-9"
                  autocomplete="email"
                />
              </div>
              <p v-if="error" class="text-sm text-destructive">{{ error }}</p>
              <Button type="submit" class="h-11 w-full gap-2" :disabled="loading">
                {{ loading ? 'Sending…' : 'Send magic link' }}
                <ArrowRightIcon v-if="!loading" class="size-4" />
              </Button>
            </form>
          </div>

          <div v-else key="sent" class="text-center">
            <div
              class="mx-auto mb-4 grid size-12 place-items-center rounded-full bg-success/15 text-success"
            >
              <CheckCircle2Icon class="size-6" />
            </div>
            <h1 class="text-xl font-semibold tracking-tight">Check your inbox</h1>
            <p class="mt-1.5 text-sm text-muted-foreground">{{ message }}</p>

            <div
              v-if="devLink"
              class="mt-5 rounded-lg border border-primary/30 bg-primary/5 p-4 text-left"
            >
              <p class="text-xs font-semibold uppercase tracking-wide text-primary">
                Dev mode — instant link
              </p>
              <p class="mt-1 text-xs text-muted-foreground">
                Email isn't configured, so use this link directly:
              </p>
              <a
                :href="devLink"
                class="mt-2 block truncate rounded bg-background/60 px-2 py-1.5 font-mono text-xs text-primary hover:underline"
              >{{ devLink }}</a>
            </div>

            <Button variant="ghost" size="sm" class="mt-5" @click="sent = false">
              Use a different email
            </Button>
          </div>
        </Transition>
      </div>

      <p class="mt-6 text-center text-xs text-muted-foreground">
        Real-time collaborative documents · workspaces · version history
      </p>
    </div>
  </div>
</template>
