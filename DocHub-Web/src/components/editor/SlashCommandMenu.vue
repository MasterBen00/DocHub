<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch, type Component } from 'vue'
import type { Editor } from '@tiptap/vue-3'
import {
  Heading1Icon,
  Heading2Icon,
  Heading3Icon,
  ListIcon,
  ListOrderedIcon,
  QuoteIcon,
  CodeIcon,
  MinusIcon,
} from '@lucide/vue'

const props = defineProps<{ editor: Editor | undefined }>()

interface Item {
  label: string
  icon: Component
  run: (editor: Editor) => void
}

const ITEMS: Item[] = [
  { label: 'Heading 1', icon: Heading1Icon, run: (e) => e.chain().focus().toggleHeading({ level: 1 }).run() },
  { label: 'Heading 2', icon: Heading2Icon, run: (e) => e.chain().focus().toggleHeading({ level: 2 }).run() },
  { label: 'Heading 3', icon: Heading3Icon, run: (e) => e.chain().focus().toggleHeading({ level: 3 }).run() },
  { label: 'Bullet list', icon: ListIcon, run: (e) => e.chain().focus().toggleBulletList().run() },
  { label: 'Numbered list', icon: ListOrderedIcon, run: (e) => e.chain().focus().toggleOrderedList().run() },
  { label: 'Quote', icon: QuoteIcon, run: (e) => e.chain().focus().toggleBlockquote().run() },
  { label: 'Code block', icon: CodeIcon, run: (e) => e.chain().focus().toggleCodeBlock().run() },
  { label: 'Divider', icon: MinusIcon, run: (e) => e.chain().focus().setHorizontalRule().run() },
]

const open = ref(false)
const pos = ref({ x: 0, y: 0 })
const slashAt = ref<number | null>(null) // position of the "/" character
const query = ref('')
const activeIndex = ref(0)

const filtered = computed(() =>
  ITEMS.filter((i) => i.label.toLowerCase().includes(query.value.toLowerCase())),
)

function close() {
  open.value = false
  slashAt.value = null
  query.value = ''
  activeIndex.value = 0
}

function check() {
  const editor = props.editor
  if (!editor) return close()
  const { selection } = editor.state
  if (!selection.empty) return close()
  const $from = selection.$from
  if ($from.parent.type.name !== 'paragraph') return close()

  const caret = $from.pos
  const before = $from.parent.textBetween(0, $from.parentOffset)
  const slashIdx = before.lastIndexOf('/')
  if (slashIdx === -1) return close()
  // The "/" must start a command token: at block start or after whitespace.
  const prevChar = slashIdx === 0 ? '' : before.charAt(slashIdx - 1)
  if (prevChar !== '' && !/\s/.test(prevChar)) return close()
  const token = before.slice(slashIdx) // "/query"
  if (/\s/.test(token)) return close()

  slashAt.value = caret - token.length // absolute position of the "/"
  query.value = token.slice(1)
  activeIndex.value = 0
  const coords = editor.view.coordsAtPos(caret)
  pos.value = { x: coords.left, y: coords.bottom + 6 }
  open.value = true
}

function select(item: Item) {
  const editor = props.editor
  if (!editor || slashAt.value == null) return
  const caret = editor.state.selection.$from.pos
  editor.chain().focus().deleteRange({ from: slashAt.value, to: caret }).run()
  item.run(editor)
  close()
}

function onKeydown(event: KeyboardEvent) {
  if (!open.value || !filtered.value.length) return
  if (event.key === 'ArrowDown') {
    event.preventDefault()
    activeIndex.value = (activeIndex.value + 1) % filtered.value.length
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    activeIndex.value = (activeIndex.value - 1 + filtered.value.length) % filtered.value.length
  } else if (event.key === 'Enter') {
    event.preventDefault()
    select(filtered.value[activeIndex.value]!)
  } else if (event.key === 'Escape') {
    close()
  }
}

watch(
  () => props.editor,
  (editor) => {
    if (!editor) return
    editor.on('update', check)
    editor.on('selectionUpdate', check)
    editor.view.dom.addEventListener('keydown', onKeydown, true)
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  const editor = props.editor
  editor?.off('update', check)
  editor?.off('selectionUpdate', check)
  editor?.view?.dom?.removeEventListener('keydown', onKeydown, true)
})
</script>

<template>
  <div
    v-if="open && filtered.length"
    class="fixed z-50 w-56 overflow-hidden rounded-lg border border-border bg-popover p-1 shadow-xl"
    :style="{ left: `${pos.x}px`, top: `${pos.y}px` }"
  >
    <button
      v-for="(item, i) in filtered"
      :key="item.label"
      class="flex w-full items-center gap-2.5 rounded-md px-2 py-1.5 text-left text-sm transition-colors"
      :class="i === activeIndex ? 'bg-accent text-accent-foreground' : 'text-foreground hover:bg-accent/60'"
      @mouseenter="activeIndex = i"
      @mousedown.prevent="select(item)"
    >
      <component :is="item.icon" class="size-4 text-muted-foreground" />
      {{ item.label }}
    </button>
  </div>
</template>
