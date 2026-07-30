import api from './client'
import type { Task } from '@/features/tasks/types'

export const taskApi = {
  getMyTasks: () =>
    api.get<Task[]>('/tasks/my-tasks').then(r => r.data),
}
