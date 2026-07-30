import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { workflowApi } from '@/api/workflow'
import AuditTrailViewer from '@/features/audit/AuditTrailViewer'
import type { WorkflowInstance } from '@/features/editor/types'

export default function WorkflowInstancePage() {
  const { id } = useParams<{ id: string }>()
  const [instance, setInstance] = useState<WorkflowInstance | null>(null)

  useEffect(() => {
    if (id) {
      workflowApi.getInstance(id).then(setInstance).catch(console.error)
    }
  }, [id])

  if (!instance) return <div style={{ padding: 20 }}>Loading...</div>

  return (
    <div style={{ padding: 20 }}>
      <h1>Workflow Instance</h1>
      <div style={{ marginTop: 20, marginBottom: 20 }}>
        <p><strong>Status:</strong> {instance.status}</p>
        <p><strong>Current Node:</strong> {instance.currentNodeId}</p>
        <p><strong>Started:</strong> {new Date(instance.startedAt).toLocaleString()}</p>
        {instance.completedAt && (
          <p><strong>Completed:</strong> {new Date(instance.completedAt).toLocaleString()}</p>
        )}
      </div>
      <AuditTrailViewer entityType="WorkflowInstance" entityId={instance.id} />
    </div>
  )
}
