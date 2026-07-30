import { useEffect, useState } from 'react'
import { auditApi, type AuditLog } from '@/api/audit'

interface AuditTrailViewerProps {
  entityType: string
  entityId: string
}

export default function AuditTrailViewer({ entityType, entityId }: AuditTrailViewerProps) {
  const [logs, setLogs] = useState<AuditLog[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    auditApi
      .getAuditTrail(entityType, entityId)
      .then(setLogs)
      .catch(console.error)
      .finally(() => setLoading(false))
  }, [entityType, entityId])

  if (loading) return <div style={{ padding: 20 }}>Loading audit trail...</div>

  return (
    <div style={{ padding: 20 }}>
      <h2>Audit Trail</h2>
      <div style={{ marginTop: 20 }}>
        {logs.length === 0 && <p>No audit logs found</p>}
        {logs.map((log) => (
          <div
            key={log.id}
            style={{
              padding: 16,
              marginBottom: 12,
              border: '1px solid #e5e7eb',
              borderRadius: 8,
              background: '#f9fafb',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
              <strong>{log.action}</strong>
              <span style={{ fontSize: 14, color: '#6b7280' }}>
                {new Date(log.createdAt).toLocaleString()}
              </span>
            </div>
            {log.metadata && Object.keys(log.metadata).length > 0 && (
              <div style={{ fontSize: 14, color: '#4b5563', marginTop: 8 }}>
                {Object.entries(log.metadata).map(([key, value]) => (
                  <div key={key}>
                    <strong>{key}:</strong> {String(value)}
                  </div>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}
