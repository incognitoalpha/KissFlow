export interface WorkflowSummary {
  totalInstances: number
  completedInstances: number
  failedInstances: number
  avgCompletionTimeSeconds: number | null
  slaBreachCount: number
}
