import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import TaskListPage from './TaskListPage'
import { taskApi } from '@/api/task'
import { workflowApi } from '@/api/workflow'
import { useAuthStore } from '@/features/auth/store'
import type { Task } from './types'

vi.mock('@/api/task', () => ({
  taskApi: { getMyTasks: vi.fn() },
}))

vi.mock('@/api/workflow', () => ({
  workflowApi: { advanceInstance: vi.fn() },
}))

const pendingTask: Task = {
  id: 'task-1',
  label: 'Manager approval',
  type: 'approval',
  status: 'PENDING',
  instanceId: 'instance-1',
  slaDeadline: new Date(Date.now() + 60 * 60 * 1000).toISOString(),
  slaBreached: false,
  createdAt: new Date().toISOString(),
}

describe('TaskListPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuthStore.setState({
      user: { id: 'user-1', email: 'editor@example.com', displayName: 'Editor', role: 'EDITOR' },
      accessToken: 'token',
      refreshToken: 'refresh',
    })
    vi.mocked(taskApi.getMyTasks).mockResolvedValue([pendingTask])
    vi.mocked(workflowApi.advanceInstance).mockResolvedValue({
      id: 'instance-1',
      definitionId: 'def-1',
      status: 'RUNNING',
      currentNodeId: 'task-2',
      startedAt: new Date().toISOString(),
    })
  })

  it('approves a pending task through the workflow API and refreshes the list', async () => {
    render(<TaskListPage />)

    expect(await screen.findByText('Manager approval')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Approve/i }))

    await waitFor(() => {
      expect(workflowApi.advanceInstance).toHaveBeenCalledWith('instance-1', 'approve')
    })
    await waitFor(() => {
      expect(taskApi.getMyTasks).toHaveBeenCalledTimes(2)
    })
  })

  it('hides action buttons for viewers', async () => {
    useAuthStore.setState({
      user: { id: 'viewer-1', email: 'viewer@example.com', displayName: 'Viewer', role: 'VIEWER' },
      accessToken: 'token',
      refreshToken: 'refresh',
    })

    render(<TaskListPage />)

    expect(await screen.findByText('Manager approval')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Approve/i })).not.toBeInTheDocument()
  })
})
