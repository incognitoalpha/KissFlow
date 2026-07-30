export interface WorkflowNode {
  id: string
  type: 'start' | 'task' | 'approval' | 'decision' | 'end'
  label: string
  assigneeRole?: string
  slaMinutes?: number
  position?: { x: number; y: number }
}

export interface WorkflowEdge {
  id?: string
  source: string
  target: string
  condition?: string
}

export interface WorkflowGraph {
  nodes: WorkflowNode[]
  edges: WorkflowEdge[]
}

export interface WorkflowDefinition {
  id: string
  name: string
  description?: string
  version: number
  graphJson: string
  isPublished: boolean
  createdAt: string
  updatedAt: string
}

export interface WorkflowInstance {
  id: string
  definitionId: string
  status: 'RUNNING' | 'COMPLETED' | 'FAILED' | 'CANCELLED'
  currentNodeId: string
  startedAt: string
  completedAt?: string
}
