import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from '@/api/error'
import { taskApi } from '@/api/task'
import { workflowApi } from '@/api/workflow'
import { useAuthStore } from '@/features/auth/store'
import type { Task, SlaStatus } from './types'

export default function TaskListPage() {
  const [tasks, setTasks] = useState<Task[]>([])
  const [error, setError] = useState('')
  const user = useAuthStore((state) => state.user)
  const canAct = user?.role === 'ADMIN' || user?.role === 'EDITOR'

  const loadTasks = useCallback(() => {
    taskApi.getMyTasks()
      .then((data) => {
        setTasks(data)
        setError('')
      })
      .catch((err) => setError(getErrorMessage(err, 'Failed to load tasks')))
  }, [])

  useEffect(() => {
    loadTasks()
  }, [loadTasks])

  const handleAction = async (task: Task, action: 'approve' | 'reject') => {
    try {
      await workflowApi.advanceInstance(task.instanceId, action)
      loadTasks()
    } catch (err) {
      setError(getErrorMessage(err, `${action} failed`))
    }
  }

  const getSlaStatus = (task: Task): SlaStatus => {
    if (task.slaBreached) return 'breached'
    if (!task.slaDeadline) return 'on-time'

    const deadline = new Date(task.slaDeadline).getTime()
    const now = Date.now()
    const hoursLeft = (deadline - now) / (1000 * 60 * 60)

    if (hoursLeft < 1) return 'approaching'
    return 'on-time'
  }

  const getStatusColor = (status: SlaStatus) => {
    switch (status) {
      case 'breached': return '#ef4444'
      case 'approaching': return '#eab308'
      case 'on-time': return '#22c55e'
    }
  }

  const formatDeadline = (deadline: string | null) => {
    if (!deadline) return 'No deadline'
    return new Date(deadline).toLocaleString()
  }

  return (
    <div style={{ padding: 20 }}>
      <h1>My Tasks</h1>
      {error && <p style={{ color: '#ef4444' }}>{error}</p>}
      <table style={{ width: '100%', borderCollapse: 'collapse', marginTop: 20 }}>
        <thead>
          <tr style={{ borderBottom: '2px solid #ccc' }}>
            <th style={{ textAlign: 'left', padding: 10 }}>Task</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Type</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Status</th>
            <th style={{ textAlign: 'left', padding: 10 }}>SLA Deadline</th>
            <th style={{ textAlign: 'left', padding: 10 }}>SLA Status</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {tasks.map((task) => {
            const slaStatus = getSlaStatus(task)
            return (
              <tr key={task.id} style={{ borderBottom: '1px solid #eee' }}>
                <td style={{ padding: 10 }}>{task.label}</td>
                <td style={{ padding: 10 }}>{task.type}</td>
                <td style={{ padding: 10 }}>{task.status}</td>
                <td style={{ padding: 10 }}>{formatDeadline(task.slaDeadline)}</td>
                <td style={{ padding: 10 }}>
                  <span
                    style={{
                      padding: '4px 12px',
                      borderRadius: 4,
                      background: getStatusColor(slaStatus),
                      color: 'white',
                      fontSize: 12,
                    }}
                  >
                    {slaStatus.toUpperCase()}
                  </span>
                </td>
                <td style={{ padding: 10 }}>
                  {canAct && task.status === 'PENDING' && (
                    <>
                      <button
                        onClick={() => handleAction(task, 'approve')}
                        style={{ marginRight: 8, padding: '4px 10px', background: '#22c55e', color: 'white', border: 'none', borderRadius: 4, cursor: 'pointer' }}
                      >
                        Approve
                      </button>
                      <button
                        onClick={() => handleAction(task, 'reject')}
                        style={{ padding: '4px 10px', background: '#ef4444', color: 'white', border: 'none', borderRadius: 4, cursor: 'pointer' }}
                      >
                        Reject
                      </button>
                    </>
                  )}
                </td>
              </tr>
            )
          })}
          {tasks.length === 0 && (
            <tr>
              <td colSpan={6} style={{ padding: 20, textAlign: 'center' }}>
                No tasks assigned to you
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}
