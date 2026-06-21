<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { Editor } from '@tiptap/vue-3'
import {
  CheckIcon,
  CornerDownRightIcon,
  MessageSquareIcon,
  SendIcon,
  TextQuoteIcon,
  XIcon,
} from '@lucide/vue'
import { toast } from 'vue-sonner'
import { Avatar, AvatarFallback } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import EmptyState from '@/components/common/EmptyState.vue'
import { Skeleton } from '@/components/ui/skeleton'
import {
  listComments,
  addComment,
  resolveComment,
  type CommentResponse,
} from '@/features/comments/comments.api'
import { initials, colorFromId, relativeTime } from '@/lib/format'

const props = defineProps<{ documentId: string; editor?: Editor }>()

interface Anchor {
  from: number
  to: number
  text: string
}

const comments = ref<CommentResponse[]>([])
const loading = ref(true)
const draft = ref('')
const replyTo = ref<string | null>(null)
const replyDraft = ref('')
const posting = ref(false)

// The most recent non-empty selection in the editor, offered as a comment anchor.
const pendingAnchor = ref<Anchor | null>(null)

function onSelectionUpdate() {
  const editor = props.editor
  if (!editor) return
  const { from, to, empty } = editor.state.selection
  if (empty) return // keep the last non-empty selection as the pending anchor
  const text = editor.state.doc.textBetween(from, to, ' ').trim()
  if (text) pendingAnchor.value = { from, to, text }
}

watch(
  () => props.editor,
  (editor) => editor?.on('selectionUpdate', onSelectionUpdate),
  { immediate: true },
)
onBeforeUnmount(() => props.editor?.off('selectionUpdate', onSelectionUpdate))

const threads = computed(() => {
  const roots = comments.value.filter((c) => !c.parentCommentId)
  return roots.map((root) => ({
    root,
    replies: comments.value.filter((c) => c.parentCommentId === root.id),
  }))
})

const openCount = computed(() => comments.value.filter((c) => c.status !== 'RESOLVED').length)

function anchorOf(comment: CommentResponse): Anchor | null {
  if (!comment.anchorJson) return null
  try {
    const parsed = JSON.parse(comment.anchorJson) as Partial<Anchor>
    if (typeof parsed.from === 'number' && typeof parsed.to === 'number') {
      return { from: parsed.from, to: parsed.to, text: parsed.text ?? '' }
    }
  } catch {
    /* ignore malformed anchors */
  }
  return null
}

function jumpTo(comment: CommentResponse) {
  const anchor = anchorOf(comment)
  if (!anchor || !props.editor) return
  const size = props.editor.state.doc.content.size
  const from = Math.min(anchor.from, size)
  const to = Math.min(anchor.to, size)
  props.editor.chain().focus().setTextSelection({ from, to }).scrollIntoView().run()
}

async function load() {
  loading.value = true
  try {
    comments.value = (await listComments(props.documentId)).comments
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not load comments')
  } finally {
    loading.value = false
  }
}

async function post() {
  if (!draft.value.trim()) return
  posting.value = true
  try {
    const anchorJson = pendingAnchor.value ? JSON.stringify(pendingAnchor.value) : undefined
    const created = await addComment(props.documentId, draft.value.trim(), { anchorJson })
    comments.value.push(created)
    draft.value = ''
    pendingAnchor.value = null
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not post comment')
  } finally {
    posting.value = false
  }
}

async function postReply(parentId: string) {
  if (!replyDraft.value.trim()) return
  posting.value = true
  try {
    const created = await addComment(props.documentId, replyDraft.value.trim(), {
      parentCommentId: parentId,
    })
    comments.value.push(created)
    replyDraft.value = ''
    replyTo.value = null
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not reply')
  } finally {
    posting.value = false
  }
}

async function resolve(comment: CommentResponse) {
  try {
    const updated = await resolveComment(props.documentId, comment.id)
    comment.status = updated.status
    toast.success('Comment resolved')
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not resolve')
  }
}

onMounted(load)
watch(() => props.documentId, load)
</script>

