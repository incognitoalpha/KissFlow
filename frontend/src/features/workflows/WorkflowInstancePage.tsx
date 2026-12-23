import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { getErrorMessage } from '@/api/error'
import { workflowApi } from '@/api/workflow'
import AuditTrailViewer from '@/features/audit/AuditTrailViewer'
import { useAuthStore } from '@/features/auth/store'
import type { WorkflowInstance } from '@/features/editor/types'

export default function WorkflowInstancePage() {
  const { id } = useParams<{ id: string }>()
  const [instance, setInstance] = useState<WorkflowInstance | null>(null)
  const [error, setError] = useState('')
  const user = useAuthStore((state) => state.user)
  const canAct = user?.role === 'ADMIN' || user?.role === 'EDITOR'

  useEffect(() => {
    if (id) {
      workflowApi.getInstance(id)
        .then(setInstance)
        .catch((err) => setError(getErrorMessage(err, 'Failed to load workflow instance')))
    }
  }, [id])

  const handleAdvance = async (action: 'approve' | 'reject') => {
    if (!instance) return
    try {
      const updated = await workflowApi.advanceInstance(instance.id, action)
      setInstance(updated)
      setError('')
    } catch (err) {
      setError(getErrorMessage(err, `${action} failed`))
    }
  }

  if (!instance) return <div style={{ padding: 20 }}>{error || 'Loading...'}</div>

  return (
    <div style={{ padding: 20 }}>
      <h1>Workflow Instance</h1>
      {error && <p style={{ color: '#ef4444' }}>{error}</p>}
      <div style={{ marginTop: 20, marginBottom: 20 }}>
        <p><strong>Status:</strong> {instance.status}</p>
        <p><strong>Current Node:</strong> {instance.currentNodeId}</p>
        <p><strong>Started:</strong> {new Date(instance.startedAt).toLocaleString()}</p>
        {instance.completedAt && (
          <p><strong>Completed:</strong> {new Date(instance.completedAt).toLocaleString()}</p>
        )}
        {canAct && instance.status === 'RUNNING' && (
          <div style={{ marginTop: 12 }}>
            <button
              onClick={() => handleAdvance('approve')}
              style={{ marginRight: 10, padding: '8px 16px', background: '#22c55e', color: 'white', border: 'none', borderRadius: 4, cursor: 'pointer' }}
            >
              Approve
            </button>
            <button
              onClick={() => handleAdvance('reject')}
              style={{ padding: '8px 16px', background: '#ef4444', color: 'white', border: 'none', borderRadius: 4, cursor: 'pointer' }}
            >
              Reject
            </button>
          </div>
        )}
      </div>
      <AuditTrailViewer entityType="WorkflowInstance" entityId={instance.id} />
    </div>
  )
}
