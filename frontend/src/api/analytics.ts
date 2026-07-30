import api from './client'
import type { WorkflowSummary } from '@/features/dashboard/types'

export const analyticsApi = {
  getWorkflowSummary: (workflowId: string) =>
    api.get<WorkflowSummary>(`/analytics/workflows/${workflowId}/summary`).then(r => r.data),
}
