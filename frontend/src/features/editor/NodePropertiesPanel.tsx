import { useState, useEffect } from 'react'
import type { WorkflowNode } from './types'

interface NodePropertiesPanelProps {
  node: WorkflowNode | null
  onUpdate: (node: WorkflowNode) => void
}

export default function NodePropertiesPanel({ node, onUpdate }: NodePropertiesPanelProps) {
  const [label, setLabel] = useState('')
  const [assigneeRole, setAssigneeRole] = useState('')
  const [slaMinutes, setSlaMinutes] = useState<number | ''>('')

  useEffect(() => {
    if (node) {
      setLabel(node.label)
      setAssigneeRole(node.assigneeRole ?? '')
      setSlaMinutes(node.slaMinutes ?? '')
    }
  }, [node])

  if (!node) {
    return (
      <div style={{ padding: 20, border: '1px solid #ccc', borderRadius: 8, background: '#f9f9f9' }}>
        <p>Select a node to edit properties</p>
      </div>
    )
  }

  const handleSave = () => {
    onUpdate({
      ...node,
      label,
      assigneeRole: assigneeRole || undefined,
      slaMinutes: slaMinutes === '' ? undefined : Number(slaMinutes),
    })
  }

  const showSlaInput = node.type === 'task' || node.type === 'approval'

  return (
    <div style={{ padding: 20, border: '1px solid #ccc', borderRadius: 8, background: '#f9f9f9' }}>
      <h3>Node Properties</h3>
      <div style={{ marginTop: 16 }}>
        <label htmlFor="node-label" style={{ display: 'block', marginBottom: 4 }}>Label</label>
        <input
          id="node-label"
          type="text"
          value={label}
          onChange={(e) => setLabel(e.target.value)}
          style={{ width: '100%', padding: 8, borderRadius: 4, border: '1px solid #ccc' }}
        />
      </div>

      {showSlaInput && (
        <>
          <div style={{ marginTop: 16 }}>
            <label htmlFor="node-assignee-role" style={{ display: 'block', marginBottom: 4 }}>
              Assignee Role (optional)
            </label>
            <select
              id="node-assignee-role"
              value={assigneeRole}
              onChange={(e) => setAssigneeRole(e.target.value)}
              style={{ width: '100%', padding: 8, borderRadius: 4, border: '1px solid #ccc' }}
            >
              <option value="">Unassigned</option>
              <option value="ADMIN">Admin</option>
              <option value="EDITOR">Editor</option>
              <option value="VIEWER">Viewer</option>
            </select>
          </div>
          <div style={{ marginTop: 16 }}>
            <label htmlFor="node-sla-minutes" style={{ display: 'block', marginBottom: 4 }}>
              SLA Deadline (minutes, optional)
            </label>
            <input
              id="node-sla-minutes"
              type="number"
              value={slaMinutes}
              onChange={(e) => setSlaMinutes(e.target.value === '' ? '' : Number(e.target.value))}
              placeholder="No deadline"
              style={{ width: '100%', padding: 8, borderRadius: 4, border: '1px solid #ccc' }}
            />
            <small style={{ color: '#666' }}>Leave empty for no deadline</small>
          </div>
        </>
      )}

      <button
        onClick={handleSave}
        style={{
          marginTop: 16,
          padding: '8px 16px',
          background: '#3b82f6',
          color: 'white',
          border: 'none',
          borderRadius: 4,
          cursor: 'pointer',
        }}
      >
        Save
      </button>
    </div>
  )
}
