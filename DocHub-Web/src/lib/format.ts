/** Two-letter initials from a display name or email. */
export function initials(value: string | null | undefined): string {
  if (!value) return '?'
  const name = value.includes('@') ? value.split('@')[0]! : value
  const parts = name.trim().split(/[\s._-]+/).filter(Boolean)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0]!.slice(0, 2).toUpperCase()
  return (parts[0]![0]! + parts[parts.length - 1]![0]!).toUpperCase()
}

/** Compact relative time, e.g. "just now", "4m", "3h", "2d", or a date. */
export function relativeTime(iso: string | null | undefined): string {
  if (!iso) return ''
  const then = new Date(iso).getTime()
  if (Number.isNaN(then)) return ''
  const diff = Date.now() - then
  const sec = Math.round(diff / 1000)
  if (sec < 45) return 'just now'
  const min = Math.round(sec / 60)
  if (min < 60) return `${min}m ago`
  const hr = Math.round(min / 60)
  if (hr < 24) return `${hr}h ago`
  const day = Math.round(hr / 24)
  if (day < 7) return `${day}d ago`
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
}

/** Deterministic accent color (oklch hue) from an id, for avatars/cursors. */
export function colorFromId(id: string): string {
  let hash = 0
  for (let i = 0; i < id.length; i++) hash = (hash * 31 + id.charCodeAt(i)) | 0
  const hue = Math.abs(hash) % 360
  return `oklch(0.68 0.17 ${hue})`
}

/** Render a JSON notification payload into a short human sentence. */
export function describeNotification(type: string, payload: string): string {
  let data: Record<string, unknown> = {}
  try {
    data = JSON.parse(payload) as Record<string, unknown>
  } catch {
    /* payload may be empty or non-JSON */
  }
  switch (type) {
    case 'COMMENT_ADDED':
      return 'New comment on a document you collaborate on'
    case 'DOCUMENT_UPDATED':
      return 'A document was updated'
    case 'DOCUMENT_CREATED':
      return 'A new document was created'
    default:
      return type.replaceAll('_', ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase())
  }
}
