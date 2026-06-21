<script setup lang="ts">
import { useRouter } from 'vue-router'
import {
  FileTextIcon,
  StarIcon,
  MoreHorizontalIcon,
  CopyIcon,
  ArchiveIcon,
  ArchiveRestoreIcon,
} from '@lucide/vue'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { relativeTime } from '@/lib/format'
import type { DocumentResponse } from '@/features/documents/documents.api'

const props = defineProps<{ doc: DocumentResponse }>()
const emit = defineEmits<{
  favorite: [doc: DocumentResponse]
  archive: [doc: DocumentResponse]
  restore: [doc: DocumentResponse]
  duplicate: [doc: DocumentResponse]
}>()

const router = useRouter()

function open() {
  router.push(`/documents/${props.doc.id}`)
}
</script>

<template>
  <div
    class="group relative flex flex-col rounded-xl border border-border/70 bg-card/50 p-4 transition-all hover:-translate-y-0.5 hover:border-border hover:bg-card hover:shadow-lg"
  >
    <div class="flex items-start justify-between">
      <button
        class="grid size-9 place-items-center rounded-lg bg-primary/10 text-primary ring-1 ring-inset ring-primary/15"
        @click="open"
      >
        <FileTextIcon class="size-4.5" />
      </button>
      <div class="flex items-center gap-0.5">
        <button
          class="grid size-7 place-items-center rounded-md text-muted-foreground transition-colors hover:bg-accent hover:text-foreground"
          :aria-label="doc.favorite ? 'Unfavorite' : 'Favorite'"
          @click.stop="emit('favorite', doc)"
        >
          <StarIcon class="size-4" :class="doc.favorite ? 'fill-warning text-warning' : ''" />
        </button>
        <DropdownMenu>
          <DropdownMenuTrigger as-child>
            <button
              class="grid size-7 place-items-center rounded-md text-muted-foreground opacity-0 transition-all hover:bg-accent hover:text-foreground focus:opacity-100 group-hover:opacity-100"
              aria-label="More actions"
              @click.stop
            >
              <MoreHorizontalIcon class="size-4" />
            </button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            <DropdownMenuItem @select="emit('duplicate', doc)">
              <CopyIcon class="size-4" /> Duplicate
            </DropdownMenuItem>
            <DropdownMenuItem v-if="doc.status === 'ACTIVE'" @select="emit('archive', doc)">
              <ArchiveIcon class="size-4" /> Archive
            </DropdownMenuItem>
            <DropdownMenuItem v-else @select="emit('restore', doc)">
              <ArchiveRestoreIcon class="size-4" /> Restore
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </div>

    <button class="mt-3 text-left" @click="open">
      <h3 class="line-clamp-1 font-medium tracking-tight">{{ doc.title || 'Untitled document' }}</h3>
      <p class="mt-1 line-clamp-2 text-sm text-muted-foreground">
        {{ doc.content?.trim() || 'No content yet' }}
      </p>
    </button>

    <div class="mt-3 flex items-center gap-2 text-xs text-muted-foreground">
      <span>Edited {{ relativeTime(doc.updatedAt) }}</span>
      <span
        v-if="doc.status === 'ARCHIVED'"
        class="rounded bg-muted px-1.5 py-0.5 font-medium text-muted-foreground"
      >Archived</span>
    </div>
  </div>
</template>
