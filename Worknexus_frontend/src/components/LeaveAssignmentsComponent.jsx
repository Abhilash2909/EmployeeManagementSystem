import { useEffect, useState } from 'react'
import { assignLeaveReviewer, getLeaveAssignments } from '../services/LeaveService'

const LeaveAssignmentsComponent = () => {
  const [assignments, setAssignments] = useState(null)
  const [employeeId, setEmployeeId] = useState('')
  const [reviewerId, setReviewerId] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const employee = assignments?.employees.find((entry) => String(entry.id) === employeeId)
  const currentReviewer = assignments?.managers.find((manager) => manager.id === employee?.reviewerId)

  useEffect(() => {
    const controller = new AbortController()
    getLeaveAssignments(controller.signal)
      .then(({ data }) => {
        if (!controller.signal.aborted) setAssignments(data)
      })
      .catch((error) => {
        if (!controller.signal.aborted) setError(error.response?.data?.message || 'Could not load reviewer assignments.')
      })
    return () => controller.abort()
  }, [])

  function chooseEmployee(event) {
    setEmployeeId(event.target.value)
    setReviewerId('')
    setSuccess('')
    setError('')
  }

  async function saveAssignment(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    setSaving(true)
    try {
      await assignLeaveReviewer(employee.id, Number(reviewerId))
      setAssignments((previous) => ({
        ...previous,
        employees: previous.employees.map((item) => (
          item.id === employee.id ? { ...item, reviewerId: Number(reviewerId) } : item
        )),
      }))
      setReviewerId('')
      setSuccess('Leave reviewer saved.')
    } catch (error) {
      setError(error.response?.data?.message || 'Could not save the leave reviewer.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <main className="container mt-4 mb-4">
      <h1>Leave Assignments</h1>
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {success && <div className="alert alert-success" role="status">{success}</div>}
      {!assignments && !error && <p role="status">Loading reviewer assignments…</p>}
      {assignments && (
        <>
          {!assignments.employees.length && <p className="text-muted">Create an employee record before assigning reviewers.</p>}
          {!assignments.managers.length && <p className="text-muted">Approve and link a manager account on the Accounts page first.</p>}
          <form onSubmit={saveAssignment} className="row g-2 align-items-end mb-3">
            <div className="col-md-4">
              <label className="form-label" htmlFor="leave-employee">Employee</label>
              <select id="leave-employee" className="form-select" required value={employeeId} onChange={chooseEmployee} disabled={saving}>
                <option value="">Select an employee</option>
                {assignments.employees.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
              </select>
            </div>
            <div className="col-md-4">
              <label className="form-label" htmlFor="leave-reviewer">Reviewing manager</label>
              <select id="leave-reviewer" className="form-select" required value={reviewerId} onChange={(event) => setReviewerId(event.target.value)} disabled={saving || !employee}>
                <option value="">Select a manager</option>
                {assignments.managers.map((manager) => (
                  <option key={manager.id} value={manager.id}>{manager.name} ({manager.username})</option>
                ))}
              </select>
            </div>
            <div className="col-auto">
              <button className="btn btn-primary" type="submit" disabled={saving || !employee || !reviewerId}>Save reviewer</button>
            </div>
          </form>
          {employee && (
            <p>Current reviewer: {currentReviewer
              ? `${currentReviewer.name} (${currentReviewer.username})`
              : (employee.reviewerId ? 'Unavailable manager' : 'Unassigned')}</p>
          )}
        </>
      )}
    </main>
  )
}

export default LeaveAssignmentsComponent
