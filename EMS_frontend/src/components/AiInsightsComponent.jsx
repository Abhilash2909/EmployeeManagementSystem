import { useState } from 'react'
import { aiInsights } from '../services/AiService'

const AiInsightsComponent = () => {
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [data, setData] = useState(null)

  const generate = () => {
    setLoading(true)
    setError('')
    setData(null)
    aiInsights()
      .then((response) => setData(response.data))
      .catch((err) => {
        setError(err.response?.data?.message || 'Could not generate insights. Is Ollama running?')
      })
      .finally(() => setLoading(false))
  }

  const renderStat = (label, value) => (
    <div className="col-md-4 mb-3" key={label}>
      <div className="card h-100">
        <div className="card-body">
          <h6 className="card-subtitle text-muted">{label}</h6>
          <pre className="mb-0" style={{ whiteSpace: 'pre-wrap' }}>
            {typeof value === 'object' ? JSON.stringify(value, null, 2) : String(value)}
          </pre>
        </div>
      </div>
    </div>
  )

  return (
    <div className="container mt-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="mb-0">Workforce Insights</h2>
        <button className="btn btn-primary" onClick={generate} disabled={loading}>
          {loading ? 'Analyzing…' : 'Generate Insights'}
        </button>
      </div>
      <p className="text-muted">AI-generated analysis of workforce composition and attrition risk.</p>

      {error && <div className="alert alert-danger">{error}</div>}
      {loading && <div className="text-muted">The local model is thinking… this can take a moment.</div>}

      {data && (
        <>
          <div className="card mb-4">
            <div className="card-body">
              <h5 className="card-title">AI Report</h5>
              <div style={{ whiteSpace: 'pre-wrap' }}>{data.insights}</div>
            </div>
          </div>

          <h5>Underlying Statistics</h5>
          <div className="row">
            {Object.entries(data.statistics || {}).map(([k, v]) => renderStat(k, v))}
          </div>
        </>
      )}
    </div>
  )
}

export default AiInsightsComponent
