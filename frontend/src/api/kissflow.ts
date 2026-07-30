import api from './client'

export const kissflowApi = {
  exportWorkflow: (workflowId: string) =>
    api.post(`/kissflow/export/${workflowId}`).then(r => r.data),
}
