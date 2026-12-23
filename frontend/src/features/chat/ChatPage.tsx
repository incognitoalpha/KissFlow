import { useState } from 'react'
import { aiApi } from '@/api/ai'
import { getErrorMessage } from '@/api/error'

export default function ChatPage() {
  const [messages, setMessages] = useState<Array<{role: 'user'|'assistant', text: string}>>([])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSend = async () => {
    if (!input.trim()) return
    
    const userMsg = { role: 'user' as const, text: input }
    setMessages(prev => [...prev, userMsg])
    setInput('')
    setLoading(true)

    try {
      const response = await aiApi.chat(input)
      setMessages(prev => [...prev, { role: 'assistant', text: response }])
    } catch (err) {
      setMessages(prev => [...prev, { role: 'assistant', text: 'Error: ' + getErrorMessage(err, 'Request failed') }])
    } finally {
      setLoading(false)
    }
  }

  return (
    <div style={{ padding: 20, maxWidth: 800, margin: '0 auto' }}>
      <h1>Workflow Assistant</h1>
      <p style={{ color: '#666' }}>Ask about workflow state, SLA breaches, or recent activity</p>
      
      <div style={{ marginTop: 20, border: '1px solid #ccc', borderRadius: 8, padding: 16, minHeight: 400, maxHeight: 500, overflowY: 'auto', background: '#f9f9f9' }}>
        {messages.length === 0 && (
          <p style={{ color: '#999' }}>No messages yet. Ask a question!</p>
        )}
        {messages.map((msg, i) => (
          <div key={i} style={{ marginBottom: 16, textAlign: msg.role === 'user' ? 'right' : 'left' }}>
            <div style={{
              display: 'inline-block',
              padding: '8px 12px',
              borderRadius: 8,
              background: msg.role === 'user' ? '#3b82f6' : '#e5e7eb',
              color: msg.role === 'user' ? 'white' : 'black',
              maxWidth: '70%',
              textAlign: 'left'
            }}>
              {msg.text}
            </div>
          </div>
        ))}
        {loading && <p style={{ color: '#999' }}>Thinking...</p>}
      </div>

      <div style={{ marginTop: 16, display: 'flex', gap: 8 }}>
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyPress={(e) => e.key === 'Enter' && handleSend()}
          placeholder="Ask a question..."
          style={{ flex: 1, padding: 8, borderRadius: 4, border: '1px solid #ccc' }}
        />
        <button
          onClick={handleSend}
          disabled={loading}
          style={{ padding: '8px 16px', background: '#3b82f6', color: 'white', border: 'none', borderRadius: 4, cursor: 'pointer' }}
        >
          Send
        </button>
      </div>
    </div>
  )
}