<template>
  <div class="flex h-full flex-col">
    <div class="flex items-center justify-between px-1 pb-3">
      <h2 class="flex items-center gap-2 text-sm font-semibold">
        <MessageSquareIcon class="size-4" /> Comments
      </h2>
      <span v-if="openCount" class="text-xs text-muted-foreground">{{ openCount }} open</span>
    </div>

    <div class="min-h-0 flex-1 space-y-3 overflow-y-auto pr-1">
      <div v-if="loading" class="space-y-2">
        <Skeleton v-for="i in 3" :key="i" class="h-20 rounded-lg" />
      </div>

      <EmptyState
        v-else-if="!threads.length"
        :icon="MessageSquareIcon"
        title="No comments"
        description="Select text in the document to comment on it, or start a general discussion below."
      />

      <div
        v-for="{ root, replies } in threads"
        :key="root.id"
        class="rounded-lg border border-border/70 bg-card/40 p-3"
        :class="root.status === 'RESOLVED' ? 'opacity-60' : ''"
      >
        <!-- anchored snippet -->
        <button
          v-if="anchorOf(root)"
          class="mb-2 flex w-full items-start gap-1.5 rounded border-l-2 border-primary/60 bg-primary/5 px-2 py-1 text-left text-xs text-muted-foreground transition-colors hover:bg-primary/10"
          title="Jump to the commented text"
          @click="jumpTo(root)"
        >
          <TextQuoteIcon class="mt-0.5 size-3 shrink-0 text-primary" />
          <span class="line-clamp-2 italic">{{ anchorOf(root)?.text }}</span>
        </button>

        <div class="flex items-start gap-2.5">
          <Avatar class="size-7">
            <AvatarFallback
              class="text-[10px] font-semibold"
              :style="{ backgroundColor: colorFromId(root.authorId), color: '#0b0b0d' }"
            >{{ initials(root.authorName) }}</AvatarFallback>
          </Avatar>
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-2">
              <span class="truncate text-sm font-medium">{{ root.authorName }}</span>
              <span class="text-xs text-muted-foreground">{{ relativeTime(root.createdAt) }}</span>
            </div>
            <p class="mt-0.5 whitespace-pre-wrap break-words text-sm">{{ root.body }}</p>
          </div>
          <button
            v-if="root.status !== 'RESOLVED'"
            class="grid size-6 shrink-0 place-items-center rounded text-muted-foreground hover:bg-accent hover:text-success"
            title="Resolve"
            @click="resolve(root)"
          >
            <CheckIcon class="size-4" />
          </button>
        </div>

        <!-- replies -->
        <div v-if="replies.length" class="mt-2 space-y-2 border-l border-border/70 pl-3">
          <div v-for="reply in replies" :key="reply.id" class="flex items-start gap-2">
            <Avatar class="size-6">
              <AvatarFallback
                class="text-[9px] font-semibold"
                :style="{ backgroundColor: colorFromId(reply.authorId), color: '#0b0b0d' }"
              >{{ initials(reply.authorName) }}</AvatarFallback>
            </Avatar>
            <div class="min-w-0 flex-1">
              <div class="flex items-center gap-2">
                <span class="truncate text-xs font-medium">{{ reply.authorName }}</span>
                <span class="text-[11px] text-muted-foreground">{{ relativeTime(reply.createdAt) }}</span>
              </div>
              <p class="whitespace-pre-wrap break-words text-sm">{{ reply.body }}</p>
            </div>
          </div>
        </div>

        <!-- reply box -->
        <div v-if="root.status !== 'RESOLVED'" class="mt-2">
          <button
            v-if="replyTo !== root.id"
            class="flex items-center gap-1 text-xs text-muted-foreground hover:text-foreground"
            @click="replyTo = root.id"
          >
            <CornerDownRightIcon class="size-3.5" /> Reply
          </button>
          <form v-else class="flex items-center gap-1.5" @submit.prevent="postReply(root.id)">
            <input
              v-model="replyDraft"
              autofocus
              placeholder="Reply…"
              class="h-8 flex-1 rounded-md border border-input bg-background px-2.5 text-sm outline-none focus:border-ring"
            />
            <Button type="submit" size="icon-sm" :disabled="posting"><SendIcon class="size-3.5" /></Button>
          </form>
        </div>
      </div>
    </div>

    <!-- new comment -->
    <form class="mt-3 border-t border-border pt-3" @submit.prevent="post">
      <div
        v-if="pendingAnchor"
        class="mb-2 flex items-start gap-1.5 rounded border-l-2 border-primary/60 bg-primary/5 px-2 py-1 text-xs"
      >
        <TextQuoteIcon class="mt-0.5 size-3 shrink-0 text-primary" />
        <span class="line-clamp-2 flex-1 italic text-muted-foreground">{{ pendingAnchor.text }}</span>
        <button type="button" class="shrink-0 text-muted-foreground hover:text-foreground" title="Comment on the whole document instead" @click="pendingAnchor = null">
          <XIcon class="size-3.5" />
        </button>
      </div>
      <div class="flex items-end gap-1.5">
        <textarea
          v-model="draft"
          rows="2"
          :placeholder="pendingAnchor ? 'Comment on the selected text…' : 'Add a comment…'"
          class="max-h-32 flex-1 resize-none rounded-md border border-input bg-background px-2.5 py-2 text-sm outline-none focus:border-ring"
          @keydown.enter.exact.prevent="post"
        />
        <Button type="submit" size="icon" :disabled="posting || !draft.trim()">
          <SendIcon class="size-4" />
        </Button>
      </div>
    </form>
  </div>
</template>
