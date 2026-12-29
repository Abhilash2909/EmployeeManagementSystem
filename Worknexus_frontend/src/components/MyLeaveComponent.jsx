import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import PropTypes from 'prop-types'
import { getMyLeave, submitLeave } from '../services/LeaveService'
import LeaveRequestTable from './LeaveRequestTable'

const MyLeaveComponent = ({ revision }) => {
  const [summary, setSummary] = useState(null)
  const [searchParams, setSearchParams] = useSearchParams()
  const year = searchParams.get('year') || ''
  const [yearInput, setYearInput] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [submissionError, setSubmissionError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true)
    setLoadError('')
    getMyLeave(year, controller.signal)
      .then(({ data }) => {
        if (controller.signal.aborted) return
        setSummary(data)
        setYearInput(String(data.year))
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setLoadError(error.response?.data?.message || 'Could not load your leave requests.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [year, refresh, revision])

  function showYear(event) {
    event.preventDefault()
    setSearchParams(yearInput ? { year: yearInput } : {}, { replace: true })
    setRefresh((value) => value + 1)
  }

  async function requestLeave(event) {
    event.preventDefault()
    setSubmissionError('')
    setSuccess('')
    setSubmitting(true)
    try {
      await submitLeave({ startDate, endDate })
      setSearchParams({ year: startDate.slice(0, 4) }, { replace: true })
      setStartDate('')
      setEndDate('')
      setSuccess('Leave request submitted for review.')
      setRefresh((value) => value + 1)
    } catch (error) {
      setSubmissionError(error.response?.data?.message || 'Could not submit your leave request.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="container mt-4 mb-4">
      <h1>My Leave</h1>
      {loadError && <div className="alert alert-danger" role="alert">{loadError}</div>}
      {loading && <p role="status">Loading leave requests…</p>}
      {summary && !loadError && (
        <>
          <p><strong>{summary.year} balance:</strong> {summary.balance} working days</p>
          <p>{summary.reviewerName ? `Reviewer: ${summary.reviewerName}` : 'Ask an administrator to assign a leave reviewer.'}</p>
          <h2 className="h4">Request leave</h2>
          <p className="text-muted">Leave counts Monday through Friday. Choose dates in the same calendar year.</p>
          {submissionError && <div className="alert alert-danger" role="alert">{submissionError}</div>}
          {success && <div className="alert alert-success" role="status">{success}</div>}
          <form className="row g-2 align-items-end mb-4" onSubmit={requestLeave}>
            <div className="col-auto">
              <label className="form-label" htmlFor="leave-start">Start date</label>
              <input id="leave-start" className="form-control" type="date" required value={startDate} onChange={(event) => setStartDate(event.target.value)} />
            </div>
            <div className="col-auto">
              <label className="form-label" htmlFor="leave-end">End date</label>
              <input id="leave-end" className="form-control" type="date" required value={endDate} onChange={(event) => setEndDate(event.target.value)} />
            </div>
            <div className="col-auto">
              <button className="btn btn-primary" type="submit" disabled={loading || submitting || !summary.reviewerName}>Submit request</button>
            </div>
          </form>
        </>
      )}
      <h2 className="h4">Request history</h2>
      <form className="row g-2 align-items-end mb-3" onSubmit={showYear}>
        <div className="col-auto">
          <label className="form-label" htmlFor="leave-year">Year</label>
          <input
            id="leave-year"
            className="form-control"
            type="number"
            min="1000"
            max="9999"
            value={yearInput}
            onChange={(event) => setYearInput(event.target.value)}
            disabled={loading || submitting}
          />
        </div>
        <div className="col-auto">
          <button className="btn btn-outline-secondary" type="submit" disabled={loading || submitting}>Show year</button>
        </div>
      </form>
      {summary && !loading && !loadError && <LeaveRequestTable requests={summary.requests} />}
    </main>
  )
}

MyLeaveComponent.propTypes = {
  revision: PropTypes.number.isRequired,
}

export default MyLeaveComponent
