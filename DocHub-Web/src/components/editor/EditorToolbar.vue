<script setup lang="ts">
import { ref } from 'vue'
import type { Editor } from '@tiptap/vue-3'
import { toast } from 'vue-sonner'
import { uploadDocumentImage } from '@/features/documents/documents.api'
import {
  BoldIcon,
  ItalicIcon,
  StrikethroughIcon,
  CodeIcon,
  Heading1Icon,
  Heading2Icon,
  Heading3Icon,
  ListIcon,
  ListOrderedIcon,
  QuoteIcon,
  MinusIcon,
  LinkIcon,
  ImageIcon,
  Undo2Icon,
  Redo2Icon,
  Loader2Icon,
} from '@lucide/vue'

const props = defineProps<{ editor: Editor | undefined; documentId?: string }>()

const fileInput = ref<HTMLInputElement | null>(null)
const uploading = ref(false)

function setLink() {
  if (!props.editor) return
  const prev = props.editor.getAttributes('link').href as string | undefined
  const url = window.prompt('Link URL', prev ?? 'https://')
  if (url === null) return
  if (url === '') {
    props.editor.chain().focus().unsetLink().run()
    return
  }
  props.editor.chain().focus().extendMarkRange('link').setLink({ href: url }).run()
}

function addImage() {
  if (props.documentId) {
    fileInput.value?.click() // upload from device
  } else {
    const url = window.prompt('Image URL')
    if (url) props.editor?.chain().focus().setImage({ src: url }).run()
  }
}

async function onImageChosen(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file || !props.documentId || !props.editor) return
  uploading.value = true
  try {
    const { url } = await uploadDocumentImage(props.documentId, file)
    props.editor.chain().focus().setImage({ src: url }).run()
  } catch (err) {
    toast.error(err instanceof Error ? err.message : 'Could not upload image')
  } finally {
    uploading.value = false
    if (fileInput.value) fileInput.value.value = ''
  }
}
</script>

<template>
  <div
    v-if="editor"
    class="sticky top-0 z-10 flex flex-wrap items-center gap-0.5 border-b border-border bg-background/80 px-2 py-1.5 backdrop-blur"
  >
    <button class="tb" :class="{ on: editor.isActive('bold') }" title="Bold (⌘B)" @click="editor.chain().focus().toggleBold().run()"><BoldIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('italic') }" title="Italic (⌘I)" @click="editor.chain().focus().toggleItalic().run()"><ItalicIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('strike') }" title="Strikethrough" @click="editor.chain().focus().toggleStrike().run()"><StrikethroughIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('code') }" title="Inline code" @click="editor.chain().focus().toggleCode().run()"><CodeIcon class="size-4" /></button>

    <span class="tb-sep" />

    <button class="tb" :class="{ on: editor.isActive('heading', { level: 1 }) }" title="Heading 1" @click="editor.chain().focus().toggleHeading({ level: 1 }).run()"><Heading1Icon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('heading', { level: 2 }) }" title="Heading 2" @click="editor.chain().focus().toggleHeading({ level: 2 }).run()"><Heading2Icon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('heading', { level: 3 }) }" title="Heading 3" @click="editor.chain().focus().toggleHeading({ level: 3 }).run()"><Heading3Icon class="size-4" /></button>

    <span class="tb-sep" />

    <button class="tb" :class="{ on: editor.isActive('bulletList') }" title="Bullet list" @click="editor.chain().focus().toggleBulletList().run()"><ListIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('orderedList') }" title="Numbered list" @click="editor.chain().focus().toggleOrderedList().run()"><ListOrderedIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('blockquote') }" title="Quote" @click="editor.chain().focus().toggleBlockquote().run()"><QuoteIcon class="size-4" /></button>
    <button class="tb" :class="{ on: editor.isActive('codeBlock') }" title="Code block" @click="editor.chain().focus().toggleCodeBlock().run()"><CodeIcon class="size-4" /></button>
    <button class="tb" title="Divider" @click="editor.chain().focus().setHorizontalRule().run()"><MinusIcon class="size-4" /></button>

    <span class="tb-sep" />

    <button class="tb" :class="{ on: editor.isActive('link') }" title="Link" @click="setLink"><LinkIcon class="size-4" /></button>
    <button class="tb" title="Insert image" :disabled="uploading" @click="addImage">
      <Loader2Icon v-if="uploading" class="size-4 animate-spin" />
      <ImageIcon v-else class="size-4" />
    </button>
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      class="hidden"
      @change="onImageChosen"
    />

    <span class="tb-sep" />

    <button class="tb" title="Undo (⌘Z)" :disabled="!editor.can().undo()" @click="editor.chain().focus().undo().run()"><Undo2Icon class="size-4" /></button>
    <button class="tb" title="Redo (⌘⇧Z)" :disabled="!editor.can().redo()" @click="editor.chain().focus().redo().run()"><Redo2Icon class="size-4" /></button>
  </div>
</template>

<style scoped>
.tb {
  display: grid;
  place-items: center;
  height: 2rem;
  width: 2rem;
  border-radius: 0.5rem;
  color: var(--muted-foreground);
  transition: background-color 0.12s, color 0.12s;
}
.tb:hover:not(:disabled) {
  background: var(--accent);
  color: var(--accent-foreground);
}
.tb:disabled {
  opacity: 0.4;
}
.tb.on {
  background: color-mix(in oklab, var(--primary) 18%, transparent);
  color: var(--primary);
}
.tb-sep {
  width: 1px;
  height: 1.25rem;
  margin: 0 0.25rem;
  background: var(--border);
}
</style>
