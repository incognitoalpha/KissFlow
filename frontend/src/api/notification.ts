import api from './client'

export interface Notification {
  id: string
  type: 'SLA_BREACH' | 'TASK_ASSIGNED' | 'WORKFLOW_COMPLETED' | 'APPROVAL_REQUIRED'
  title: string
  message: string
  relatedEntityType?: string
  relatedEntityId?: string
  read: boolean
  createdAt: string
  readAt?: string
}

export interface NotificationPage {
  content: Notification[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

export const notificationApi = {
  getNotifications: (page = 0, size = 20) =>
    api.get<NotificationPage>('/notifications', { params: { page, size } }).then(r => r.data),

  getUnreadCount: () =>
    api.get<{ unreadCount: number }>('/notifications/unread-count').then(r => r.data.unreadCount),

  markAsRead: (id: string) =>
    api.patch(`/notifications/${id}/read`),

  markAllAsRead: () =>
    api.patch<{ markedCount: number }>('/notifications/mark-all-read').then(r => r.data.markedCount),
}
