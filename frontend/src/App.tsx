import { lazy, Suspense, useEffect } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { useAuthStore } from './features/auth/store'
import { setAuthToken } from './api/client'
import LoginPage from './features/auth/LoginPage'
import RegisterPage from './features/auth/RegisterPage'
import ProtectedRoute from './features/auth/ProtectedRoute'
import AppLayout from '@/shared/AppLayout'

const WorkflowListPage = lazy(() => import('./features/editor/WorkflowListPage'))
const WorkflowEditorPage = lazy(() => import('./features/editor/WorkflowEditorPage'))
const WorkflowInstancePage = lazy(() => import('./features/workflows/WorkflowInstancePage'))
const DashboardPage = lazy(() => import('./features/dashboard/DashboardPage'))
const TaskListPage = lazy(() => import('./features/tasks/TaskListPage'))
const ChatPage = lazy(() => import('./features/chat/ChatPage'))
const MarketplacePage = lazy(() => import('./features/marketplace/MarketplacePage'))
const NotificationInboxPage = lazy(() => import('./features/notifications/NotificationInboxPage'))

function App() {
  const accessToken = useAuthStore(s => s.accessToken)

  useEffect(() => {
    if (accessToken) {
      setAuthToken(accessToken)
    }
  }, [accessToken])

  return (
    <BrowserRouter>
      <AppLayout>
        <Suspense fallback={<div style={{ padding: 20 }}>Loading...</div>}>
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
        </Suspense>
      </AppLayout>
    </BrowserRouter>
  )
}

export default App
