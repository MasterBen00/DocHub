<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import type { Editor } from '@tiptap/vue-3'

const props = defineProps<{ editor: Editor | undefined }>()

interface Heading {
  level: number
  text: string
  pos: number
}

const headings = ref<Heading[]>([])

function rebuild() {
  if (!props.editor) {
    headings.value = []
    return
  }
  const items: Heading[] = []
  props.editor.state.doc.descendants((node, pos) => {
    if (node.type.name === 'heading') {
      items.push({ level: node.attrs.level as number, text: node.textContent || 'Untitled', pos })
    }
  })
  headings.value = items
}

function jump(pos: number) {
  if (!props.editor) return
  props.editor.chain().focus().setTextSelection(pos + 1).run()
  const dom = props.editor.view.domAtPos(pos + 1).node as HTMLElement
  ;(dom?.parentElement ?? dom)?.scrollIntoView?.({ behavior: 'smooth', block: 'center' })
}

watch(
  () => props.editor,
  (ed) => {
    if (ed) {
      ed.on('update', rebuild)
      rebuild()
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => props.editor?.off('update', rebuild))
</script>

<template>
  <div>
    <p class="mb-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">Outline</p>
    <nav v-if="headings.length" class="flex flex-col gap-0.5 text-sm">
      <button
        v-for="(h, i) in headings"
        :key="i"
        class="truncate rounded px-2 py-1 text-left text-muted-foreground transition-colors hover:bg-accent hover:text-foreground"
        :style="{ paddingLeft: `${(h.level - 1) * 12 + 8}px` }"
        @click="jump(h.pos)"
      >
        {{ h.text }}
      </button>
    </nav>
    <p v-else class="text-sm text-muted-foreground">Headings appear here as you write.</p>
  </div>
</template>
