import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { getErrorMessage } from '@/api/error'
import { marketplaceApi, type WorkflowTemplate } from '@/api/marketplace'

export default function MarketplacePage() {
  const [templates, setTemplates] = useState<WorkflowTemplate[]>([])
  const [category, setCategory] = useState<string>('')
  const navigate = useNavigate()

  const loadTemplates = useCallback(() => {
    marketplaceApi.listTemplates(category || undefined)
      .then(setTemplates)
      .catch(console.error)
  }, [category])

  useEffect(() => {
    loadTemplates()
  }, [loadTemplates])

  const handleClone = async (templateId: string) => {
    try {
      await marketplaceApi.cloneTemplate(templateId)
      alert('Template cloned! Redirecting to workflows...')
      navigate(`/workflows`)
    } catch (err) {
      alert(getErrorMessage(err, 'Clone failed'))
    }
  }

  return (
    <div style={{ padding: 20 }}>
      <h1>Workflow Marketplace</h1>
      <p style={{ color: '#666' }}>Browse and clone public workflow templates</p>

      <div style={{ marginTop: 20, marginBottom: 20 }}>
        <label style={{ marginRight: 8 }}>Category:</label>
        <select
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          style={{ padding: 8, borderRadius: 4, border: '1px solid #ccc' }}
        >
          <option value="">All</option>
          <option value="HR">HR</option>
          <option value="IT">IT</option>
          <option value="Finance">Finance</option>
          <option value="General">General</option>
        </select>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: 20 }}>
        {templates.map((t) => (
          <div
            key={t.id}
            style={{
              padding: 20,
              border: '1px solid #ccc',
              borderRadius: 8,
              background: '#f9f9f9'
            }}
          >
            <h3>{t.name}</h3>
            <p style={{ color: '#666', fontSize: 14, marginTop: 8 }}>{t.description}</p>
            <div style={{ marginTop: 12, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontSize: 12, color: '#999' }}>
                {t.category} • {t.cloneCount} clones
              </span>
              <button
                onClick={() => handleClone(t.id)}
                style={{
                  padding: '6px 12px',
                  background: '#3b82f6',
                  color: 'white',
                  border: 'none',
                  borderRadius: 4,
                  cursor: 'pointer'
                }}
              >
                Clone
              </button>
            </div>
          </div>
        ))}
      </div>

      {templates.length === 0 && (
        <p style={{ textAlign: 'center', color: '#999', marginTop: 40 }}>
          No templates found
        </p>
      )}
    </div>
  )
}
