import { useState } from 'react'
import { aiSearch } from '../services/AiService'
import { useAuth } from '../context/AuthContext'

const EXAMPLES = [
  'active engineers earning over 80000',
  'people on leave in the Sales department',
  'managers who joined recently',
]

const AiSearchComponent = () => {
  const { isAdmin, isManager } = useAuth()
  // Employees cannot filter by salary, so do not suggest it to them
  const examples = isAdmin || isManager ? EXAMPLES : EXAMPLES.filter((ex) => !ex.includes('earning'))
  const [query, setQuery] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [criteria, setCriteria] = useState(null)
  const [results, setResults] = useState(null)

  const runSearch = (e) => {
    e?.preventDefault()
    if (!query.trim()) return
    setLoading(true)
    setError('')
    setCriteria(null)
    setResults(null)

    aiSearch(query)
      .then((response) => {
        setCriteria(response.data.interpretedCriteria)
        setResults(response.data.results)
      })
      .catch((err) => {
        setError(err.response?.data?.message || 'AI search failed.')
      })
      .finally(() => setLoading(false))
  }

  const renderCriteria = () => {
    if (!criteria) return null
    const entries = Object.entries(criteria).filter(([, v]) => v !== null && v !== '')
    return (
      <div className="alert alert-info">
        <strong>Interpreted as:</strong>{' '}
        {entries.length === 0
          ? 'no specific filters (showing everyone)'
          : entries.map(([k, v]) => (
              <span key={k} className="badge bg-primary me-1">{k}: {String(v)}</span>
            ))}
      </div>
    )
  }

  return (
    <div className="container mt-4">
      <h2 className="mb-1">AI Employee Search</h2>
      <p className="text-muted">Your search text goes to the configured AI provider. Use synthetic data only.</p>

      <form onSubmit={runSearch} className="mb-3">
        <div className="input-group">
          <input
            type="text"
            className="form-control"
            placeholder={`e.g. ${examples[0]}`}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <button className="btn btn-primary" type="submit" disabled={loading}>
            {loading ? 'Searching…' : 'Search'}
          </button>
        </div>
        <div className="mt-2">
          {examples.map((ex) => (
            <button
              key={ex}
              type="button"
              className="btn btn-sm btn-outline-secondary me-2 mb-1"
              onClick={() => setQuery(ex)}
            >
              {ex}
            </button>
          ))}
        </div>
      </form>

      {error && <div className="alert alert-danger">{error}</div>}
      {renderCriteria()}

      {results && (
        <>
          <p className="text-muted">{results.totalElements} match(es)</p>
          <table className="table table-striped table-bordered">
            <thead>
              <tr>
                <th>Id</th>
                <th>Name</th>
                <th>Email</th>
                <th>Designation</th>
                <th>Department</th>
                <th>Salary</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {results.content.map((emp) => (
                <tr key={emp.id}>
                  <td>{emp.id}</td>
                  <td>{emp.firstName} {emp.lastName}</td>
                  <td>{emp.email}</td>
                  <td>{emp.designation || '-'}</td>
                  <td>{emp.departmentName || '-'}</td>
                  <td>{emp.salary ?? '-'}</td>
                  <td>{emp.status}</td>
                </tr>
              ))}
              {results.content.length === 0 && (
                <tr><td colSpan={7} className="text-center text-muted">No matches</td></tr>
              )}
            </tbody>
          </table>
        </>
      )}
    </div>
  )
}

export default AiSearchComponent
