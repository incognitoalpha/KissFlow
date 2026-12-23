import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import NodePropertiesPanel from './NodePropertiesPanel'
import type { WorkflowNode } from './types'

describe('NodePropertiesPanel', () => {
  it('shows placeholder when no node selected', () => {
    render(<NodePropertiesPanel node={null} onUpdate={vi.fn()} />)
    expect(screen.getByText(/Select a node to edit properties/i)).toBeInTheDocument()
  })

  it('saves edited label, assignee role, and SLA minutes', () => {
    const onUpdate = vi.fn()
    const node: WorkflowNode = {
      id: 'task-1',
      type: 'task',
      label: 'Review',
      slaMinutes: 30,
    }

    render(<NodePropertiesPanel node={node} onUpdate={onUpdate} />)

    fireEvent.change(screen.getByDisplayValue('Review'), { target: { value: 'Approve Invoice' } })
    fireEvent.change(screen.getByLabelText(/Assignee Role/i), { target: { value: 'EDITOR' } })
    fireEvent.change(screen.getByLabelText(/SLA Deadline/i), { target: { value: '45' } })
    fireEvent.click(screen.getByRole('button', { name: /Save/i }))

    expect(onUpdate).toHaveBeenCalledWith({
      ...node,
      label: 'Approve Invoice',
      assigneeRole: 'EDITOR',
      slaMinutes: 45,
    })
  })

  it('hides SLA and assignment fields for start node', () => {
    const node: WorkflowNode = { id: 'start-1', type: 'start', label: 'Start' }
    render(<NodePropertiesPanel node={node} onUpdate={vi.fn()} />)

    expect(screen.queryByLabelText(/SLA Deadline/i)).not.toBeInTheDocument()
    expect(screen.queryByLabelText(/Assignee Role/i)).not.toBeInTheDocument()
  })
})
