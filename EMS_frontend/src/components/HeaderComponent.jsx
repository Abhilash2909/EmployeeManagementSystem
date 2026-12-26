import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const HeaderComponent = () => {
  const { isAuthenticated, isAdmin, isManager, user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <header>
      <nav className="navbar navbar-expand-lg navbar-dark bg-dark px-3">
        <Link className="navbar-brand" to="/employees">Employee Management System</Link>

        <div className="collapse navbar-collapse">
          {isAuthenticated && (
            <ul className="navbar-nav me-auto">
              <li className="nav-item">
                <Link className="nav-link" to="/employees">Employees</Link>
              </li>
              {isAdmin && (
                <li className="nav-item">
                  <Link className="nav-link" to="/departments">Departments</Link>
                </li>
              )}
              {isAdmin && (
                <li className="nav-item">
                  <Link className="nav-link" to="/accounts">Accounts</Link>
                </li>
              )}
              <li className="nav-item">
                <Link className="nav-link" to="/ai-search">AI Search</Link>
              </li>
              {(isAdmin || isManager) && (
                <li className="nav-item">
                  <Link className="nav-link" to="/ai-insights">Insights</Link>
                </li>
              )}
            </ul>
          )}
        </div>

        {isAuthenticated && (
          <div className="d-flex align-items-center">
            <span className="text-light me-3">
              {user.username} <span className="badge bg-secondary">{user.role?.replace('ROLE_', '')}</span>
            </span>
            <button className="btn btn-outline-light btn-sm" onClick={handleLogout}>
              Logout
            </button>
          </div>
        )}
      </nav>
    </header>
  )
}

export default HeaderComponent
