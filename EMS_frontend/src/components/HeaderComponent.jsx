import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const roleNames = {
  ROLE_ADMIN: 'Admin',
  ROLE_MANAGER: 'Manager',
  ROLE_EMPLOYEE: 'Employee',
}

const HeaderComponent = () => {
  const { isAuthenticated, isAdmin, isManager, user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="app-header">
      <div className="container app-header-inner">
        <Link className="app-brand" to={isAuthenticated ? '/employees' : '/login'}>
          <span className="app-brand-mark" aria-hidden="true">P</span>
          PeoplePilot
        </Link>

        {isAuthenticated && (
          <nav className="app-nav" aria-label="Workspace">
            <ul className="app-nav-list">
              <li className="nav-item">
                <NavLink className="nav-link" to="/employees">Employees</NavLink>
              </li>
              {isAdmin && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/departments">Departments</NavLink>
                </li>
              )}
              {isAdmin && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/accounts">Accounts</NavLink>
                </li>
              )}
              {!isAdmin && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/leave" end>My Leave</NavLink>
                </li>
              )}
              {isManager && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/leave/reviews">Leave Reviews</NavLink>
                </li>
              )}
              {isAdmin && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/leave/assignments">Leave Assignments</NavLink>
                </li>
              )}
              <li className="nav-item">
                <NavLink className="nav-link" to="/ai-search">AI Search</NavLink>
              </li>
              {(isAdmin || isManager) && (
                <li className="nav-item">
                  <NavLink className="nav-link" to="/ai-insights">Insights</NavLink>
                </li>
              )}
            </ul>
          </nav>
        )}

        {isAuthenticated && (
          <div className="app-account">
            <span className="app-identity">
              <span className="app-username" title={user.username}>{user.username}</span>
              <span className="app-role">{roleNames[user.role]}</span>
            </span>
            <button className="btn btn-outline-secondary btn-sm" onClick={handleLogout}>
              Logout
            </button>
          </div>
        )}
      </div>
    </header>
  )
}

export default HeaderComponent
