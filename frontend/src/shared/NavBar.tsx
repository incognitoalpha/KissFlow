import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuthStore } from '@/features/auth/store'

const linkStyle = ({ isActive }: { isActive: boolean }): React.CSSProperties => ({
  padding: '8px 12px',
  borderRadius: 4,
  textDecoration: 'none',
  color: isActive ? '#1d4ed8' : '#374151',
  background: isActive ? '#dbeafe' : 'transparent',
  fontWeight: isActive ? 600 : 400,
})

export default function NavBar() {
  const user = useAuthStore((s) => s.user)
  const clearAuth = useAuthStore((s) => s.clearAuth)
  const navigate = useNavigate()

  if (!user) return null

  const handleLogout = () => {
    clearAuth()
    navigate('/login')
  }

  return (
    <nav
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 8,
        padding: '10px 20px',
        borderBottom: '1px solid #e5e7eb',
        background: '#fff',
        flexWrap: 'wrap',
      }}
    >
      <Link to="/workflows" style={{ fontWeight: 700, marginRight: 12, textDecoration: 'none', color: '#111827' }}>
        IBPA
      </Link>
      <NavLink to="/workflows" style={linkStyle}>Workflows</NavLink>
      <NavLink to="/tasks" style={linkStyle}>My Tasks</NavLink>
      <NavLink to="/notifications" style={linkStyle}>Notifications</NavLink>
      <NavLink to="/marketplace" style={linkStyle}>Marketplace</NavLink>
      <NavLink to="/chat" style={linkStyle}>Assistant</NavLink>
      <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 12 }}>
        <span style={{ fontSize: 13, color: '#6b7280' }}>
          {user.displayName} ({user.role})
        </span>
        <button
          onClick={handleLogout}
          style={{ padding: '6px 12px', border: '1px solid #d1d5db', borderRadius: 4, background: '#fff', cursor: 'pointer' }}
        >
          Logout
        </button>
      </div>
    </nav>
  )
}
