<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MonitorIcon, LogOutIcon, ShieldIcon, UploadIcon, Loader2Icon, CheckIcon } from '@lucide/vue'
import { toast } from 'vue-sonner'
import PageHeader from '@/components/common/PageHeader.vue'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { Separator } from '@/components/ui/separator'
import { listSessions, logoutAll, type SessionsResponse } from '@/features/auth/auth.api'
import { updateProfile, uploadAvatar } from '@/features/users/users.api'
import { useAuthStore } from '@/stores/auth'
import { relativeTime } from '@/lib/format'

const auth = useAuthStore()
const router = useRouter()
const sessions = ref<SessionsResponse['sessions']>([])
const loading = ref(true)

const displayName = ref(auth.user?.displayName ?? '')
const savingName = ref(false)
const uploadingAvatar = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

async function loadSessions() {
  loading.value = true
  try {
    sessions.value = (await listSessions()).sessions
  } finally {
    loading.value = false
  }
}

onMounted(loadSessions)

async function saveName() {
  if (!displayName.value.trim() || displayName.value.trim() === auth.user?.displayName) return
  savingName.value = true
  try {
    const profile = await updateProfile(displayName.value.trim())
    auth.updateUser({ displayName: profile.displayName })
    toast.success('Profile updated')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not update profile')
  } finally {
    savingName.value = false
  }
}

function pickAvatar() {
  fileInput.value?.click()
}

async function onAvatarChosen(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  uploadingAvatar.value = true
  try {
    const profile = await uploadAvatar(file)
    auth.updateUser({ avatarUrl: profile.avatarUrl ?? undefined })
    toast.success('Avatar updated')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not upload avatar')
  } finally {
    uploadingAvatar.value = false
    if (fileInput.value) fileInput.value.value = ''
  }
}

async function signOut() {
  await auth.logout()
  router.push('/login')
}

async function signOutEverywhere() {
  try {
    await logoutAll()
    toast.success('Signed out of all other sessions')
    await loadSessions()
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not sign out everywhere')
  }
}
</script>

<template>
  <div class="mx-auto w-full max-w-3xl px-6 py-8 sm:px-8 sm:py-10">
    <PageHeader eyebrow="Account" title="Settings" subtitle="Manage your profile and active sessions.">
      <template #actions>
        <Button variant="outline" size="sm" class="gap-2" @click="signOut">
          <LogOutIcon class="size-4" /> Sign out
        </Button>
      </template>
    </PageHeader>

    <!-- Profile -->
    <section class="mt-8 rounded-xl border border-border/70 bg-card/40 p-6">
      <h2 class="text-sm font-semibold uppercase tracking-wide text-muted-foreground">Profile</h2>

      <div class="mt-5 flex flex-col gap-6 sm:flex-row sm:items-start">
        <!-- Avatar -->
        <div class="flex flex-col items-center gap-3">
          <div class="relative">
            <UserAvatar
              class="size-20 text-2xl"
              :name="auth.user?.displayName"
              :email="auth.user?.email"
              :id="auth.user?.id"
              :avatar-url="auth.user?.avatarUrl"
            />
            <div
              v-if="uploadingAvatar"
              class="absolute inset-0 grid place-items-center rounded-full bg-black/60"
            >
              <Loader2Icon class="size-5 animate-spin text-white" />
            </div>
          </div>
          <Button variant="outline" size="sm" class="gap-1.5" :disabled="uploadingAvatar" @click="pickAvatar">
            <UploadIcon class="size-3.5" /> Change
          </Button>
          <input
            ref="fileInput"
            type="file"
            accept="image/png,image/jpeg,image/gif,image/webp"
            class="hidden"
            @change="onAvatarChosen"
          />
        </div>

        <!-- Fields -->
        <div class="flex-1 space-y-4">
          <div class="space-y-1.5">
            <Label for="displayName">Display name</Label>
            <div class="flex gap-2">
              <Input id="displayName" v-model="displayName" maxlength="160" @keydown.enter="saveName" />
              <Button
                class="gap-1.5"
                :disabled="savingName || !displayName.trim() || displayName.trim() === auth.user?.displayName"
                @click="saveName"
              >
                <Loader2Icon v-if="savingName" class="size-4 animate-spin" />
                <CheckIcon v-else class="size-4" />
                Save
              </Button>
            </div>
          </div>
          <div class="space-y-1.5">
            <Label>Email</Label>
            <Input :model-value="auth.user?.email ?? ''" readonly class="text-muted-foreground" />
            <p class="text-xs text-muted-foreground">Your email is your passwordless identity and can't be changed here.</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Sessions -->
    <section class="mt-6 rounded-xl border border-border/70 bg-card/40 p-6">
      <div class="flex items-center justify-between">
        <h2 class="text-sm font-semibold uppercase tracking-wide text-muted-foreground">
          Active sessions
        </h2>
        <Button variant="ghost" size="sm" class="gap-2 text-destructive hover:text-destructive" @click="signOutEverywhere">
          <ShieldIcon class="size-4" /> Sign out everywhere
        </Button>
      </div>

      <div v-if="loading" class="mt-4 space-y-2">
        <Skeleton v-for="i in 2" :key="i" class="h-14 rounded-lg" />
      </div>
      <div v-else class="mt-4 space-y-1">
        <template v-for="(session, i) in sessions" :key="session.id">
          <Separator v-if="i > 0" class="my-1" />
          <div class="flex items-center gap-3 py-2">
            <span class="grid size-9 place-items-center rounded-lg bg-muted text-muted-foreground">
              <MonitorIcon class="size-4" />
            </span>
            <div class="min-w-0 flex-1">
              <p class="truncate text-sm font-medium">{{ session.deviceLabel || 'Unknown device' }}</p>
              <p class="text-xs text-muted-foreground">Last active {{ relativeTime(session.lastSeenAt) }}</p>
            </div>
          </div>
        </template>
      </div>
    </section>
  </div>
</template>
