import * as Y from 'yjs'
import {
  Awareness,
  applyAwarenessUpdate,
  encodeAwarenessUpdate,
  removeAwarenessStates,
} from 'y-protocols/awareness'
import { toBase64, fromBase64 } from 'lib0/buffer'

export type ConnectionStatus = 'connecting' | 'connected' | 'disconnected'

export interface CollaboratorIdentity {
  name: string
  color: string
}

interface ProviderOptions {
  /** Base WS origin, e.g. ws://localhost:8080 */
  url: string
  documentId: string
  doc: Y.Doc
  user: CollaboratorIdentity
  /** Bearer access token, appended as a query param for handshake auth. */
  token?: string | null
}

/**
 * Minimal Yjs provider speaking DocHub's text protocol over a single socket:
 *   - "yjs:<base64>"        full document state (Y.encodeStateAsUpdate)
 *   - "awareness:<base64>"  awareness (cursor/presence) updates
 *
 * The backend persists the latest "yjs:" state and rebroadcasts both message
 * kinds to other peers, and replays stored state to a freshly connected client.
 */
export class YjsWebsocketProvider {
  readonly doc: Y.Doc
  readonly awareness: Awareness
  status: ConnectionStatus = 'disconnected'
  synced = false

  private ws: WebSocket | null = null
  private readonly opts: ProviderOptions
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private sendTimer: ReturnType<typeof setTimeout> | null = null
  private destroyed = false
  private statusListeners = new Set<(s: ConnectionStatus) => void>()
  private syncListeners = new Set<(synced: boolean) => void>()

  constructor(opts: ProviderOptions) {
    this.opts = opts
    this.doc = opts.doc
    this.awareness = new Awareness(opts.doc)
    this.awareness.setLocalStateField('user', opts.user)

    this.doc.on('update', this.onDocUpdate)
    this.awareness.on('update', this.onAwarenessUpdate)
    window.addEventListener('beforeunload', this.onBeforeUnload)
    this.connect()
  }

  onStatus(cb: (s: ConnectionStatus) => void) {
    this.statusListeners.add(cb)
    return () => this.statusListeners.delete(cb)
  }

  onSynced(cb: (synced: boolean) => void) {
    this.syncListeners.add(cb)
    return () => this.syncListeners.delete(cb)
  }

  private setStatus(status: ConnectionStatus) {
    this.status = status
    this.statusListeners.forEach((cb) => cb(status))
  }

  private connect() {
    if (this.destroyed) return
    this.setStatus('connecting')
    const token = this.opts.token ? `?access_token=${encodeURIComponent(this.opts.token)}` : ''
    const ws = new WebSocket(`${this.opts.url}/ws/documents/${this.opts.documentId}${token}`)
    this.ws = ws

    ws.onopen = () => {
      this.setStatus('connected')
      // Push our current state so the server and peers converge on us.
      this.sendState()
      this.broadcastAwareness([this.doc.clientID])
    }

    ws.onmessage = (event) => {
      const data = typeof event.data === 'string' ? event.data : ''
      if (data.startsWith('yjs:')) {
        const update = fromBase64(data.slice(4))
        Y.applyUpdate(this.doc, update, this)
        if (!this.synced) {
          this.synced = true
          this.syncListeners.forEach((cb) => cb(true))
        }
      } else if (data.startsWith('awareness:')) {
        applyAwarenessUpdate(this.awareness, fromBase64(data.slice(10)), this)
      }
    }

    ws.onclose = () => {
      this.ws = null
      if (this.destroyed) return
      this.setStatus('disconnected')
      this.scheduleReconnect()
    }

    ws.onerror = () => ws.close()
  }

  private scheduleReconnect() {
    if (this.reconnectTimer || this.destroyed) return
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, 1500)
  }

  private onDocUpdate = (_update: Uint8Array, origin: unknown) => {
    if (origin === this) return // remote-applied update, do not echo
    this.queueSend()
  }

  /** Debounce keystrokes into a single full-state push. */
  private queueSend() {
    if (this.sendTimer) return
    this.sendTimer = setTimeout(() => {
      this.sendTimer = null
      this.sendState()
    }, 200)
  }

  private sendState() {
    if (this.ws?.readyState !== WebSocket.OPEN) return
    const state = Y.encodeStateAsUpdate(this.doc)
    this.ws.send(`yjs:${toBase64(state)}`)
  }

  private onAwarenessUpdate = (
    { added, updated, removed }: { added: number[]; updated: number[]; removed: number[] },
    origin: unknown,
  ) => {
    if (origin === this) return
    this.broadcastAwareness([...added, ...updated, ...removed])
  }

  private broadcastAwareness(clients: number[]) {
    if (this.ws?.readyState !== WebSocket.OPEN || clients.length === 0) return
    const update = encodeAwarenessUpdate(this.awareness, clients)
    this.ws.send(`awareness:${toBase64(update)}`)
  }

  private onBeforeUnload = () => {
    removeAwarenessStates(this.awareness, [this.doc.clientID], 'window unload')
  }

  destroy() {
    this.destroyed = true
    if (this.reconnectTimer) clearTimeout(this.reconnectTimer)
    if (this.sendTimer) clearTimeout(this.sendTimer)
    removeAwarenessStates(this.awareness, [this.doc.clientID], 'provider destroy')
    this.doc.off('update', this.onDocUpdate)
    this.awareness.off('update', this.onAwarenessUpdate)
    window.removeEventListener('beforeunload', this.onBeforeUnload)
    this.awareness.destroy()
    this.ws?.close()
    this.ws = null
    this.statusListeners.clear()
    this.syncListeners.clear()
  }
}
