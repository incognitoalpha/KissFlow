import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { getErrorMessage } from '@/api/error'
import { workflowApi } from '@/api/workflow'
import { kissflowApi } from '@/api/kissflow'
import type { WorkflowDefinition } from './types'

export default function WorkflowListPage() {
  const [workflows, setWorkflows] = useState<WorkflowDefinition[]>([])
  const [error, setError] = useState('')
  const navigate = useNavigate()

  useEffect(() => {
    workflowApi.list().then(setWorkflows).catch((err) => setError(getErrorMessage(err, 'Failed to load workflows')))
  }, [])

  const handlePublish = async (id: string) => {
    try {
      await workflowApi.publish(id)
      setWorkflows((current) => current.map((w) => (w.id === id ? { ...w, isPublished: true } : w)))
    } catch (err) {
      alert(getErrorMessage(err, 'Publish failed'))
    }
  }

  const handleStart = async (id: string) => {
    try {
      const instance = await workflowApi.startInstance(id)
      navigate(`/workflows/instances/${instance.id}`)
    } catch (err) {
      alert(getErrorMessage(err, 'Start failed'))
    }
  }

  const handleExport = async (id: string) => {
    try {
      await kissflowApi.exportWorkflow(id)
      alert('Workflow exported to Kissflow successfully')
    } catch (err) {
      alert(getErrorMessage(err, 'Export failed'))
    }
  }

  return (
    <div style={{ padding: 20 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 20 }}>
        <h1>Workflows</h1>
        <button onClick={() => navigate('/workflows/new')} style={{ padding: '10px 20px' }}>
          Create New
        </button>
      </div>
      {error && <p style={{ color: '#ef4444' }}>{error}</p>}
      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr style={{ borderBottom: '2px solid #ccc' }}>
            <th style={{ textAlign: 'left', padding: 10 }}>Name</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Version</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Status</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {workflows.map((w) => (
            <tr key={w.id} style={{ borderBottom: '1px solid #eee' }}>
              <td style={{ padding: 10 }}>{w.name}</td>
              <td style={{ padding: 10 }}>v{w.version}</td>
              <td style={{ padding: 10 }}>{w.isPublished ? 'Published' : 'Draft'}</td>
              <td style={{ padding: 10 }}>
                {!w.isPublished && (
                  <button onClick={() => handlePublish(w.id)} style={{ marginRight: 10 }}>
                    Publish
                  </button>
                )}
                {w.isPublished && (
                  <>
                    <button onClick={() => handleStart(w.id)} style={{ marginRight: 10 }}>Start Instance</button>
                    <button onClick={() => navigate(`/dashboard/${w.id}`)} style={{ marginRight: 10 }}>View Analytics</button>
                    <button onClick={() => handleExport(w.id)} style={{ background: '#10b981', color: 'white', border: 'none', padding: '6px 12px', borderRadius: 4, cursor: 'pointer' }}>
                      Export to Kissflow
                    </button>
                  </>
                )}
              </td>
            </tr>
          ))}
          {workflows.length === 0 && !error && (
            <tr>
              <td colSpan={4} style={{ padding: 20, textAlign: 'center', color: '#6b7280' }}>
                No workflows yet. Create one to get started.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}
