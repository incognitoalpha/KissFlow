import { useEffect } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { useAuthStore } from './features/auth/store'
import { setAuthToken } from './api/client'
import LoginPage from './features/auth/LoginPage'
import RegisterPage from './features/auth/RegisterPage'
import ProtectedRoute from './features/auth/ProtectedRoute'
import WorkflowListPage from './features/editor/WorkflowListPage'
import WorkflowEditorPage from './features/editor/WorkflowEditorPage'
import WorkflowInstancePage from './features/workflows/WorkflowInstancePage'
import DashboardPage from './features/dashboard/DashboardPage'
import TaskListPage from './features/tasks/TaskListPage'
import ChatPage from './features/chat/ChatPage'
import MarketplacePage from './features/marketplace/MarketplacePage'
import NotificationInboxPage from './features/notifications/NotificationInboxPage'

function App() {
  const accessToken = useAuthStore(s => s.accessToken)

  useEffect(() => {
    if (accessToken) {
      setAuthToken(accessToken)
    }
  }, [accessToken])

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/" element={<Navigate to="/workflows" />} />
        <Route path="/workflows" element={<ProtectedRoute><WorkflowListPage /></ProtectedRoute>} />
        <Route path="/workflows/new" element={<ProtectedRoute><WorkflowEditorPage /></ProtectedRoute>} />
        <Route path="/workflows/instances/:id" element={<ProtectedRoute><WorkflowInstancePage /></ProtectedRoute>} />
        <Route path="/dashboard/:workflowId" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
        <Route path="/tasks" element={<ProtectedRoute><TaskListPage /></ProtectedRoute>} />
        <Route path="/notifications" element={<ProtectedRoute><NotificationInboxPage /></ProtectedRoute>} />
        <Route path="/chat" element={<ProtectedRoute><ChatPage /></ProtectedRoute>} />
        <Route path="/marketplace" element={<ProtectedRoute><MarketplacePage /></ProtectedRoute>} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
