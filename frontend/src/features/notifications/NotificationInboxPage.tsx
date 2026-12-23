import { useCallback, useEffect, useState } from 'react'
import { notificationApi, type Notification } from '@/api/notification'

export default function NotificationInboxPage() {
  const [notifications, setNotifications] = useState<Notification[]>([])
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [unreadCount, setUnreadCount] = useState(0)

  const loadNotifications = useCallback(() => {
    notificationApi.getNotifications(page, 20)
      .then(data => {
        setNotifications(data.content)
        setTotalPages(data.totalPages)
      })
      .catch(console.error)
  }, [page])

  const loadUnreadCount = useCallback(() => {
    notificationApi.getUnreadCount()
      .then(setUnreadCount)
      .catch(console.error)
  }, [])

  useEffect(() => {
    loadNotifications()
    loadUnreadCount()
  }, [loadNotifications, loadUnreadCount])

  const handleMarkAsRead = (id: string) => {
    notificationApi.markAsRead(id)
      .then(() => {
        setNotifications(prev =>
          prev.map(n => n.id === id ? { ...n, read: true, readAt: new Date().toISOString() } : n)
        )
        loadUnreadCount()
      })
      .catch(console.error)
  }

  const handleMarkAllAsRead = () => {
    notificationApi.markAllAsRead()
      .then(() => {
        loadNotifications()
        loadUnreadCount()
      })
      .catch(console.error)
  }

  const getTypeColor = (type: Notification['type']) => {
    switch (type) {
      case 'SLA_BREACH': return '#ef4444'
      case 'APPROVAL_REQUIRED': return '#f59e0b'
      case 'TASK_ASSIGNED': return '#3b82f6'
      case 'WORKFLOW_COMPLETED': return '#22c55e'
    }
  }

  const formatTime = (timestamp: string) => {
    const date = new Date(timestamp)
    const now = new Date()
    const diffMs = now.getTime() - date.getTime()
    const diffMins = Math.floor(diffMs / 60000)

    if (diffMins < 60) return `${diffMins}m ago`
    const diffHours = Math.floor(diffMins / 60)
    if (diffHours < 24) return `${diffHours}h ago`
    const diffDays = Math.floor(diffHours / 24)
    if (diffDays < 7) return `${diffDays}d ago`
    return date.toLocaleDateString()
  }

  return (
    <div style={{ padding: 20, maxWidth: 1200, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h1>Notifications {unreadCount > 0 && <span style={{ color: '#ef4444' }}>({unreadCount})</span>}</h1>
        {unreadCount > 0 && (
          <button
            onClick={handleMarkAllAsRead}
            style={{
              padding: '8px 16px',
              background: '#3b82f6',
              color: 'white',
              border: 'none',
              borderRadius: 4,
              cursor: 'pointer',
            }}
          >
            Mark All as Read
          </button>
        )}
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        {notifications.map((notification) => (
          <div
            key={notification.id}
            onClick={() => !notification.read && handleMarkAsRead(notification.id)}
            style={{
              padding: 16,
              border: '1px solid #e5e7eb',
              borderRadius: 8,
              background: notification.read ? '#ffffff' : '#f0f9ff',
              cursor: notification.read ? 'default' : 'pointer',
              position: 'relative',
            }}
          >
            {!notification.read && (
              <div
                style={{
                  position: 'absolute',
                  top: 16,
                  left: 16,
                  width: 8,
                  height: 8,
                  borderRadius: '50%',
                  background: '#3b82f6',
                }}
              />
            )}
            <div style={{ marginLeft: notification.read ? 0 : 16 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
                <span
                  style={{
                    padding: '2px 8px',
                    borderRadius: 4,
                    background: getTypeColor(notification.type),
                    color: 'white',
                    fontSize: 11,
                    fontWeight: 500,
                  }}
                >
                  {notification.type.replace('_', ' ')}
                </span>
                <span style={{ fontSize: 13, color: '#6b7280' }}>
                  {formatTime(notification.createdAt)}
                </span>
              </div>
              <h3 style={{ margin: '0 0 8px 0', fontSize: 16, fontWeight: 600 }}>
                {notification.title}
              </h3>
              <p style={{ margin: 0, color: '#374151', fontSize: 14 }}>
                {notification.message}
              </p>
            </div>
          </div>
        ))}

        {notifications.length === 0 && (
          <div style={{ padding: 40, textAlign: 'center', color: '#6b7280' }}>
            No notifications
          </div>
        )}
      </div>

      {totalPages > 1 && (
        <div style={{ display: 'flex', justifyContent: 'center', gap: 8, marginTop: 20 }}>
          <button
            onClick={() => setPage(p => Math.max(0, p - 1))}
            disabled={page === 0}
            style={{
              padding: '8px 16px',
              border: '1px solid #d1d5db',
              borderRadius: 4,
              background: page === 0 ? '#f3f4f6' : 'white',
              cursor: page === 0 ? 'not-allowed' : 'pointer',
            }}
          >
            Previous
          </button>
          <span style={{ padding: '8px 16px', color: '#6b7280' }}>
            Page {page + 1} of {totalPages}
          </span>
          <button
            onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
            disabled={page >= totalPages - 1}
            style={{
              padding: '8px 16px',
              border: '1px solid #d1d5db',
              borderRadius: 4,
              background: page >= totalPages - 1 ? '#f3f4f6' : 'white',
              cursor: page >= totalPages - 1 ? 'not-allowed' : 'pointer',
            }}
          >
            Next
          </button>
        </div>
      )}
    </div>
  )
}
