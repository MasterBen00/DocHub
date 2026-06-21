import { apiGet, apiPost } from '@/lib/api/http'

export interface CommentResponse {
  id: string
  parentCommentId?: string
  authorId: string
  authorName: string
  anchorJson?: string
  body: string
  status: string
  createdAt: string
}

export interface CommentListResponse {
  comments: CommentResponse[]
}

export function listComments(documentId: string) {
  return apiGet<CommentListResponse>(`/api/documents/${documentId}/comments`)
}

export function addComment(
  documentId: string,
  body: string,
  options: { parentCommentId?: string; anchorJson?: string } = {},
) {
  return apiPost<CommentResponse>(`/api/documents/${documentId}/comments`, {
    body,
    parentCommentId: options.parentCommentId ?? null,
    anchorJson: options.anchorJson ?? null,
  })
}

export function resolveComment(documentId: string, commentId: string) {
  return apiPost<CommentResponse>(`/api/documents/${documentId}/comments/${commentId}/resolve`)
}
