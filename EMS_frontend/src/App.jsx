import './App.css'
import { useState } from 'react'
import EmployeeComponent from './components/EmployeeComponent'
import FooterComponent from './components/FooterComponent'
import HeaderComponent from './components/HeaderComponent'
import ListEmployeeComponent from './components/ListEmployeeComponent'
import ListDepartmentComponent from './components/ListDepartmentComponent'
import DepartmentComponent from './components/DepartmentComponent'
import ListAccountComponent from './components/ListAccountComponent'
import AiSearchComponent from './components/AiSearchComponent'
import AiInsightsComponent from './components/AiInsightsComponent'
import AiChatWidget from './components/AiChatWidget'
import { useAuth } from './context/AuthContext'
import LoginComponent from './components/LoginComponent'
import RegisterComponent from './components/RegisterComponent'
import ProtectedRoute from './components/ProtectedRoute'
import MyLeaveComponent from './components/MyLeaveComponent'
import LeaveReviewsComponent from './components/LeaveReviewsComponent'
import LeaveAssignmentsComponent from './components/LeaveAssignmentsComponent'
import { AuthProvider } from './context/AuthContext'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'

const MANAGE_ROLES = ['ROLE_ADMIN', 'ROLE_MANAGER']
const ADMIN_ONLY = ['ROLE_ADMIN']
const MANAGER_ONLY = ['ROLE_MANAGER']
const LEAVE_REQUEST_ROLES = ['ROLE_EMPLOYEE', 'ROLE_MANAGER']

function AppRoutes() {
  const { isAuthenticated, user } = useAuth()
  const [leaveRevision, setLeaveRevision] = useState(0)
  return (
    <>
      <HeaderComponent />
      <Routes>
          {/* Public */}
          <Route path="/login" element={<LoginComponent />} />
          <Route path="/register" element={<RegisterComponent />} />

          {/* Authenticated */}
          <Route
            path="/employees"
            element={
              <ProtectedRoute>
                <ListEmployeeComponent />
              </ProtectedRoute>
            }
          />

          {/* Employee create/edit - ADMIN & MANAGER */}
          <Route
            path="/add-employee"
            element={
              <ProtectedRoute roles={MANAGE_ROLES}>
                <EmployeeComponent />
              </ProtectedRoute>
            }
          />
          <Route
            path="/edit-employee/:id"
            element={
              <ProtectedRoute roles={MANAGE_ROLES}>
                <EmployeeComponent />
              </ProtectedRoute>
            }
          />

          {/* AI features */}
          <Route
            path="/ai-search"
            element={
              <ProtectedRoute>
                <AiSearchComponent />
              </ProtectedRoute>
            }
          />
          <Route
            path="/ai-insights"
            element={
              <ProtectedRoute roles={MANAGE_ROLES}>
                <AiInsightsComponent />
              </ProtectedRoute>
            }
          />

          {/* Departments - ADMIN only */}
          <Route
            path="/departments"
            element={
              <ProtectedRoute roles={ADMIN_ONLY}>
                <ListDepartmentComponent />
              </ProtectedRoute>
            }
          />
          <Route
            path="/add-department"
            element={
              <ProtectedRoute roles={ADMIN_ONLY}>
                <DepartmentComponent />
              </ProtectedRoute>
            }
          />
          <Route
            path="/edit-department/:id"
            element={
              <ProtectedRoute roles={ADMIN_ONLY}>
                <DepartmentComponent />
              </ProtectedRoute>
            }
          />

          {/* Account approvals - ADMIN only */}
          <Route
            path="/accounts"
            element={
              <ProtectedRoute roles={ADMIN_ONLY}>
                <ListAccountComponent />
              </ProtectedRoute>
            }
          />

          <Route
            path="/leave"
            element={
              <ProtectedRoute roles={LEAVE_REQUEST_ROLES}>
                <MyLeaveComponent revision={leaveRevision} />
              </ProtectedRoute>
            }
          />
          <Route
            path="/leave/reviews"
            element={
              <ProtectedRoute roles={MANAGER_ONLY}>
                <LeaveReviewsComponent />
              </ProtectedRoute>
            }
          />
          <Route
            path="/leave/assignments"
            element={
              <ProtectedRoute roles={ADMIN_ONLY}>
                <LeaveAssignmentsComponent />
              </ProtectedRoute>
            }
          />

          {/* Fallbacks */}
          <Route path="/" element={<Navigate to="/employees" replace />} />
          <Route path="*" element={<Navigate to="/employees" replace />} />
      </Routes>
      <FooterComponent />
      {isAuthenticated && (
        <AiChatWidget
          key={JSON.stringify([user.username, user.role])}
          onLeaveConfirmed={() => setLeaveRevision((revision) => revision + 1)}
        />
      )}
    </>
  )
}

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  )
}

export default App
