export interface Task {
  id: string
  label: string
  type: string
  status: string
  instanceId: string
  slaDeadline: string | null
  slaBreached: boolean
  createdAt: string
}

export type SlaStatus = 'breached' | 'approaching' | 'on-time'
