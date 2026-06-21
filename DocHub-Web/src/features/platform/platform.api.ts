import { apiGet } from '@/lib/api/http'
import type { PlatformSummary } from './platform.types'

export function getPlatformSummary() {
  return apiGet<PlatformSummary>('/api/platform')
}
