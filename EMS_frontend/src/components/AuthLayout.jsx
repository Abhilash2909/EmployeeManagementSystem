import PropTypes from 'prop-types'

const AuthLayout = ({ title, children }) => (
  <main className="auth-layout">
    <div className="auth-card">
      <div className="auth-intro">
        <p className="auth-product-name">PeoplePilot</p>
        <p className="auth-product-description">
          Your employee directory, leave requests, and HR assistant in one workspace.
        </p>
      </div>
      <div className="auth-form">
        <h1>{title}</h1>
        {children}
      </div>
    </div>
  </main>
)

AuthLayout.propTypes = {
  title: PropTypes.string.isRequired,
  children: PropTypes.node.isRequired,
}

export default AuthLayout
