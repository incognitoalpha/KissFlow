import api from './client'
import type { WorkflowDefinition, WorkflowInstance } from '@/features/editor/types'

export const workflowApi = {
  list: () =>
    api.get<WorkflowDefinition[]>('/workflows').then(r => r.data),

  create: (name: string, description: string, graphJson: string) =>
    api.post<WorkflowDefinition>('/workflows', { name, description, graphJson }).then(r => r.data),

  publish: (id: string) =>
    api.put<WorkflowDefinition>(`/workflows/${id}/publish`).then(r => r.data),

  startInstance: (id: string) =>
    api.post<WorkflowInstance>(`/workflows/${id}/instances`).then(r => r.data),

  advanceInstance: (instanceId: string, action: string, comment?: string) =>
    api.post<WorkflowInstance>(`/workflows/instances/${instanceId}/advance`, { action, comment }).then(r => r.data),

  getInstance: (id: string) =>
    api.get<WorkflowInstance>(`/workflows/instances/${id}`).then(r => r.data),
}
