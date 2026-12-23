import api from './client'

export interface AuditLog {
  id: string
  actorId: string | null
  action: string
  entityType: string
  entityId: string
  metadata: Record<string, unknown>
  createdAt: string
}

export const auditApi = {
  getAuditTrail: (entityType: string, entityId: string) =>
    api.get<AuditLog[]>(`/audit/${entityType}/${entityId}`).then(r => r.data),
}
