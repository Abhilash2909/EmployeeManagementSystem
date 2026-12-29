import { useEffect, useState } from 'react'
import { decideLeave, getLeaveReviews } from '../services/LeaveService'
import LeaveRequestTable from './LeaveRequestTable'

const LeaveReviewsComponent = () => {
  const [requests, setRequests] = useState(null)
  const [refresh, setRefresh] = useState(0)
  const [loading, setLoading] = useState(true)
  const [deciding, setDeciding] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [decisionError, setDecisionError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setLoadError('')
    getLeaveReviews(controller.signal)
      .then(({ data }) => {
        if (!controller.signal.aborted) setRequests(data)
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setLoadError(error.response?.data?.message || 'Could not load requests for review.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [refresh])

  async function review(id, decision) {
    setDecisionError('')
    setSuccess('')
    setDeciding(true)
    try {
      await decideLeave(id, decision)
      setSuccess(decision === 'APPROVED' ? 'Leave request approved.' : 'Leave request rejected.')
    } catch (error) {
      setDecisionError(error.response?.data?.message || 'Could not save the decision. Check the updated request status.')
    } finally {
      setLoading(true)
      setRefresh((value) => value + 1)
      setDeciding(false)
    }
  }

  function renderDecision(id) {
    return (
      <div className="d-flex gap-2">
        <button className="btn btn-success btn-sm" type="button" disabled={deciding} onClick={() => review(id, 'APPROVED')}>Approve</button>
        <button className="btn btn-outline-danger btn-sm" type="button" disabled={deciding} onClick={() => review(id, 'REJECTED')}>Reject</button>
      </div>
    )
  }

  return (
    <main className="container mt-4 mb-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h1 className="mb-0">Leave Reviews</h1>
        <button type="button" className="btn btn-outline-secondary" disabled={loading || deciding} onClick={() => setRefresh((value) => value + 1)}>Refresh requests</button>
      </div>
      {loadError && <div className="alert alert-danger" role="alert">{loadError}</div>}
      {decisionError && <div className="alert alert-danger" role="alert">{decisionError}</div>}
      {success && <div className="alert alert-success" role="status">{success}</div>}
      {loading && <p role="status">Loading leave requests…</p>}
      {requests && !loading && !loadError && <LeaveRequestTable requests={requests} renderDecision={renderDecision} />}
    </main>
  )
}

export default LeaveReviewsComponent
