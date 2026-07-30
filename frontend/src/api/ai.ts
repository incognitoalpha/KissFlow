import api from './client'
import type { WorkflowGraph } from '@/features/editor/types'

export const aiApi = {
  generateWorkflow: (prompt: string) =>
    api.post<WorkflowGraph>('/ai/generate-workflow', { prompt }).then(r => r.data),

  chat: (question: string) =>
    api.post<string>('/ai/chat', { question }).then(r => r.data),
}
