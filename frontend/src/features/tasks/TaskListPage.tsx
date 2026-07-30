import { useEffect, useState } from 'react'
import { taskApi } from '@/api/task'
import type { Task, SlaStatus } from './types'

export default function TaskListPage() {
  const [tasks, setTasks] = useState<Task[]>([])

  useEffect(() => {
    taskApi.getMyTasks().then(setTasks).catch(console.error)
  }, [])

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
      <table style={{ width: '100%', borderCollapse: 'collapse', marginTop: 20 }}>
        <thead>
          <tr style={{ borderBottom: '2px solid #ccc' }}>
            <th style={{ textAlign: 'left', padding: 10 }}>Task</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Type</th>
            <th style={{ textAlign: 'left', padding: 10 }}>Status</th>
            <th style={{ textAlign: 'left', padding: 10 }}>SLA Deadline</th>
            <th style={{ textAlign: 'left', padding: 10 }}>SLA Status</th>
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
              </tr>
            )
          })}
          {tasks.length === 0 && (
            <tr>
              <td colSpan={5} style={{ padding: 20, textAlign: 'center' }}>
                No tasks assigned to you
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}
