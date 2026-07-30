import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { workflowApi } from '@/api/workflow'
import { kissflowApi } from '@/api/kissflow'
import type { WorkflowDefinition } from './types'

export default function WorkflowListPage() {
  const [workflows, setWorkflows] = useState<WorkflowDefinition[]>([])
  const navigate = useNavigate()

  useEffect(() => {
    workflowApi.list().then(setWorkflows).catch(console.error)
  }, [])

  const handlePublish = async (id: string) => {
    try {
      await workflowApi.publish(id)
      setWorkflows(workflows.map(w => w.id === id ? { ...w, isPublished: true } : w))
    } catch (err: any) {
      alert(err.response?.data?.error || 'Publish failed')
    }
  }

  const handleStart = async (id: string) => {
    try {
      await workflowApi.startInstance(id)
      alert('Workflow instance started')
    } catch (err: any) {
      alert(err.response?.data?.error || 'Start failed')
    }
  }

  const handleExport = async (id: string) => {
    try {
      await kissflowApi.exportWorkflow(id)
      alert('Workflow exported to Kissflow successfully')
    } catch (err: any) {
      alert(err.response?.data?.error || 'Export failed')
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
        </tbody>
      </table>
    </div>
  )
}
