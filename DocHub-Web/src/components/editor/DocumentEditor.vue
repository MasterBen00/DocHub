<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'
import { useEditor, EditorContent } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import Placeholder from '@tiptap/extension-placeholder'
import Image from '@tiptap/extension-image'
import Link from '@tiptap/extension-link'
import Collaboration from '@tiptap/extension-collaboration'
import CollaborationCaret from '@tiptap/extension-collaboration-caret'
import type { Editor } from '@tiptap/vue-3'
import * as Y from 'yjs'
import EditorToolbar from './EditorToolbar.vue'
import SlashCommandMenu from './SlashCommandMenu.vue'
import type { YjsWebsocketProvider } from '@/features/collaboration/YjsWebsocketProvider'

const props = defineProps<{
  doc: Y.Doc
  provider: YjsWebsocketProvider
  user: { name: string; color: string }
  documentId?: string
  editable?: boolean
}>()

const emit = defineEmits<{ ready: [editor: Editor]; change: [] }>()

const editor = useEditor({
  editable: props.editable ?? true,
  extensions: [
    StarterKit.configure({
      undoRedo: false, // Collaboration provides its own shared history
      link: false, // configured explicitly below
    }),
    Link.configure({ openOnClick: false, autolink: true, HTMLAttributes: { rel: 'noopener' } }),
    Image.configure({ inline: false, HTMLAttributes: { class: 'rounded-lg border border-border' } }),
    Placeholder.configure({
      placeholder: "Write something, or press '/' for commands…",
    }),
    Collaboration.configure({ document: props.doc }),
    CollaborationCaret.configure({
      provider: props.provider,
      user: props.user,
    }),
  ],
  editorProps: {
    attributes: {
      class:
        'prose-dochub mx-auto max-w-3xl px-6 py-10 focus:outline-none min-h-[60vh]',
    },
  },
  onCreate: ({ editor }) => {
    // TipTap v3 + Collaboration can mount read-only on first paint; force editable.
    editor.setEditable(true)
    emit('ready', editor as Editor)
  },
  onUpdate: () => emit('change'),
})

watch(
  () => props.editable,
  (value) => {
    if (value !== undefined) editor.value?.setEditable(value)
  },
)

onBeforeUnmount(() => editor.value?.destroy())
</script>

<template>
  <div class="flex h-full flex-col">
    <EditorToolbar :editor="editor" :document-id="documentId" />
    <div class="min-h-0 flex-1 overflow-y-auto">
      <EditorContent :editor="editor" />
      <SlashCommandMenu :editor="editor" />
    </div>
  </div>
</template>
