import api from './client'
import type { WorkflowDefinition } from '@/features/editor/types'

export interface WorkflowTemplate {
  id: string
  name: string
  description: string
  category: string
  graphJson: string
  isPublic: boolean
  cloneCount: number
  createdAt: string
}

export const marketplaceApi = {
  listTemplates: (category?: string) =>
    api.get<WorkflowTemplate[]>('/marketplace/templates', {
      params: category ? { category } : undefined
    }).then(r => r.data),

  cloneTemplate: (templateId: string) =>
    api.post<WorkflowDefinition>(`/marketplace/templates/${templateId}/clone`).then(r => r.data),
}
